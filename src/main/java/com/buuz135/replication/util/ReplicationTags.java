package com.buuz135.replication.util;

import com.buuz135.replication.ReplicationConfig;
import net.minecraft.item.ItemStack;

import java.util.function.Supplier;

/** Stand-ins for the replication:* item tags, backed by config lists (modid:item or modid:item@meta). */
public enum ReplicationTags {
    CANT_BE_SCANNED(() -> ReplicationConfig.tags.CANT_BE_SCANNED),
    CANT_BE_DISINTEGRATED(() -> ReplicationConfig.tags.CANT_BE_DISINTEGRATED),
    SKIP_CALCULATION(() -> ReplicationConfig.tags.SKIP_CALCULATION),
    DONT_CHECK_FOR_CRAFTING_RESULT(() -> ReplicationConfig.tags.DONT_CHECK_FOR_CRAFTING_RESULT);

    private final Supplier<String[]> entries;

    ReplicationTags(Supplier<String[]> entries) {
        this.entries = entries;
    }

    public boolean contains(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem().getRegistryName() == null) return false;
        String key = ItemKeys.key(stack);
        String id = stack.getItem().getRegistryName().toString();
        for (String s : entries.get()) if (s.equals(key) || s.equals(id)) return true;
        return false;
    }
}
