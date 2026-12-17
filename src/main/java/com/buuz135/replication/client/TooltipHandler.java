package com.buuz135.replication.client;

import com.buuz135.replication.Replication;
import com.buuz135.replication.ReplicationConfig;
import com.buuz135.replication.ReplicationRegistry;
import com.buuz135.replication.api.MatterStack;
import com.buuz135.replication.calculation.ClientReplicationCalculation;
import com.buuz135.replication.calculation.MatterCompound;
import com.buuz135.replication.calculation.MatterValue;
import com.buuz135.replication.client.gui.GuiTerminal;
import com.buuz135.replication.util.NumberUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.text.DecimalFormat;
import java.util.List;

/**
 * Matter value "pills" under item tooltips (upstream MatterTooltipClientComponent). 1.12 tooltips are text only, so
 * blank marker lines reserve the space and the pills are painted over them in RenderTooltipEvent.PostText.
 */
public class TooltipHandler {

    private static final ResourceLocation BAR = new ResourceLocation(Replication.MOD_ID, "textures/gui/matter_bar.png");
    private static final String MARKER = "§r§r§r";

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || Minecraft.getMinecraft().world == null) return;
        List<String> tip = event.getToolTip();
        Item item = stack.getItem();
        if ((item == Item.getItemFromBlock(ReplicationRegistry.MATTER_TANK) || item == Item.getItemFromBlock(ReplicationRegistry.CREATIVE_MATTER_TANK))
                && stack.hasTagCompound() && stack.getTagCompound().hasKey("BlockEntityTag")) {
            NBTTagCompound tag = stack.getTagCompound().getCompoundTag("BlockEntityTag");
            MatterStack matter = MatterStack.loadMatterStackFromNBT(tag.getCompoundTag("tank"));
            int at = Math.min(1, tip.size());
            tip.add(at, TextFormatting.GOLD + I18n.format("tooltip.titanium.tank.amount") + TextFormatting.WHITE + new DecimalFormat().format(matter.getAmount())
                    + TextFormatting.GOLD + "/" + TextFormatting.WHITE + new DecimalFormat().format(ReplicationConfig.matterTank.CAPACITY) + TextFormatting.DARK_AQUA + I18n.format("tooltip.replication.tank.unit"));
            tip.add(at, TextFormatting.GOLD + I18n.format("tooltip.replication.tank.matter") + TextFormatting.WHITE + (matter.isEmpty() ? I18n.format("tooltip.titanium.tank.empty") : I18n.format(matter.getTranslationKey())));
        }
        MatterCompound compound = ClientReplicationCalculation.getMatterCompound(stack);
        if (compound == null || compound.getValues().isEmpty()) return;
        if ((ReplicationConfig.client.SHOW_MATTER_TOOLTIP_VALUES_OUTSIDE_TERMINAL && GuiScreen.isShiftKeyDown()) || Minecraft.getMinecraft().currentScreen instanceof GuiTerminal) {
            int width = 19 * compound.getValues().size();
            StringBuilder pad = new StringBuilder(MARKER);
            FontRenderer font = Minecraft.getMinecraft().fontRenderer;
            while (font.getStringWidth(pad.toString()) < width) pad.append(' ');
            tip.add(pad.toString());
            tip.add(MARKER);
        } else if (ReplicationConfig.client.SHOW_PRESS_SHIFT_TEXT) {
            tip.add(TextFormatting.GRAY + I18n.format("tooltip.replication.matter_value", TextFormatting.YELLOW + "Shift" + TextFormatting.GRAY));
        }
    }

    @SubscribeEvent
    public void onPostText(RenderTooltipEvent.PostText event) {
        List<String> lines = event.getLines();
        int index = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).contains(MARKER)) {
                index = i;
                break;
            }
        }
        if (index < 0) return;
        MatterCompound compound = ClientReplicationCalculation.getMatterCompound(event.getStack());
        if (compound == null) return;
        int y = event.getY() + index * 10 + (index > 0 ? 2 : 0);
        int x = event.getX();
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 400);
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        for (MatterValue value : compound.getValues().values()) {
            float[] color = value.getMatter().getColor().get();
            boolean glitch = mc.world != null && mc.world.rand.nextDouble() < 0.001;
            int gx = x + (glitch ? 1 : 0), gy = y + (glitch ? 1 : 0);
            GlStateManager.color(color[0], color[1], color[2], color[3]);
            mc.getTextureManager().bindTexture(new ResourceLocation(Replication.MOD_ID, "textures/gui/mattertypes/" + value.getMatter().getName() + ".png"));
            Gui.drawModalRectWithCustomSizedTexture(gx, gy, 0, 0, 16, 16, 16, 16);
            mc.getTextureManager().bindTexture(BAR);
            Gui.drawModalRectWithCustomSizedTexture(gx - 1, gy - 1, 60, 57, 18, 22, 128, 128);
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.pushMatrix();
            float scale = 0.5f;
            GlStateManager.scale(scale, scale, scale);
            String number = NumberUtils.getFormatedBigNumber(value.getAmount());
            int rgb = ((int) (color[0] * 255) << 16) | ((int) (color[1] * 255) << 8) | (int) (color[2] * 255);
            mc.fontRenderer.drawStringWithShadow(number, (gx + 8) / scale - mc.fontRenderer.getStringWidth(number) / 2f, (gy + 15) / scale, rgb);
            GlStateManager.popMatrix();
            x += 19;
        }
        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
        GlStateManager.popMatrix();
    }
}
