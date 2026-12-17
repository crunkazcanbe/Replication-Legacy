package com.buuz135.replication.client;

import com.buuz135.replication.CommonProxy;
import com.buuz135.replication.Replication;
import com.buuz135.replication.ReplicationRegistry;
import com.buuz135.replication.block.BlockReplicator;
import com.buuz135.replication.calculation.ClientReplicationCalculation;
import com.buuz135.replication.client.gui.GuiMachine;
import com.buuz135.replication.client.gui.GuiTerminal;
import com.buuz135.replication.client.render.*;
import com.buuz135.replication.gui.ContainerMachine;
import com.buuz135.replication.gui.ContainerTerminal;
import com.buuz135.replication.gui.GuiHandler;
import com.buuz135.replication.tile.*;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit() {
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new TooltipHandler());
    }

    @Override
    public void init() {
        ClientRegistry.bindTileEntitySpecialRenderer(TileReplicator.class, new ReplicatorRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileMatterPipe.class, new MatterPipeRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileMatterTank.class, new MatterTankRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileDisintegrator.class, new DisintegratorRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileChipStorage.class, new ChipStorageRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileIdentificationChamber.class, new IdentificationChamberRenderer());
    }

    @SubscribeEvent
    public void onModels(ModelRegistryEvent event) {
        for (Block block : ReplicationRegistry.BLOCKS) {
            Item item = Item.getItemFromBlock(block);
            ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(block.getRegistryName(), "inventory"));
        }
        for (Item item : ReplicationRegistry.ITEMS) {
            if (item instanceof net.minecraft.item.ItemBlock) continue;
            ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
        }
    }

    @SubscribeEvent
    public void onBake(ModelBakeEvent event) {
        ReplicatorRenderer.PLATE = bake("block/replicator_plate");
        ReplicatorRenderer.ENCLOSURE = bake("block/replicator_enclosure");
        DisintegratorRenderer.BLADE = bake("block/disintegrator_blade");
        for (int i = 0; i < 8; i++) ChipStorageRenderer.CHIP_MODELS[i] = bake("block/chips/chip_storage_chips_" + i);
    }

    private static IBakedModel bake(String path) {
        try {
            IModel model = ModelLoaderRegistry.getModel(new ResourceLocation(Replication.MOD_ID, path));
            return model.bake(model.getDefaultState(), DefaultVertexFormats.ITEM, ModelLoader.defaultTextureGetter());
        } catch (Exception e) {
            Replication.LOGGER.error("Could not bake " + path, e);
            return null;
        }
    }

    @Override
    public void runClient(Runnable runnable) {
        Minecraft.getMinecraft().addScheduledTask(runnable);
    }

    @Override
    public void refreshTerminal(int what) {
        if (Minecraft.getMinecraft().currentScreen instanceof GuiTerminal) {
            GuiTerminal gui = (GuiTerminal) Minecraft.getMinecraft().currentScreen;
            if (what == 0) gui.refreshPatterns();
            else if (what == 1) gui.refreshTanks();
            else gui.refreshTasks();
        }
    }

    @Override
    public void onCalculationSync(NBTTagCompound data) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            ClientReplicationCalculation.acceptData(data);
            Minecraft.getMinecraft().getToastGui().add(new MatterCalculationStatusToast());
        });
    }

    @Override
    public Object getClientGui(int id, EntityPlayer player, World world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        if (id == ReplicationRegistry.GUI_TERMINAL && tile instanceof TileTerminal) {
            return new GuiTerminal(new ContainerTerminal((TileTerminal) tile, player.inventory, GuiHandler.clientTerminalNetwork));
        }
        if (tile instanceof TileNetwork) return new GuiMachine(new ContainerMachine((TileNetwork) tile, player.inventory), player.inventory);
        return null;
    }

    /** Upstream ClientEvents#blockOverlayEvent: the replicator outlines its body and the moving plate separately. */
    @SubscribeEvent
    public void onHighlight(DrawBlockHighlightEvent event) {
        RayTraceResult target = event.getTarget();
        if (target == null || target.typeOfHit != RayTraceResult.Type.BLOCK) return;
        World world = event.getPlayer().world;
        BlockPos pos = target.getBlockPos();
        if (!(world.getBlockState(pos).getBlock() instanceof BlockReplicator)) return;
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileReplicator)) return;
        event.setCanceled(true);
        TileReplicator r = (TileReplicator) te;
        EntityPlayer player = event.getPlayer();
        double dx = player.lastTickPosX + (player.posX - player.lastTickPosX) * event.getPartialTicks();
        double dy = player.lastTickPosY + (player.posY - player.lastTickPosY) * event.getPartialTicks();
        double dz = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * event.getPartialTicks();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.glLineWidth(2.0F);
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        AxisAlignedBB body = new AxisAlignedBB(0, 0, 0, 1, 4 / 16D, 1).offset(pos);
        RenderGlobal.drawSelectionBoundingBox(body.grow(0.002).offset(-dx, -dy, -dz), 0, 0, 0, 0.4F);
        double progress = r.progress / (double) Math.max(1, r.getMaxProgress());
        double lift = -TileReplicator.LOWER_PROGRESS + TileReplicator.LOWER_PROGRESS * Math.min(1, progress);
        AxisAlignedBB plate = new AxisAlignedBB(2 / 16D, 12 / 16D, 2 / 16D, 14 / 16D, 1, 14 / 16D).offset(pos).offset(0, lift, 0);
        RenderGlobal.drawSelectionBoundingBox(plate.grow(0.002).offset(-dx, -dy, -dz), 0, 0, 0, 0.4F);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    public static ItemStack stack(Item item) {
        return new ItemStack(item);
    }
}
