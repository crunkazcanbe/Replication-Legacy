package com.buuz135.replication;

import com.buuz135.replication.api.MatterStack;
import com.buuz135.replication.api.MatterType;
import com.buuz135.replication.calculation.ReplicationCalculation;
import com.buuz135.replication.command.CommandReplication;
import com.buuz135.replication.gui.GuiHandler;
import com.buuz135.replication.item.ItemMatterBlueprint;
import com.buuz135.replication.network.NetworkManager;
import com.buuz135.replication.packet.*;
import com.buuz135.replication.world.ReplicaOreGen;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Replication.MOD_ID, name = "Replication Legacy", version = Replication.VERSION, acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "after:jei;after:theoneprobe")
public class Replication {

    public static final String MOD_ID = "replication";
    public static final String VERSION = "0.1.0";
    public static final Logger LOGGER = LogManager.getLogger("Replication");
    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(MOD_ID);

    @Mod.Instance(MOD_ID)
    public static Replication instance;

    @SidedProxy(clientSide = "com.buuz135.replication.client.ClientProxy", serverSide = "com.buuz135.replication.CommonProxy")
    public static CommonProxy proxy;

    public static final CreativeTabs TAB = new CreativeTabs(MOD_ID) {
        @Override
        public ItemStack createIcon() {
            return new ItemStack(ReplicationRegistry.MATTER_NETWORK_PIPE);
        }

        @SideOnly(Side.CLIENT)
        @Override
        public void displayAllRelevantItems(NonNullList<ItemStack> items) {
            super.displayAllRelevantItems(items);
            // upstream BuildCreativeModeTabContentsEvent: full tanks of every matter + the motor blueprint
            for (MatterType type : MatterType.REAL) items.add(tankStack(ReplicationRegistry.MATTER_TANK, type));
            items.add(ItemMatterBlueprint.create(new ItemStack(ReplicationRegistry.REPLICATOR_MOTOR), 1, new ItemStack(ReplicationRegistry.MATTER_BLUEPRINT)));
            for (MatterType type : MatterType.REAL) items.add(tankStack(ReplicationRegistry.CREATIVE_MATTER_TANK, type));
        }
    };

    public static ItemStack tankStack(net.minecraft.block.Block block, MatterType type) {
        ItemStack stack = new ItemStack(block);
        NBTTagCompound tile = new NBTTagCompound();
        tile.setTag("tank", new MatterStack(type, ReplicationConfig.matterTank.CAPACITY).writeToNBT(new NBTTagCompound()));
        NBTTagCompound root = new NBTTagCompound();
        root.setTag("BlockEntityTag", tile);
        stack.setTagCompound(root);
        return stack;
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        int id = 0;
        NETWORK.registerMessage(PacketButton.Handler.class, PacketButton.class, id++, Side.SERVER);
        NETWORK.registerMessage(PacketPatternSync.Handler.class, PacketPatternSync.class, id++, Side.CLIENT);
        NETWORK.registerMessage(PacketMatterSync.Handler.class, PacketMatterSync.class, id++, Side.CLIENT);
        NETWORK.registerMessage(PacketTaskCreate.Handler.class, PacketTaskCreate.class, id++, Side.SERVER);
        NETWORK.registerMessage(PacketTaskSync.Handler.class, PacketTaskSync.class, id++, Side.CLIENT);
        NETWORK.registerMessage(PacketTaskCancel.Handler.class, PacketTaskCancel.class, id++, Side.SERVER);
        NETWORK.registerMessage(PacketTaskCancelResponse.Handler.class, PacketTaskCancelResponse.class, id++, Side.CLIENT);
        NETWORK.registerMessage(PacketCalculationSync.Handler.class, PacketCalculationSync.class, id++, Side.CLIENT);
        NETWORK.registerMessage(PacketTerminalOpen.Handler.class, PacketTerminalOpen.class, id++, Side.CLIENT);
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler());
        MinecraftForge.EVENT_BUS.register(this);
        if (net.minecraftforge.fml.common.Loader.isModLoaded("theoneprobe")) {
            net.minecraftforge.fml.common.event.FMLInterModComms.sendFunctionMessage("theoneprobe", "getTheOneProbe", "com.buuz135.replication.compat.TOPCompat");
        }
        proxy.preInit();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        GameRegistry.addSmelting(ReplicationRegistry.RAW_REPLICA, new ItemStack(ReplicationRegistry.REPLICA_INGOT), 0.35F);
        GameRegistry.registerWorldGenerator(new ReplicaOreGen(), 5);
        proxy.init();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandReplication());
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        ReplicationCalculation.start();
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        NetworkManager.get(event.world).tick();
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) ReplicationCalculation.onPlayerLogin((EntityPlayerMP) event.player);
    }
}
