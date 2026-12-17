package com.buuz135.replication.client;

import com.buuz135.replication.Replication;
import com.buuz135.replication.ReplicationRegistry;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;

/** "Replication / Matter Values Synced" toast shown when the calculated values arrive (5 seconds, like upstream). */
public class MatterCalculationStatusToast implements IToast {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Replication.MOD_ID, "textures/gui/toasts.png");

    @Override
    public Visibility draw(GuiToast toastGui, long delta) {
        toastGui.getMinecraft().getTextureManager().bindTexture(TEXTURE);
        GlStateManager.color(1.0F, 1.0F, 1.0F);
        toastGui.drawTexturedModalRect(0, 0, 0, 0, 160, 32);
        toastGui.getMinecraft().fontRenderer.drawString(TextFormatting.BOLD + I18n.format("replication.toast_title"), 30, 7, 0x72e567);
        toastGui.getMinecraft().fontRenderer.drawString(I18n.format("replication.toast_context"), 30, 18, 0x72e567);
        RenderHelper.enableGUIStandardItemLighting();
        toastGui.getMinecraft().getRenderItem().renderItemAndEffectIntoGUI(null, new ItemStack(ReplicationRegistry.REPLICATOR), 9, 8);
        return delta >= 5000L ? Visibility.HIDE : Visibility.SHOW;
    }
}
