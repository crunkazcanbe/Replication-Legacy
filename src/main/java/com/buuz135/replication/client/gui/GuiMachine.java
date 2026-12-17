package com.buuz135.replication.client.gui;

import com.buuz135.replication.Replication;
import com.buuz135.replication.ReplicationRegistry;
import com.buuz135.replication.api.MatterTank;
import com.buuz135.replication.calculation.ClientReplicationCalculation;
import com.buuz135.replication.gui.ContainerMachine;
import com.buuz135.replication.packet.PacketButton;
import com.buuz135.replication.tile.*;
import com.buuz135.replication.util.ReplicationTags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * The Titanium machine screen as Replication skins it: background.png (176x184), title above the window in 0x72e567,
 * slot/energy/progress/tank assets from the same sheet, plus each machine's own addon (copied coordinates).
 */
public class GuiMachine extends GuiContainer {

    public static final ResourceLocation BG = new ResourceLocation(Replication.MOD_ID, "textures/gui/background.png");
    public static final ResourceLocation EXTRAS = new ResourceLocation(Replication.MOD_ID, "textures/gui/replication_terminal_extras.png");
    public static final ResourceLocation TOASTS = new ResourceLocation(Replication.MOD_ID, "textures/gui/toasts.png");
    public static final int GREEN = 0x72e567;

    private final TileNetwork tile;
    private final ContainerMachine container;
    private GuiTextField priorityBox;
    private GuiTextField motorBox;
    private String lastPriority = "";
    private String lastMotor = "";
    private int machineSlots;

    public GuiMachine(ContainerMachine container, InventoryPlayer inv) {
        super(container);
        this.container = container;
        this.tile = container.tile;
        this.xSize = 176;
        this.ySize = 184;
        for (Slot s : container.inventorySlots) if (!(s.inventory instanceof InventoryPlayer)) machineSlots++;
    }

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        if (tile instanceof TileMatterTank) {
            String label = I18n.format("tooltip.replication.tank.priority");
            priorityBox = new GuiTextField(0, fontRenderer, guiLeft + 53 + 1 + fontRenderer.getStringWidth(label), guiTop + 34 + 18, 40, 10);
            priorityBox.setEnableBackgroundDrawing(false);
            priorityBox.setMaxStringLength(6);
            priorityBox.setTextColor(GREEN);
            priorityBox.setText(String.valueOf(((TileMatterTank) tile).tankPriority));
            priorityBox.setValidator(s -> s == null || s.isEmpty() || s.equals("-") || s.matches("-?\\d+"));
            lastPriority = priorityBox.getText();
        }
        if (tile instanceof TileReplicator) {
            String label = I18n.format("tooltip.replication_motor.acceleration");
            motorBox = new GuiTextField(1, fontRenderer, guiLeft + 7 + 11 + fontRenderer.getStringWidth(label), guiTop + 184 + 8, 22, 10);
            motorBox.setEnableBackgroundDrawing(false);
            motorBox.setMaxStringLength(3);
            motorBox.setTextColor(GREEN);
            motorBox.setText(String.valueOf(((TileReplicator) tile).motorSpeedMultiplier));
            motorBox.setValidator(s -> {
                if (s == null || s.isEmpty()) return true;
                try {
                    return Integer.parseInt(s) <= 100;
                } catch (NumberFormatException e) {
                    return false;
                }
            });
            lastMotor = motorBox.getText();
        }
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
        List<String> tip = addonTooltip(mouseX - guiLeft, mouseY - guiTop);
        if (tip != null && !tip.isEmpty()) drawHoveringText(tip, mouseX, mouseY);
    }

    private boolean motorVisible() {
        return tile instanceof TileReplicator && tile.getWorld().getBlockState(tile.getPos()).getBlock() == ReplicationRegistry.REPLICATOR
                && tile.getWorld().getBlockState(tile.getPos()).getValue(com.buuz135.replication.block.BlockReplicator.HAS_MOTOR);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int x = guiLeft, y = guiTop;
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(BG);
        drawTexturedModalRect(x, y, 0, 0, xSize, ySize);
        String title = I18n.format(tile.getBlockType().getTranslationKey() + ".name");
        fontRenderer.drawString(title, x + xSize / 2 - fontRenderer.getStringWidth(title) / 2, y + 6 - 16, GREEN);
        // slots
        mc.getTextureManager().bindTexture(BG);
        for (int i = 0; i < machineSlots; i++) {
            Slot s = container.inventorySlots.get(i);
            drawTexturedModalRect(x + s.xPos - 1, y + s.yPos - 1, 1, 185, 18, 18);
        }
        if (tile instanceof TileMachine) drawEnergy(((TileMachine) tile).getEnergyStorage(), x, y);
        for (MatterTank tank : tile.getMatterTankComponents()) drawTank(tank, x + tank.getPosX(), y + tank.getPosY());

        if (tile instanceof TileDisintegrator) {
            TileDisintegrator d = (TileDisintegrator) tile;
            drawVerticalBar(x + 48, y + 28, d.progress, d.getMaxProgress());
            mc.getTextureManager().bindTexture(EXTRAS);
            drawTexturedModalRect(x + 34, y + 25, 244, 161, 6, 3);
        } else if (tile instanceof TileIdentificationChamber) {
            TileIdentificationChamber c = (TileIdentificationChamber) tile;
            mc.getTextureManager().bindTexture(BG);
            drawTexturedModalRect(x + 72, y + 48, 177, 61, 22, 15);
            int w = c.progress * 22 / Math.max(1, c.getMaxProgressBar());
            drawTexturedModalRect(x + 72, y + 48, 177, 77, w, 16);
            mc.getTextureManager().bindTexture(EXTRAS);
            drawTexturedModalRect(x + 49, y + 43, 244, 161, 6, 3);
            drawTexturedModalRect(x + 111, y + 18, 250, 178, 6, 6);
            drawTexturedModalRect(x + 111, y + 25, 244, 161, 6, 3);
            drawTexturedModalRect(x + 147, y + 18, 250, 178, 6, 6);
            drawTexturedModalRect(x + 147, y + 25, 250, 161, 6, 3);
        } else if (tile instanceof TileReplicator) {
            TileReplicator r = (TileReplicator) tile;
            drawVerticalBar(x + 26, y + 25, r.progressBar, r.maxProgressBar);
            mc.getTextureManager().bindTexture(BG);
            drawTexturedModalRect(x + 43, y + 28, 1, 185, 18, 18); // infinite crafting filter slot
            mc.getTextureManager().bindTexture(EXTRAS);
            drawTexturedModalRect(x + 41, y + 26, 211, 125, 45, 36);
            drawTexturedModalRect(x + 100, y + 58, 250, 161, 6, 3);
            drawRedstoneButton(r, x + 154, y + 84);
            if (motorVisible()) {
                mc.getTextureManager().bindTexture(TOASTS);
                drawTexturedModalRect(x + 7, y + 184, 0, 0, 160, 30);
                String label = I18n.format("tooltip.replication_motor.acceleration");
                fontRenderer.drawString(label, x + 7 + 7, y + 184 + 8, GREEN);
                motorBox.x = x + 7 + 11 + fontRenderer.getStringWidth(label);
                motorBox.y = y + 184 + 8;
                motorBox.drawTextBox();
                fontRenderer.drawString("%", x + 7 + 12 + fontRenderer.getStringWidth(label) + fontRenderer.getStringWidth("000"), y + 184 + 8, GREEN);
                fontRenderer.drawString(I18n.format("tooltip.replication_motor.failure_chance") + TextFormatting.RED + r.getFailureChance() + TextFormatting.RESET + " %",
                        x + 7 + 7, y + 184 + 8 + fontRenderer.FONT_HEIGHT, GREEN);
            }
        } else if (tile instanceof TileMatterTank) {
            TileMatterTank t = (TileMatterTank) tile;
            mc.getTextureManager().bindTexture(BG);
            if (t.isLocked) drawTexturedModalRect(x + 16, y + 30, 241, 196, 14, 14);
            else drawTexturedModalRect(x + 16, y + 30, 241, 181, 14, 14);
            if (t.voidExcess) drawTexturedModalRect(x + 52, y + 30, 196, 16, 14, 14);
            else drawTexturedModalRect(x + 52, y + 30, 196, 1, 14, 14);
            fontRenderer.drawString(I18n.format("tooltip.replication.tank.void_excess"), x + 32 + 20 + 16, y + 34, GREEN);
            String label = I18n.format("tooltip.replication.tank.priority");
            fontRenderer.drawString(label, x + 53, y + 34 + 18, GREEN);
            priorityBox.drawTextBox();
            int w = fontRenderer.getStringWidth(label);
            for (int i = 0; i < 18; i++) drawRect(x + 53 + w + i * 2, y + 34 + 18 + 8, x + 53 + w + i * 2 + 1, y + 34 + 18 + 9, 0xff72e567);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        // overlays that sit on top of the slot items (upstream draws them at z 200)
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 200);
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(EXTRAS);
        if (tile instanceof TileChipStorage) {
            int[][] p = {{70, 19}, {91, 19}, {49, 40}, {112, 40}, {49, 61}, {112, 61}, {70, 82}, {91, 82}};
            GlStateManager.enableBlend();
            for (int[] q : p) drawTexturedModalRect(q[0], q[1], 244, 164, 12, 14);
        } else if (tile instanceof TileIdentificationChamber) {
            GlStateManager.enableBlend();
            for (int i = 0; i < 3; i++) {
                drawTexturedModalRect(108, 31 + i * 18, 244, 164, 12, 14);
                drawTexturedModalRect(144, 31 + i * 18, 244, 164, 12, 14);
            }
        }
        GlStateManager.popMatrix();
        RenderHelper.enableGUIStandardItemLighting();
        if (tile instanceof TileIdentificationChamber && ReplicationTags.CANT_BE_SCANNED.contains(((TileIdentificationChamber) tile).input.getStackInSlot(0))) {
            itemRender.renderItemAndEffectIntoGUI(new ItemStack(Blocks.BARRIER), 74, 48);
        }
        if (tile instanceof TileDisintegrator) {
            TileDisintegrator d = (TileDisintegrator) tile;
            for (int i = 0; i < 3; i++) if (ReplicationTags.CANT_BE_DISINTEGRATED.contains(d.input.getStackInSlot(i))) itemRender.renderItemAndEffectIntoGUI(new ItemStack(Blocks.BARRIER), 29, 30 + 18 * i);
        }
        if (tile instanceof TileReplicator) {
            TileReplicator r = (TileReplicator) tile;
            if (!r.infiniteCrafting.isEmpty()) itemRender.renderItemAndEffectIntoGUI(r.infiniteCrafting, 44, 29);
            if (!r.craftingStack.isEmpty()) itemRender.renderItemAndEffectIntoGUI(r.craftingStack, 67, 29);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.pushMatrix();
            GlStateManager.scale(0.6f, 0.6f, 0.6f);
            String text = I18n.format("replication.infinite_mode") + I18n.format(r.isInfinite() ? "replication.true" : "replication.false");
            fontRenderer.drawString(text, (int) (41 / 0.6f), (int) (20 / 0.6f), GREEN);
            GlStateManager.popMatrix();
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 0, 100);
            GlStateManager.color(1, 1, 1, 1);
            mc.getTextureManager().bindTexture(EXTRAS);
            drawTexturedModalRect(46, 32, 232, 164, 12, 9);
            GlStateManager.popMatrix();
        }
        RenderHelper.disableStandardItemLighting();
    }

    private void drawEnergy(TileMachine.MachineEnergy energy, int x, int y) {
        mc.getTextureManager().bindTexture(BG);
        drawTexturedModalRect(x + energy.posX, y + energy.posY, 177, 94, 18, 56);
        int h = (int) ((energy.getEnergyStored() / (double) Math.max(1, energy.getMaxEnergyStored())) * 50);
        drawTexturedModalRect(x + energy.posX + 3, y + energy.posY + 3 + 50 - h, 196, 97 + 50 - h, 12, h);
    }

    private void drawVerticalBar(int x, int y, int progress, int max) {
        mc.getTextureManager().bindTexture(BG);
        drawTexturedModalRect(x, y, 211, 1, 11, 56);
        drawTexturedModalRect(x + 3, y + 3, 229, 1, 5, 50);
        int h = progress * 50 / Math.max(max, 1);
        h = Math.max(0, Math.min(50, h));
        drawTexturedModalRect(x + 3, y + 3 + 50 - h, 223, 1 + 50 - h, 5, h);
    }

    private void drawRedstoneButton(TileReplicator r, int x, int y) {
        mc.getTextureManager().bindTexture(BG);
        int u;
        switch (r.redstoneAction) {
            case NO_REDSTONE:
                u = 226;
                break;
            case WITH_REDSTONE:
                u = 211;
                break;
            case ONCE:
                u = 241;
                break;
            default:
                u = 196;
        }
        drawTexturedModalRect(x, y, u, 166, 14, 14);
    }

    /** Matter fluid + glass tank, like upstream MatterTankScreenAddon. */
    public static void drawTank(MatterTank tank, int x, int y) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!tank.getMatter().isEmpty()) {
            double stored = Math.min(tank.getMatterAmount(), tank.getCapacity());
            int h = (int) ((stored / tank.getCapacity()) * 50);
            TextureAtlasSprite sprite = mc.getTextureMapBlocks().getAtlasSprite(Replication.MOD_ID + ":block/matter");
            float[] c = tank.getMatter().getMatterType().getColor().get();
            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.enableBlend();
            GlStateManager.color(c[0], c[1], c[2], c[3]);
            int drawn = 0;
            while (drawn < h) {
                int part = Math.min(16, h - drawn);
                int py = y + 3 + 50 - drawn - part;
                drawSpritePart(sprite, x + 3, py, 12, part);
                drawn += part;
            }
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.disableBlend();
        }
        mc.getTextureManager().bindTexture(BG);
        mc.currentScreen.drawTexturedModalRect(x, y, 177, 1, 18, 56);
    }

    private static void drawSpritePart(TextureAtlasSprite sprite, int x, int y, int w, int h) {
        net.minecraft.client.renderer.Tessellator tess = net.minecraft.client.renderer.Tessellator.getInstance();
        net.minecraft.client.renderer.BufferBuilder b = tess.getBuffer();
        float u0 = sprite.getMinU(), u1 = sprite.getInterpolatedU(w), v0 = sprite.getInterpolatedV(16 - h), v1 = sprite.getMaxV();
        b.begin(7, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_TEX);
        b.pos(x, y + h, 0).tex(u0, v1).endVertex();
        b.pos(x + w, y + h, 0).tex(u1, v1).endVertex();
        b.pos(x + w, y, 0).tex(u1, v0).endVertex();
        b.pos(x, y, 0).tex(u0, v0).endVertex();
        tess.draw();
    }

    public static List<String> tankTooltip(MatterTank tank) {
        List<String> lines = new ArrayList<>();
        lines.add(TextFormatting.GOLD + I18n.format("tooltip.replication.tank.matter") + TextFormatting.WHITE + (tank.getMatter().isEmpty() ? I18n.format("tooltip.titanium.tank.empty") : I18n.format(tank.getMatter().getTranslationKey())));
        lines.add(TextFormatting.GOLD + I18n.format("tooltip.replication.terminal.amount") + TextFormatting.WHITE + new DecimalFormat().format(tank.getMatter().getAmount())
                + TextFormatting.GOLD + "/" + TextFormatting.WHITE + new DecimalFormat().format(tank.getCapacity()) + TextFormatting.DARK_AQUA + I18n.format("tooltip.replication.tank.unit"));
        return lines;
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private List<String> addonTooltip(int mx, int my) {
        List<String> lines = new ArrayList<>();
        if (tile instanceof TileMachine) {
            TileMachine.MachineEnergy e = ((TileMachine) tile).getEnergyStorage();
            if (in(mx, my, e.posX, e.posY, 18, 56)) {
                lines.add(TextFormatting.GOLD + I18n.format("tooltip.titanium.power"));
                lines.add(new DecimalFormat().format(e.getEnergyStored()) + TextFormatting.GOLD + "/" + TextFormatting.WHITE + new DecimalFormat().format(e.getMaxEnergyStored()) + TextFormatting.DARK_AQUA + " FE");
                return lines;
            }
        }
        for (MatterTank tank : tile.getMatterTankComponents()) if (in(mx, my, tank.getPosX(), tank.getPosY(), 18, 56)) return tankTooltip(tank);
        if (tile instanceof TileDisintegrator && in(mx, my, 48, 28, 11, 56)) return progressTip(((TileDisintegrator) tile).progress, ((TileDisintegrator) tile).getMaxProgress());
        if (tile instanceof TileIdentificationChamber && in(mx, my, 72, 48, 22, 15)) return progressTip(((TileIdentificationChamber) tile).progress, ((TileIdentificationChamber) tile).getMaxProgressBar());
        if (tile instanceof TileReplicator) {
            TileReplicator r = (TileReplicator) tile;
            if (in(mx, my, 26, 25, 11, 56)) return progressTip(r.progressBar, r.maxProgressBar);
            if (in(mx, my, 154, 84, 14, 14)) {
                lines.add(I18n.format("tooltip.titanium.redstone." + new String[]{"ignored", "no_redstone", "redstone", "once"}[r.redstoneAction.ordinal()]));
                return lines;
            }
            if (!r.craftingStack.isEmpty() && in(mx, my, 67, 29, 16, 16)) return r.craftingStack.getTooltip(mc.player, net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL);
            if (!r.infiniteCrafting.isEmpty() && in(mx, my, 43, 28, 18, 18)) return r.infiniteCrafting.getTooltip(mc.player, net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL);
        }
        if (tile instanceof TileMatterTank) {
            TileMatterTank t = (TileMatterTank) tile;
            if (in(mx, my, 16, 30, 14, 14)) {
                if (!t.isLocked) lines.add(TextFormatting.GOLD + I18n.format("tooltip.titanium.locks") + TextFormatting.WHITE + " " + I18n.format("tooltip.titanium.facing_handler.tank"));
                else {
                    lines.add(TextFormatting.GOLD + I18n.format("tooltip.titanium.unlocks") + TextFormatting.WHITE + " " + I18n.format("tooltip.titanium.facing_handler.tank"));
                    lines.add(TextFormatting.GOLD + I18n.format("tooltip.replication.tank.matter") + TextFormatting.WHITE + (t.filter.isEmpty() ? I18n.format("tooltip.titanium.tank.empty") : I18n.format(t.filter.getTranslationKey())));
                }
                return lines;
            }
        }
        return lines;
    }

    private static List<String> progressTip(int progress, int max) {
        List<String> lines = new ArrayList<>();
        lines.add(TextFormatting.GOLD + I18n.format("tooltip.titanium.progressbar.progress") + TextFormatting.WHITE + new DecimalFormat().format(progress) + TextFormatting.GOLD + "/" + TextFormatting.WHITE + new DecimalFormat().format(max));
        lines.add(TextFormatting.GOLD + I18n.format("tooltip.titanium.eta") + TextFormatting.WHITE + new DecimalFormat().format(Math.ceil((max - progress) / 20D)) + TextFormatting.DARK_AQUA + I18n.format("tooltip.titanium.sec_short"));
        return lines;
    }

    private void button(int id, NBTTagCompound data) {
        Replication.NETWORK.sendToServer(new PacketButton(tile.getPos(), id, data));
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        int mx = mouseX - guiLeft, my = mouseY - guiTop;
        if (tile instanceof TileMatterTank) {
            priorityBox.mouseClicked(mouseX, mouseY, mouseButton);
            if (in(mx, my, 16, 30, 14, 14)) {
                button(TileMatterTank.BUTTON_LOCK, new NBTTagCompound());
                playClick();
                return;
            }
            if (in(mx, my, 52, 30, 14, 14)) {
                button(TileMatterTank.BUTTON_VOID, new NBTTagCompound());
                playClick();
                return;
            }
        }
        if (tile instanceof TileReplicator) {
            if (motorVisible()) motorBox.mouseClicked(mouseX, mouseY, mouseButton);
            if (in(mx, my, 154, 84, 14, 14)) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setBoolean("Back", mouseButton == 1);
                button(TileReplicator.BUTTON_REDSTONE, tag);
                playClick();
                return;
            }
            if (in(mx, my, 43, 28, 18, 18)) {
                // Titanium ItemStackFilter ghost slot: click with an item sets it, click empty-handed clears it
                ItemStack held = mc.player.inventory.getItemStack();
                if (held.isEmpty() || ClientReplicationCalculation.getMatterCompound(held) != null) {
                    NBTTagCompound tag = new NBTTagCompound();
                    tag.setTag("Stack", held.writeToNBT(new NBTTagCompound()));
                    button(TileReplicator.BUTTON_FILTER, tag);
                }
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    /** Used by the JEI ghost-ingredient handler. */
    public void setReplicatorFilter(ItemStack stack) {
        if (!(tile instanceof TileReplicator)) return;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Stack", stack.writeToNBT(new NBTTagCompound()));
        button(TileReplicator.BUTTON_FILTER, tag);
    }

    public boolean isReplicator() {
        return tile instanceof TileReplicator;
    }

    private void playClick() {
        mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (priorityBox != null && priorityBox.isFocused()) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                super.keyTyped(typedChar, keyCode);
                return;
            }
            priorityBox.textboxKeyTyped(typedChar, keyCode);
            String s = priorityBox.getText();
            if (!s.isEmpty() && !s.equals(lastPriority)) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setInteger("Priority", s.equals("-") ? 0 : Integer.parseInt(s));
                button(TileMatterTank.BUTTON_PRIORITY, tag);
            }
            lastPriority = s;
            return;
        }
        if (motorBox != null && motorBox.isFocused()) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                super.keyTyped(typedChar, keyCode);
                return;
            }
            motorBox.textboxKeyTyped(typedChar, keyCode);
            String s = motorBox.getText();
            if (!s.isEmpty() && !s.equals(lastMotor)) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setInteger("Multiplier", Integer.parseInt(s));
                button(TileReplicator.BUTTON_MOTOR, tag);
            }
            lastMotor = s;
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (priorityBox != null) {
            priorityBox.updateCursorCounter();
            if (!priorityBox.isFocused()) priorityBox.setText(String.valueOf(((TileMatterTank) tile).tankPriority));
        }
        if (motorBox != null) {
            motorBox.updateCursorCounter();
            if (!motorBox.isFocused()) motorBox.setText(String.valueOf(((TileReplicator) tile).motorSpeedMultiplier));
        }
    }

    /** JEI exclusion zone for the motor panel below the window. */
    public java.awt.Rectangle extraArea() {
        if (motorVisible()) return new java.awt.Rectangle(guiLeft + 7, guiTop + 184, 160, 30);
        return null;
    }
}
