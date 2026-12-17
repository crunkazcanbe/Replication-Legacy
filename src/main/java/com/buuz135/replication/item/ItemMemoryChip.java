package com.buuz135.replication.item;

import com.buuz135.replication.api.IMatterPatternHolder;
import com.buuz135.replication.api.IMatterPatternModifier;
import com.buuz135.replication.api.MatterPattern;
import com.buuz135.replication.util.ItemKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** 16 pattern slots stored in the "ChipPatterns" tag (upstream data component CHIP_PATTERNS). */
public class ItemMemoryChip extends ItemReplication implements IMatterPatternHolder<ItemStack>, IMatterPatternModifier<ItemStack> {

    public ItemMemoryChip() {
        super("memory_chip");
        setMaxStackSize(1);
    }

    @Override
    public int getPatternSlots(ItemStack element) {
        return 16;
    }

    @Override
    public List<MatterPattern> getPatterns(World world, ItemStack element) {
        List<MatterPattern> items = new ArrayList<>();
        if (element.hasTagCompound() && element.getTagCompound().hasKey("ChipPatterns")) {
            NBTTagCompound tag = element.getTagCompound().getCompoundTag("ChipPatterns");
            for (int i = 0; i < getPatternSlots(element); i++) {
                MatterPattern pattern = new MatterPattern();
                if (tag.hasKey(i + "")) pattern.deserializeNBT(tag.getCompoundTag(i + ""));
                items.add(pattern);
            }
        }
        return items;
    }

    @Nullable
    @Override
    public ModifierAction addPattern(World world, ItemStack element, ItemStack stack, float progress) {
        List<MatterPattern> current = getPatterns(world, element).stream().filter(p -> !p.getStack().isEmpty()).collect(Collectors.toList());
        for (MatterPattern pattern : current) {
            if (ItemKeys.sameItemSameTags(pattern.getStack(), stack)) {
                pattern.setCompletion(Math.min(1, pattern.getCompletion() + progress));
                savePatterns(element, current);
                if (pattern.getCompletion() >= 1 && current.size() >= getPatternSlots(element)) return ModifierAction.isFull(pattern);
                return ModifierAction.canKeepAdding(pattern);
            }
        }
        if (current.size() >= getPatternSlots(element)) return ModifierAction.isFull(null);
        MatterPattern newPattern = new MatterPattern(stack, progress);
        current.add(newPattern);
        savePatterns(element, current);
        return ModifierAction.canKeepAdding(newPattern);
    }

    @Override
    public void removePattern(World world, ItemStack element, ItemStack stack) {
        List<MatterPattern> patterns = getPatterns(world, element).stream().filter(p -> !p.getStack().isEmpty()).filter(p -> !ItemKeys.sameItemSameTags(p.getStack(), stack)).collect(Collectors.toList());
        savePatterns(element, patterns);
    }

    private void savePatterns(ItemStack stack, List<MatterPattern> patterns) {
        NBTTagCompound tag = new NBTTagCompound();
        for (int i = 0; i < patterns.size(); i++) tag.setTag(i + "", patterns.get(i).serializeNBT());
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound().setTag("ChipPatterns", tag);
    }

    @Override
    public boolean hasShiftDetails() {
        return true;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addTooltipDetails(boolean shift, ItemStack stack, List<String> tooltip) {
        if (!shift) return;
        int full = 0;
        for (MatterPattern pattern : getPatterns(Minecraft.getMinecraft().world, stack)) {
            if (pattern.getStack().isEmpty()) continue;
            String line = "§a - " + (pattern.getCompletion() >= 1 ? TextFormatting.GOLD : TextFormatting.WHITE) + pattern.getStack().getDisplayName();
            if (pattern.getCompletion() < 1) line += TextFormatting.RED + " " + new DecimalFormat("##.## %").format(pattern.getCompletion());
            tooltip.add(line);
            ++full;
        }
        if (full < getPatternSlots(stack)) tooltip.add(TextFormatting.WHITE + I18n.format("tooltip.replication.memory_chip_slot", TextFormatting.GOLD + String.valueOf(getPatternSlots(stack) - full) + TextFormatting.WHITE));
    }
}
