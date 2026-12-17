package com.buuz135.replication.util;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.21 identifies an item by its id alone; 1.12 still has metadata subtypes (dyes, wool, logs...).
 * Matter values are therefore keyed by "modid:item" or "modid:item@meta" for items with subtypes.
 */
public final class ItemKeys {

    private ItemKeys() {
    }

    public static String key(ItemStack stack) {
        if (stack.isEmpty()) return "";
        ResourceLocation rl = stack.getItem().getRegistryName();
        if (rl == null) return "";
        if (stack.getHasSubtypes() && stack.getMetadata() != OreDictionary.WILDCARD_VALUE) return rl + "@" + stack.getMetadata();
        return rl.toString();
    }

    public static ItemStack fromKey(String key) {
        String id = key;
        int meta = 0;
        int at = key.indexOf('@');
        if (at >= 0) {
            id = key.substring(0, at);
            try {
                meta = Integer.parseInt(key.substring(at + 1));
            } catch (NumberFormatException ignored) {
            }
        }
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (item == null) return ItemStack.EMPTY;
        return new ItemStack(item, 1, meta);
    }

    /** Expands wildcard-meta stacks (recipes, ore dictionary) into their real subtypes. */
    public static List<ItemStack> expand(ItemStack stack) {
        List<ItemStack> list = new ArrayList<>();
        if (stack.isEmpty()) return list;
        if (stack.getMetadata() == OreDictionary.WILDCARD_VALUE) {
            if (stack.getHasSubtypes()) {
                NonNullList<ItemStack> subs = NonNullList.create();
                try {
                    stack.getItem().getSubItems(CreativeTabs.SEARCH, subs);
                } catch (Throwable ignored) {
                }
                if (subs.isEmpty()) list.add(new ItemStack(stack.getItem(), 1, 0));
                else list.addAll(subs);
            } else {
                list.add(new ItemStack(stack.getItem(), 1, 0));
            }
        } else {
            list.add(stack);
        }
        return list;
    }

    public static boolean sameItem(ItemStack a, ItemStack b) {
        return key(a).equals(key(b));
    }

    /** Same item and same NBT (upstream ItemStack.isSameItemSameComponents). */
    public static boolean sameItemSameTags(ItemStack a, ItemStack b) {
        return ItemStack.areItemsEqual(a, b) && ItemStack.areItemStackTagsEqual(a, b);
    }
}
