package com.buuz135.replication.client.gui;

import com.buuz135.replication.ReplicationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import java.util.function.IntSupplier;

/** ReplicationTerminalTexturedButton / ConfigButton / TexturedCheckbox in one: texture, hover texture, tooltip, label. */
public class TexButton {

    public int x, y;
    public final int w, h;
    private final ResourceLocation texture;
    private final int u, v, hu, hv;
    private final String tooltip;
    private final String label;
    private final int labelColor;
    private final Runnable action;
    /** For config buttons: the v offset is 9 * state. */
    private IntSupplier state = () -> 0;
    private java.util.function.Supplier<String> tooltipSupplier;
    public boolean hovered;

    public TexButton(int x, int y, int w, int h, ResourceLocation texture, int u, int v, int hu, int hv, String tooltip, String label, int labelColor, Runnable action) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.texture = texture;
        this.u = u;
        this.v = v;
        this.hu = hu;
        this.hv = hv;
        this.tooltip = tooltip;
        this.label = label;
        this.labelColor = labelColor;
        this.action = action;
    }

    public TexButton withState(IntSupplier state) {
        this.state = state;
        return this;
    }

    public TexButton withTooltip(java.util.function.Supplier<String> supplier) {
        this.tooltipSupplier = supplier;
        return this;
    }

    public boolean isOver(int mx, int my) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    public void draw(Gui gui, int mx, int my) {
        Minecraft mc = Minecraft.getMinecraft();
        hovered = isOver(mx, my);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableBlend();
        mc.getTextureManager().bindTexture(texture);
        int s = state.getAsInt() * 9;
        gui.drawTexturedModalRect(x, y, u, v + s, w, h);
        if (hovered) gui.drawTexturedModalRect(x, y, hu, hv + s, w, h);
        if (label != null && !label.isEmpty()) {
            FontRenderer font = mc.fontRenderer;
            font.drawStringWithShadow(label, x + w / 2f - font.getStringWidth(label) / 2f, y + (h - 8) / 2f, labelColor);
        }
    }

    /** Tooltip text (already translated) or null. */
    public String tooltip() {
        if (!hovered) return null;
        if (tooltipSupplier != null) return I18n.format(tooltipSupplier.get());
        if (tooltip == null) return null;
        return I18n.format(tooltip);
    }

    public boolean click(int mx, int my) {
        if (!isOver(mx, my)) return false;
        playSound();
        action.run();
        return true;
    }

    public static void playSound() {
        Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(ReplicationRegistry.TERMINAL_BUTTON, 1.0F));
    }
}
