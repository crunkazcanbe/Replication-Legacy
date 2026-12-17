package com.buuz135.replication.client.gui;

import com.buuz135.replication.Replication;
import com.buuz135.replication.api.MatterType;
import com.buuz135.replication.calculation.ClientReplicationCalculation;
import com.buuz135.replication.calculation.MatterCompound;
import com.buuz135.replication.calculation.MatterValue;
import com.buuz135.replication.gui.ContainerTerminal;
import com.buuz135.replication.network.ReplicationTask;
import com.buuz135.replication.packet.*;
import com.buuz135.replication.tile.TileTerminal;
import com.buuz135.replication.util.ItemKeys;
import com.buuz135.replication.util.NumberUtils;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.text.DecimalFormat;
import java.util.*;
import java.util.stream.Collectors;

/** Port of ReplicationTerminalScreen with its request window, task window and MatterOpedia. */
public class GuiTerminal extends GuiContainer {

    public static final ResourceLocation TEXTURE = new ResourceLocation(Replication.MOD_ID, "textures/gui/replication_terminal.png");
    public static final ResourceLocation BUTTONS = new ResourceLocation(Replication.MOD_ID, "textures/gui/replication_terminal_extras.png");
    public static final ResourceLocation REQUEST = new ResourceLocation(Replication.MOD_ID, "textures/gui/request_window.png");
    public static final ResourceLocation TASKS = new ResourceLocation(Replication.MOD_ID, "textures/gui/task_window.png");
    public static final ResourceLocation OPEDIA = new ResourceLocation(Replication.MOD_ID, "textures/gui/matteropedia.png");
    public static final int GREEN = 0x72e567;

    private final ContainerTerminal container;
    private final TileTerminal tile;
    private final String network;
    private GuiTextField searchBox;
    private float scrollOffs;
    private boolean scrolling;
    private int sortingType;
    private int sortingDirection;
    private TexButton sortingTypeButton, sortingDirectionButton, craftingButton, matterOpediaButton;
    private final List<PatternButton> patternButtons = new ArrayList<>();
    private List<PatternButton> visibleButtons = new ArrayList<>();
    private final List<long[]> matterDisplays = new ArrayList<>(); // {type ordinal, amount}
    private RequestWidget request;
    private TaskWidget tasks;
    private OpediaWidget opedia;
    private final List<String> pendingTooltip = new ArrayList<>();
    private ItemStack pendingItemTooltip = ItemStack.EMPTY;

    public GuiTerminal(ContainerTerminal container) {
        super(container);
        this.container = container;
        this.tile = container.tile;
        this.network = container.getNetwork();
        this.xSize = 195;
        this.ySize = 256;
        this.sortingType = tile.sortingTypeValue;
        this.sortingDirection = tile.sortingDirection;
    }

    public String getNetwork() {
        return network;
    }

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        String old = searchBox == null ? "" : searchBox.getText();
        searchBox = new GuiTextField(0, fontRenderer, guiLeft + 85, guiTop + 12, 79, 13);
        searchBox.setMaxStringLength(50);
        searchBox.setEnableBackgroundDrawing(false);
        searchBox.setVisible(true);
        searchBox.setTextColor(GREEN);
        searchBox.setText(old);
        craftingButton = new TexButton(guiLeft + 176, guiTop + 10, 9, 9, BUTTONS, 247, 41, 238, 41, "replication.crafting_tasks", null, 0,
                () -> enableTasks(new TaskWidget((width - 256) / 2, (height - 256) / 2)));
        matterOpediaButton = new TexButton(guiLeft + 66, guiTop + 10, 9, 9, BUTTONS, 229, 5, 220, 5, "replication.matteropedia", null, 0,
                () -> enableOpedia(new OpediaWidget(guiLeft, guiTop, "earth")));
        sortingTypeButton = new TexButton(guiLeft + 10, guiTop + 10, 9, 9, BUTTONS, 247, 5, 238, 5, null, null, 0, () -> {
            sortingType = (sortingType + 1) % 2;
            sendConfig("SORTING_TYPE", sortingType);
            scrollOffs = 0;
            scrollTo(0);
        }).withState(() -> sortingType).withTooltip(() -> "tooltip.replication.terminal.sorting_type.state_" + sortingType);
        sortingDirectionButton = new TexButton(guiLeft + 20, guiTop + 10, 9, 9, BUTTONS, 247, 23, 238, 23, null, null, 0, () -> {
            sortingDirection = (sortingDirection + 1) % 2;
            sendConfig("SORTING_DIRECTION", sortingDirection);
            scrollOffs = 0;
            scrollTo(0);
        }).withState(() -> sortingDirection).withTooltip(() -> "tooltip.replication.terminal.sorting_direction.state_" + sortingDirection);
        refreshPatterns();
        refreshTanks();
        if (request != null) request = new RequestWidget(request.button, (width - 177) / 2, (height - 102) / 2);
        if (tasks != null) tasks = new TaskWidget((width - 256) / 2, (height - 256) / 2);
        if (opedia != null) opedia = new OpediaWidget(guiLeft, guiTop, opedia.searchBox.getText());
    }

    void sendConfig(String type, int state) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", type);
        tag.setInteger("state", state);
        Replication.NETWORK.sendToServer(new PacketButton(tile.getPos(), 999, tag));
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
    }

    public boolean shouldBaseGUIRender() {
        return request == null && tasks == null && opedia == null;
    }

    // ---------------------------------------------------------------- data

    public void refreshPatterns() {
        long now = mc.world.getTotalWorldTime();
        Set<String> existing = new HashSet<>();
        Map<String, PatternButton> old = new HashMap<>();
        for (PatternButton b : patternButtons) old.put(key(b.stack), b);
        patternButtons.clear();
        HashMap<Long, List<ItemStack>> storage = ClientStorage.CLIENT_PATTERN_STORAGE.getOrDefault(network, new HashMap<>());
        for (List<ItemStack> list : storage.values()) {
            for (ItemStack stack : list) {
                if (stack.isEmpty()) continue;
                String k = key(stack);
                if (existing.add(k)) patternButtons.add(old.containsKey(k) ? old.get(k) : new PatternButton(stack, now));
            }
        }
        for (PatternButton b : patternButtons) b.recalculateAmount();
        scrollTo(scrollOffs);
    }

    private static String key(ItemStack stack) {
        return ItemKeys.key(stack) + (stack.hasTagCompound() ? stack.getTagCompound().toString() : "");
    }

    public void refreshTanks() {
        matterDisplays.clear();
        HashMap<MatterType, Long> entries = ClientStorage.CLIENT_MATTER_STORAGE.getOrDefault(network, new HashMap<>());
        for (MatterType type : MatterType.REAL) matterDisplays.add(new long[]{type.ordinal(), entries.getOrDefault(type, 0L)});
        for (PatternButton b : patternButtons) b.recalculateAmount();
    }

    public void refreshTasks() {
        if (tasks != null) tasks.refresh();
    }

    private List<PatternButton> filtered() {
        String text = searchBox == null ? "" : searchBox.getText().toLowerCase(Locale.ROOT);
        List<PatternButton> list = new ArrayList<>();
        for (PatternButton b : patternButtons) if (text.trim().isEmpty() || b.stack.getDisplayName().toLowerCase(Locale.ROOT).contains(text)) list.add(b);
        return list;
    }

    private int rowCount() {
        return MathHelper.ceil(filtered().size() / 9.0) - 5;
    }

    private boolean canScroll() {
        return filtered().size() > 45;
    }

    private void scrollTo(float scroll) {
        int row = Math.max((int) (scroll * rowCount() + 0.5), 0);
        List<PatternButton> list = filtered();
        Comparator<PatternButton> comparator = Comparator.comparingInt(b -> b.cachedAmount);
        if (sortingType == 1) comparator = Comparator.<PatternButton, String>comparing(b -> b.stack.getDisplayName().toLowerCase(Locale.ROOT)).reversed();
        if (sortingDirection == 1) comparator = comparator.reversed();
        list.sort(comparator);
        visibleButtons = new ArrayList<>();
        for (int j = 0; j < 5; ++j) for (int k = 0; k < 9; ++k) {
            int l = k + (j + row) * 9;
            if (l >= 0 && l < list.size()) visibleButtons.add(list.get(l));
        }
    }

    // ---------------------------------------------------------------- render

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        pendingTooltip.clear();
        pendingItemTooltip = ItemStack.EMPTY;
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (shouldBaseGUIRender()) {
            RenderHelper.enableGUIStandardItemLighting();
            for (int i = 0; i < visibleButtons.size(); i++) visibleButtons.get(i).render(guiLeft + (i % 9) * 18 + 11, guiTop + (i / 9) * 18 + 28, mouseX, mouseY);
            RenderHelper.disableStandardItemLighting();
            for (int i = 0; i < matterDisplays.size(); i++) renderMatterDisplay(matterDisplays.get(i), guiLeft + xSize + 20 * (i / 8), guiTop + (i % 8) * 20 + 26, mouseX, mouseY);
            for (TexButton b : new TexButton[]{sortingTypeButton, sortingDirectionButton, craftingButton, matterOpediaButton}) {
                String t = b.tooltip();
                if (t != null) pendingTooltip.add(t);
            }
        }
        renderHoveredToolTip(mouseX, mouseY);
        if (!pendingItemTooltip.isEmpty()) renderToolTip(pendingItemTooltip, mouseX, mouseY);
        else if (!pendingTooltip.isEmpty()) drawHoveringText(pendingTooltip, mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1, 1, 1, 1);
        if (request != null) {
            request.render(mouseX, mouseY);
        } else if (tasks != null) {
            tasks.render(mouseX, mouseY);
        } else if (opedia != null) {
            opedia.render(mouseX, mouseY);
        } else {
            mc.getTextureManager().bindTexture(TEXTURE);
            drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
            mc.getTextureManager().bindTexture(BUTTONS);
            for (int i = 0; i < Math.ceil(matterDisplays.size() / 8.0); i++) drawTexturedModalRect(guiLeft + xSize + i * 20, guiTop + 19, 0, 0, 27, 174);
            searchBox.drawTextBox();
            craftingButton.draw(this, mouseX, mouseY);
            matterOpediaButton.draw(this, mouseX, mouseY);
            sortingTypeButton.draw(this, mouseX, mouseY);
            sortingDirectionButton.draw(this, mouseX, mouseY);
            GlStateManager.color(1, 1, 1, 1);
            mc.getTextureManager().bindTexture(BUTTONS);
            int k = guiTop + 28;
            drawTexturedModalRect(guiLeft + 175, k + (int) ((88 - 5) * scrollOffs), 245, 0, 11, 5);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        if (shouldBaseGUIRender()) {
            String title = I18n.format("tile.replication.replication_terminal.name");
            fontRenderer.drawStringWithShadow(title, 8 + 40, -10, GREEN);
            fontRenderer.drawString(I18n.format("container.inventory"), 8 + 2, 120, GREEN);
        }
    }

    private void renderMatterDisplay(long[] display, int x, int y, int mouseX, int mouseY) {
        MatterType type = MatterType.values()[(int) display[0]];
        float[] color = type.getColor().get();
        GlStateManager.enableBlend();
        GlStateManager.color(color[0], color[1], color[2], color[3]);
        mc.getTextureManager().bindTexture(new ResourceLocation(Replication.MOD_ID, "textures/gui/mattertypes/" + type.getName() + ".png"));
        Gui.drawModalRectWithCustomSizedTexture(x + 2, y + 2, 0, 0, 16, 16, 16, 16);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 300);
        float scale = 0.5f;
        GlStateManager.scale(scale, scale, scale);
        String text = NumberUtils.getFormatedBigNumber(display[1]);
        int fw = fontRenderer.getStringWidth(text);
        drawRect((int) ((x + 17) / scale - fw), (int) ((y + 13) / scale), (int) ((x + 18 + fw * scale) / scale - fw), (int) ((y + 14 + 8 * scale) / scale), 0xD8FFFFFF & 0xD8000000);
        fontRenderer.drawStringWithShadow(text, (x + 18) / scale - fw, (y + 14) / scale, 0xFFFFFF);
        GlStateManager.popMatrix();
        if (mouseX > x && mouseX <= x + 18 && mouseY > y && mouseY <= y + 18) {
            pendingTooltip.add(TextFormatting.GOLD + I18n.format("tooltip.replication.tank.matter") + TextFormatting.WHITE + I18n.format(type.getTranslationKey()));
            pendingTooltip.add(TextFormatting.GOLD + I18n.format("tooltip.titanium.tank.amount") + TextFormatting.WHITE + new DecimalFormat().format(display[1]) + TextFormatting.DARK_AQUA + I18n.format("tooltip.replication.tank.unit"));
        }
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        searchBox.updateCursorCounter();
        boolean shouldSort = false;
        long now = mc.world.getTotalWorldTime();
        for (PatternButton b : patternButtons) {
            if (b.animating && b.createdWhen + 20 < now) {
                b.animating = false;
                shouldSort = true;
            }
        }
        if (shouldSort) {
            scrollOffs = 0;
            scrollTo(0);
        }
        if (request != null) request.amountBox.updateCursorCounter();
        if (opedia != null) opedia.searchBox.updateCursorCounter();
    }

    // ---------------------------------------------------------------- input

    private boolean insideScrollbar(int mx, int my) {
        int k = guiLeft + 176, l = guiTop + 27;
        return mx >= k && my >= l && mx < k + 9 && my < l + 90;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        double scroll = wheel > 0 ? 1 : -1;
        if (opedia != null) {
            opedia.scroll(scroll);
            return;
        }
        if (tasks != null) {
            tasks.scroll(scroll);
            return;
        }
        if (request == null && canScroll()) {
            scrollOffs = MathHelper.clamp(scrollOffs - (float) (scroll / rowCount()), 0, 1);
            scrollTo(scrollOffs);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (opedia != null) {
            if (opedia.click(mouseX, mouseY, mouseButton)) return;
            super.mouseClicked(mouseX, mouseY, mouseButton); // player inventory stays usable
            return;
        }
        if (tasks != null) {
            tasks.click(mouseX, mouseY, mouseButton);
            return;
        }
        if (request != null) {
            request.click(mouseX, mouseY, mouseButton);
            return;
        }
        if (mouseButton == 0) {
            if (insideScrollbar(mouseX, mouseY)) {
                scrolling = canScroll();
                updateScroll(mouseY);
                return;
            }
            for (TexButton b : new TexButton[]{sortingTypeButton, sortingDirectionButton, craftingButton, matterOpediaButton}) if (b.click(mouseX, mouseY)) return;
            for (int i = 0; i < visibleButtons.size(); i++) {
                int bx = guiLeft + (i % 9) * 18 + 11, by = guiTop + (i / 9) * 18 + 28;
                if (mouseX > bx && mouseX < bx + 18 && mouseY > by && mouseY < by + 18) {
                    PatternButton b = visibleButtons.get(i);
                    if (b.cachedAmount == 0) return;
                    enableRequest(new RequestWidget(b, (width - 177) / 2, (height - 102) / 2));
                    TexButton.playSound();
                    return;
                }
            }
            for (int i = 0; i < matterDisplays.size(); i++) {
                if (mouseX >= guiLeft + xSize && mouseX <= guiLeft + xSize + 20 && mouseY > guiTop + i * 20 + 26 && mouseY < guiTop + (i + 1) * 20 + 26) {
                    TexButton.playSound();
                    enableOpedia(new OpediaWidget(guiLeft, guiTop, MatterType.values()[(int) matterDisplays.get(i)[0]].getName()));
                    return;
                }
            }
        }
        searchBox.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    private void updateScroll(int mouseY) {
        int i = guiTop + 18, j = i + 80;
        scrollOffs = MathHelper.clamp((mouseY - i - 7.5F) / ((j - i) - 15.0F), 0, 1);
        scrollTo(scrollOffs);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (opedia != null) {
            opedia.drag(mouseY);
            return;
        }
        if (tasks != null) {
            tasks.drag(mouseY);
            return;
        }
        if (scrolling) {
            updateScroll(mouseY);
            return;
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        scrolling = false;
        if (opedia != null) opedia.scrolling = false;
        if (tasks != null) tasks.scrolling = false;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (opedia != null) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                TexButton.playSound();
                opedia = null;
                container.visualType = ContainerTerminal.SlotVisualType.ALL;
                return;
            }
            String s = opedia.searchBox.getText();
            if (opedia.searchBox.textboxKeyTyped(typedChar, keyCode)) {
                if (!Objects.equals(s, opedia.searchBox.getText())) {
                    opedia.cacheMatterType();
                    opedia.scrollTo(0);
                }
                return;
            }
            if (opedia.searchBox.isFocused()) return;
            super.keyTyped(typedChar, keyCode);
            return;
        }
        if (request != null) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                super.keyTyped(typedChar, keyCode);
                return;
            }
            if (Character.isDigit(typedChar) || keyCode == Keyboard.KEY_BACK || keyCode == Keyboard.KEY_DELETE || keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT) {
                request.amountBox.textboxKeyTyped(typedChar, keyCode);
                String v = request.amountBox.getText();
                if (!v.isEmpty()) request.amountBox.setText(String.valueOf(Math.min(Long.parseLong(v), Integer.MAX_VALUE)));
            }
            return;
        }
        if (tasks != null) {
            super.keyTyped(typedChar, keyCode);
            return;
        }
        String s = searchBox.getText();
        if (searchBox.textboxKeyTyped(typedChar, keyCode)) {
            if (!Objects.equals(s, searchBox.getText())) scrollTo(0);
            return;
        }
        if (searchBox.isFocused() && keyCode != Keyboard.KEY_ESCAPE) return;
        super.keyTyped(typedChar, keyCode);
    }

    // ---------------------------------------------------------------- mode switching

    void enableRequest(RequestWidget widget) {
        request = widget;
        container.visualType = ContainerTerminal.SlotVisualType.NONE;
    }

    void disableRequest() {
        request = null;
        container.visualType = ContainerTerminal.SlotVisualType.ALL;
    }

    void enableTasks(TaskWidget widget) {
        tasks = widget;
        container.visualType = ContainerTerminal.SlotVisualType.NONE;
    }

    void disableTasks() {
        tasks = null;
        container.visualType = ContainerTerminal.SlotVisualType.ALL;
    }

    void enableOpedia(OpediaWidget widget) {
        opedia = widget;
        container.visualType = ContainerTerminal.SlotVisualType.INVENTORY_ONLY;
    }

    void disableOpedia() {
        opedia = null;
        container.visualType = ContainerTerminal.SlotVisualType.ALL;
    }

    void createTask(ItemStack stack, int amount, boolean parallel) {
        Replication.NETWORK.sendToServer(new PacketTaskCreate(network, amount, stack, parallel, tile.getPos()));
        disableRequest();
    }

    /** JEI: item under the mouse in the pattern grid / MatterOpedia. */
    public ItemStack getStackUnderMouse(int mouseX, int mouseY) {
        if (shouldBaseGUIRender()) {
            for (int i = 0; i < visibleButtons.size(); i++) {
                int bx = guiLeft + (i % 9) * 18 + 11, by = guiTop + (i / 9) * 18 + 28;
                if (mouseX > bx && mouseX < bx + 18 && mouseY > by && mouseY < by + 18) return visibleButtons.get(i).stack;
            }
        } else if (opedia != null) {
            return opedia.stackAt(mouseX, mouseY);
        }
        return ItemStack.EMPTY;
    }

    public List<java.awt.Rectangle> getExtraAreas() {
        List<java.awt.Rectangle> list = new ArrayList<>();
        if (shouldBaseGUIRender()) {
            list.add(new java.awt.Rectangle(guiLeft + xSize, guiTop + 20, 27, 174));
        } else {
            list.add(new java.awt.Rectangle(guiLeft + xSize, guiTop, 50, ySize));
            list.add(new java.awt.Rectangle(guiLeft - 30, guiTop, 50, ySize));
        }
        return list;
    }

    // ================================================================ pattern button

    private class PatternButton {
        final ItemStack stack;
        int cachedAmount;
        final long createdWhen;
        boolean animating = true;

        PatternButton(ItemStack stack, long createdWhen) {
            this.stack = stack;
            this.createdWhen = createdWhen;
            recalculateAmount();
        }

        void recalculateAmount() {
            MatterCompound compound = ClientReplicationCalculation.getMatterCompound(stack);
            if (compound == null) {
                cachedAmount = 0;
                return;
            }
            cachedAmount = Integer.MAX_VALUE;
            HashMap<MatterType, Long> values = ClientStorage.CLIENT_MATTER_STORAGE.get(network);
            if (values != null) {
                for (MatterValue value : compound.getValues().values()) {
                    cachedAmount = (int) Math.min(cachedAmount, Math.min(Integer.MAX_VALUE, values.getOrDefault(value.getMatter(), 0L) / value.getAmount()));
                }
            }
        }

        void render(int x, int y, int mouseX, int mouseY) {
            itemRender.renderItemAndEffectIntoGUI(stack, x, y);
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 0, 200);
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            if (animating) {
                long t = mc.world.getTotalWorldTime() / 3;
                String dots = (t % 3 == 0 ? "·" : ".") + (t % 3 == 1 ? "·" : ".") + (t % 3 == 2 ? "·" : ".");
                fontRenderer.drawStringWithShadow(dots, x + 10, y + 8, 0xFFFFFF);
            } else {
                float scale = 0.5f;
                String display = NumberUtils.getFormatedBigNumber(cachedAmount);
                GlStateManager.scale(scale, scale, scale);
                fontRenderer.drawStringWithShadow(display, (x + 16) / scale - fontRenderer.getStringWidth(display), (y + 12) / scale, 0xFFFFFF);
            }
            GlStateManager.enableDepth();
            GlStateManager.popMatrix();
            if (mouseX > x - 1 && mouseX < x + 17 && mouseY > y - 1 && mouseY < y + 17) {
                GlStateManager.disableLighting();
                GlStateManager.disableDepth();
                GlStateManager.colorMask(true, true, true, false);
                drawGradientRect(x, y, x + 16, y + 16, -2130706433, -2130706433);
                GlStateManager.colorMask(true, true, true, true);
                GlStateManager.enableDepth();
                pendingItemTooltip = stack;
            }
        }
    }

    // ================================================================ request window

    private class RequestWidget {
        final PatternButton button;
        final int x, y;
        final GuiTextField amountBox;
        final List<TexButton> buttons = new ArrayList<>();
        boolean parallel = true;

        RequestWidget(PatternButton button, int x, int y) {
            this.button = button;
            this.x = x;
            this.y = y;
            buttons.add(new TexButton(x + 159, y + 8, 9, 9, BUTTONS, 247, 50, 238, 50, "tooltip.replication.close", null, 0, GuiTerminal.this::disableRequest));
            amountBox = new GuiTextField(1, fontRenderer, x + 45, y + 47, 94, 16);
            amountBox.setMaxStringLength(50);
            amountBox.setEnableBackgroundDrawing(false);
            amountBox.setTextColor(GREEN);
            amountBox.setText("1");
            amountBox.setFocused(true);
            int[] amounts = {1, 8, 16, 64};
            for (int i = 0; i < amounts.length; i++) {
                int am = amounts[i];
                buttons.add(new TexButton(x + 19 + 36 * i, y + 21, 30, 16, BUTTONS, 226, 64, 226, 80, null, "+" + am, GREEN, () -> addNumber(am)).withTooltip(() -> "+" + am));
                buttons.add(new TexButton(x + 19 + 36 * i, y + 65, 30, 16, BUTTONS, 226, 64, 226, 80, null, "-" + am, GREEN, () -> addNumber(-am)).withTooltip(() -> "-" + am));
            }
            buttons.add(new TexButton(x + 137, y + 41, 20, 20, BUTTONS, 236, 96, 216, 96, "replication.replicate", null, 0, () -> {
                int amount;
                try {
                    amount = Integer.parseInt(amountBox.getText());
                } catch (NumberFormatException e) {
                    amount = 1;
                }
                createTask(button.stack, amount, parallel);
            }));
        }

        void addNumber(int number) {
            long current = 0;
            try {
                current = Long.parseLong(amountBox.getText());
            } catch (NumberFormatException ignored) {
            }
            if (current == 1 && number != 1) current = number;
            else current += number;
            if (current <= 0) current = 1;
            current = Math.min(current, Integer.MAX_VALUE);
            current = Math.min(current, button.cachedAmount);
            amountBox.setText(String.valueOf(current));
        }

        void render(int mouseX, int mouseY) {
            mc.getTextureManager().bindTexture(REQUEST);
            drawTexturedModalRect(x, y, 0, 0, 176, 102);
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemAndEffectIntoGUI(button.stack, x + 21, y + 43);
            RenderHelper.disableStandardItemLighting();
            for (TexButton b : buttons) {
                b.draw(GuiTerminal.this, mouseX, mouseY);
                String t = b.tooltip();
                if (t != null) pendingTooltip.add(t);
            }
            amountBox.drawTextBox();
            GlStateManager.color(1, 1, 1, 1);
            mc.getTextureManager().bindTexture(BUTTONS);
            drawTexturedModalRect(x + 19, y + 84, parallel ? 238 : 247, 116, 9, 9);
            fontRenderer.drawString(I18n.format("replication.parallel_mode"), x + 32, y + 85, GREEN);
            if (mouseX >= x + 21 && mouseX < x + 37 && mouseY >= y + 43 && mouseY < y + 59) pendingItemTooltip = button.stack;
        }

        void click(int mouseX, int mouseY, int mouseButton) {
            amountBox.mouseClicked(mouseX, mouseY, mouseButton);
            amountBox.setFocused(true);
            if (mouseX >= x + 19 && mouseX < x + 28 && mouseY >= y + 84 && mouseY < y + 93) {
                parallel = !parallel;
                TexButton.playSound();
                return;
            }
            for (TexButton b : new ArrayList<>(buttons)) if (b.click(mouseX, mouseY)) return;
        }
    }

    // ================================================================ task window

    private class TaskWidget {
        final int x, y;
        final TexButton close;
        final List<ReplicationTask> taskList = new ArrayList<>();
        List<ReplicationTask> visible = new ArrayList<>();
        final Map<UUID, TexButton> cancelButtons = new HashMap<>();
        float scroll;
        boolean scrolling;

        TaskWidget(int x, int y) {
            this.x = x;
            this.y = y;
            close = new TexButton(x + 239, y + 8, 9, 9, BUTTONS, 247, 50, 238, 50, "tooltip.replication.close", null, 0, GuiTerminal.this::disableTasks);
            refresh();
        }

        void refresh() {
            int before = taskList.size();
            taskList.clear();
            taskList.addAll(ClientStorage.CLIENT_TASK_STORAGE.getOrDefault(network, new LinkedHashMap<>()).values());
            if (before != taskList.size() || visible.isEmpty()) scrollTo(scroll);
            else scrollTo(scroll);
        }

        int rowCount() {
            return MathHelper.ceil(taskList.size() / 3.0) - 9;
        }

        void scrollTo(float s) {
            int row = Math.max((int) (s * rowCount() + 0.5), 0);
            visible = new ArrayList<>();
            for (int j = 0; j < 9; ++j) for (int k = 0; k < 3; ++k) {
                int l = k + (j + row) * 3;
                if (l >= 0 && l < taskList.size()) visible.add(taskList.get(l));
            }
        }

        void scroll(double amount) {
            if (taskList.size() <= 27) return;
            scroll = MathHelper.clamp(scroll - (float) (amount / rowCount()), 0, 1);
            scrollTo(scroll);
        }

        void drag(int mouseY) {
            if (!scrolling) return;
            int i = y + 23 + 1, j = i + 88 - 2;
            scroll = MathHelper.clamp((mouseY - i - 7.5F) / ((j - i) - 15.0F), 0, 1);
            scrollTo(scroll);
        }

        void render(int mouseX, int mouseY) {
            mc.getTextureManager().bindTexture(TASKS);
            drawTexturedModalRect(x, y, 0, 0, 256, 256);
            fontRenderer.drawString(I18n.format("replication.crafting_tasks"), x + 10, y + 10, GREEN);
            mc.getTextureManager().bindTexture(BUTTONS);
            drawTexturedModalRect(x + 256, y + 23, 27, 0, 20, 108);
            drawTexturedModalRect(x + 256 + 1, y + 23 + (int) ((88 - 5) * scroll) + 1 + 9, 245, 0, 11, 5);
            close.draw(GuiTerminal.this, mouseX, mouseY);
            String t = close.tooltip();
            if (t != null) pendingTooltip.add(t);
            for (int i = 0; i < visible.size(); i++) renderTask(visible.get(i), x + 8 + (i % 3) * 81, y + 25 + (i / 3) * 25, mouseX, mouseY);
        }

        void renderTask(ReplicationTask task, int tx, int ty, int mouseX, int mouseY) {
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemAndEffectIntoGUI(task.getReplicatingStack(), tx + 2, ty + 2);
            RenderHelper.disableStandardItemLighting();
            TexButton cancel = cancelButtons.computeIfAbsent(task.getUuid(), u -> new TexButton(0, 0, 5, 5, BUTTONS, 251, 59, 246, 59, "tooltip.replication.terminal.cancel_task", null, 0,
                    () -> Replication.NETWORK.sendToServer(new PacketTaskCancel(task.getUuid().toString(), network))));
            cancel.x = tx + 72;
            cancel.y = ty + 1;
            cancel.draw(GuiTerminal.this, mouseX, mouseY);
            String tip = cancel.tooltip();
            if (tip != null) pendingTooltip.add(tip);
            GlStateManager.pushMatrix();
            float scale = 0.6f;
            GlStateManager.scale(scale, scale, scale);
            String display = I18n.format("tooltip.replication.terminal.amount") + NumberUtils.getFormatedBigNumber(task.getCurrentAmount()) + "/" + NumberUtils.getFormatedBigNumber(task.getTotalAmount());
            if (task.isInfinteMode()) display = I18n.format("replication.infinite");
            fontRenderer.drawString(display, (int) ((tx + 16 + 13) / scale), (int) ((ty + 3) / scale), GREEN);
            fontRenderer.drawString(I18n.format("tooltip.replication.terminal.workers") + NumberUtils.getFormatedBigNumber(task.getReplicatorsOnTask().size()), (int) ((tx + 16 + 13) / scale), (int) ((ty + 3 + 6) / scale), GREEN);
            fontRenderer.drawString(I18n.format("tooltip.replication.terminal.mode") + I18n.format("tooltip.replication.terminal." + task.getMode().name().toLowerCase(Locale.ROOT)), (int) ((tx + 16 + 13) / scale), (int) ((ty + 3 + 12) / scale), GREEN);
            GlStateManager.popMatrix();
            if (mouseX > tx + 2 && mouseX < tx + 19 && mouseY > ty + 2 && mouseY < ty + 19) pendingItemTooltip = task.getReplicatingStack();
        }

        void click(int mouseX, int mouseY, int mouseButton) {
            if (mouseButton != 0) return;
            if (mouseX >= x + 256 && mouseY >= y + 23 && mouseX < x + 256 + 9 && mouseY < y + 23 + 88) {
                scrolling = taskList.size() > 27;
                drag(mouseY);
                return;
            }
            if (close.click(mouseX, mouseY)) return;
            for (ReplicationTask task : visible) {
                TexButton cancel = cancelButtons.get(task.getUuid());
                if (cancel != null && cancel.isOver(mouseX, mouseY) && GuiScreen.isShiftKeyDown()) {
                    cancel.click(mouseX, mouseY);
                    return;
                }
            }
        }
    }

    // ================================================================ MatterOpedia

    private class OpediaWidget {
        final int x, y;
        final GuiTextField searchBox;
        final TexButton close, sortType, sortDirection;
        int sortingTypeState, sortingDirectionState;
        final List<Object[]> all = new ArrayList<>(); // {ItemStack, MatterCompound}
        List<Object[]> visible = new ArrayList<>();
        MatterType searchMatterType = MatterType.EARTH;
        int searchMatterAmount;
        int filteringMode; // 0 none, 1 =, 2 <, 3 >, 4 !, 5 *
        float scroll;
        boolean scrolling;

        OpediaWidget(int x, int y, String defaultSearch) {
            this.x = x;
            this.y = y;
            sortingTypeState = tile.matterOpediaSortingTypeValue;
            sortingDirectionState = tile.matterOpediaSortingDirection;
            close = new TexButton(x + 176, y + 10, 9, 9, BUTTONS, 247, 50, 238, 50, "tooltip.replication.close", null, 0, GuiTerminal.this::disableOpedia);
            searchBox = new GuiTextField(2, fontRenderer, x + 85, y + 12, 79, 13);
            searchBox.setMaxStringLength(50);
            searchBox.setEnableBackgroundDrawing(false);
            searchBox.setTextColor(GREEN);
            searchBox.setText(defaultSearch);
            sortType = new TexButton(x + 10, y + 10, 9, 9, BUTTONS, 247, 5, 238, 5, null, null, 0, () -> {
                sortingTypeState = (sortingTypeState + 1) % 2;
                tile.matterOpediaSortingTypeValue = sortingTypeState;
                sendConfig("MATTEROPEDIA_TYPE", sortingTypeState);
                scroll = 0;
                scrollTo(0);
            }).withState(() -> sortingTypeState).withTooltip(() -> "tooltip.replication.terminal.matteropedia_type.state_" + sortingTypeState);
            sortDirection = new TexButton(x + 20, y + 10, 9, 9, BUTTONS, 247, 23, 238, 23, null, null, 0, () -> {
                sortingDirectionState = (sortingDirectionState + 1) % 2;
                tile.matterOpediaSortingDirection = sortingDirectionState;
                sendConfig("MATTEROPEDIA_DIRECTION", sortingDirectionState);
                scroll = 0;
                scrollTo(0);
            }).withState(() -> sortingDirectionState).withTooltip(() -> "tooltip.replication.terminal.matteropedia_direction.state_" + sortingDirectionState);
            for (Map.Entry<String, MatterCompound> e : ClientReplicationCalculation.DEFAULT_MATTER_COMPOUND.entrySet()) {
                ItemStack stack = ItemKeys.fromKey(e.getKey());
                if (!stack.isEmpty()) all.add(new Object[]{stack, e.getValue()});
            }
            cacheMatterType();
            scrollTo(0);
        }

        double amountFor(Object[] d, MatterType type) {
            MatterValue v = ((MatterCompound) d[1]).getValues().get(type);
            return v == null ? 0 : v.getAmount();
        }

        void cacheMatterType() {
            String s = searchBox.getText();
            String matterType = s;
            searchMatterAmount = 0;
            if (s.contains("=")) {
                filteringMode = 1;
                matterType = clean(s, "=");
            } else if (s.contains("<")) {
                filteringMode = 2;
                matterType = clean(s, "<");
            } else if (s.contains(">")) {
                filteringMode = 3;
                matterType = clean(s, ">");
            } else if (s.startsWith("!")) {
                filteringMode = 4;
                matterType = s.replaceFirst("!", "");
            } else if (s.startsWith("*")) {
                filteringMode = 5;
                matterType = s.replaceFirst("\\*", "");
            } else {
                filteringMode = 0;
            }
            searchMatterType = MatterType.EARTH;
            for (MatterType type : MatterType.values()) {
                if (I18n.format(type.getTranslationKey()).toLowerCase(Locale.ROOT).contains(matterType.toLowerCase(Locale.ROOT))) {
                    searchMatterType = type;
                    break;
                }
            }
        }

        String clean(String input, String split) {
            String[] parts = input.split(split);
            if (parts.length == 2) {
                try {
                    searchMatterAmount = Integer.parseInt(parts[1].trim());
                } catch (Exception ignored) {
                }
                return parts[0];
            }
            return input;
        }

        List<Object[]> filtered() {
            MatterType t = searchMatterType;
            return all.stream().filter(d -> {
                double a = amountFor(d, t);
                switch (filteringMode) {
                    case 1:
                        return a == searchMatterAmount;
                    case 2:
                        return a < searchMatterAmount;
                    case 3:
                        return a > searchMatterAmount;
                    case 4:
                        return a == 0;
                    case 5:
                        return a > 0 && ((MatterCompound) d[1]).getValues().size() == 1;
                    default:
                        return a > 0;
                }
            }).collect(Collectors.toList());
        }

        int rowCount() {
            return MathHelper.ceil(filtered().size() / 9.0) - 7;
        }

        void scrollTo(float s) {
            int row = Math.max((int) (s * rowCount() + 0.5), 0);
            List<Object[]> list = filtered();
            Comparator<Object[]> comparator = Comparator.comparingDouble(d -> amountFor(d, searchMatterType));
            if (sortingTypeState == 1) comparator = Comparator.<Object[], String>comparing(d -> ((ItemStack) d[0]).getDisplayName().toLowerCase(Locale.ROOT)).reversed();
            if (sortingDirectionState == 1) comparator = comparator.reversed();
            list.sort(comparator);
            visible = new ArrayList<>();
            for (int j = 0; j < 7; ++j) for (int k = 0; k < 9; ++k) {
                int l = k + (j + row) * 9;
                if (l >= 0 && l < list.size()) visible.add(list.get(l));
            }
        }

        void scroll(double amount) {
            if (filtered().size() <= 63) return;
            scroll = MathHelper.clamp(scroll - (float) (amount / rowCount()), 0, 1);
            scrollTo(scroll);
        }

        void drag(int mouseY) {
            if (!scrolling) return;
            int i = y + 23 + 1, j = i + 88 - 2;
            scroll = MathHelper.clamp((mouseY - i - 7.5F) / ((j - i) - 15.0F), 0, 1);
            scrollTo(scroll);
        }

        void render(int mouseX, int mouseY) {
            drawCenteredString(fontRenderer, I18n.format("replication.matteropedia"), x + 98, y - 10, GREEN);
            GlStateManager.color(1, 1, 1, 1);
            mc.getTextureManager().bindTexture(OPEDIA);
            drawTexturedModalRect(x, y, 0, 0, 195, 256);
            mc.getTextureManager().bindTexture(BUTTONS);
            int k = y + 28;
            drawTexturedModalRect(x + 175, k + (int) ((88 - 5) * scroll), 245, 0, 11, 5);
            searchBox.drawTextBox();
            for (TexButton b : new TexButton[]{close, sortType, sortDirection}) {
                b.draw(GuiTerminal.this, mouseX, mouseY);
                String t = b.tooltip();
                if (t != null) pendingTooltip.add(t);
            }
            RenderHelper.enableGUIStandardItemLighting();
            for (int i = 0; i < visible.size(); i++) {
                Object[] d = visible.get(i);
                int ix = x + (i % 9) * 18 + 9, iy = y + (i / 9) * 18 + 26;
                itemRender.renderItemAndEffectIntoGUI((ItemStack) d[0], ix + 2, iy + 2);
                double amount = amountFor(d, searchMatterType);
                if (amount > 0) {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(0, 0, 200);
                    GlStateManager.disableLighting();
                    float scale = 0.5f;
                    String display = NumberUtils.getFormatedBigNumber(amount);
                    GlStateManager.scale(scale, scale, scale);
                    fontRenderer.drawStringWithShadow(display, (ix + 18) / scale - fontRenderer.getStringWidth(display), (iy + 14) / scale, 0xFFFFFF);
                    GlStateManager.popMatrix();
                    RenderHelper.enableGUIStandardItemLighting();
                }
                if (mouseX > ix + 2 && mouseX < ix + 19 && mouseY > iy + 2 && mouseY < iy + 19) pendingItemTooltip = (ItemStack) d[0];
            }
            RenderHelper.disableStandardItemLighting();
        }

        ItemStack stackAt(int mouseX, int mouseY) {
            for (int i = 0; i < visible.size(); i++) {
                int ix = x + (i % 9) * 18 + 9, iy = y + (i / 9) * 18 + 26;
                if (mouseX > ix + 2 && mouseX < ix + 19 && mouseY > iy + 2 && mouseY < iy + 19) return (ItemStack) visible.get(i)[0];
            }
            return ItemStack.EMPTY;
        }

        boolean click(int mouseX, int mouseY, int mouseButton) {
            if (mouseButton != 0) return false;
            if (mouseX >= x + 176 && mouseY >= y + 27 && mouseX < x + 185 && mouseY < y + 117) {
                scrolling = filtered().size() > 63;
                drag(mouseY);
                return true;
            }
            searchBox.mouseClicked(mouseX, mouseY, mouseButton);
            if (searchBox.isFocused()) return true;
            return close.click(mouseX, mouseY) || sortDirection.click(mouseX, mouseY) || sortType.click(mouseX, mouseY);
        }
    }

    static List<String> stackTooltip(ItemStack stack) {
        return stack.getTooltip(net.minecraft.client.Minecraft.getMinecraft().player, ITooltipFlag.TooltipFlags.NORMAL);
    }
}
