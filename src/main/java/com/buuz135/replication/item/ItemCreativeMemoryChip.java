package com.buuz135.replication.item;

import com.buuz135.replication.api.IMatterPatternHolder;
import com.buuz135.replication.api.MatterPattern;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Every registered item as a finished pattern (upstream: BuiltInRegistries.ITEM default instances). */
public class ItemCreativeMemoryChip extends ItemReplication implements IMatterPatternHolder<ItemStack> {

    private static List<MatterPattern> cache;

    public ItemCreativeMemoryChip() {
        super("creative_memory_chip");
        setMaxStackSize(1);
    }

    @Override
    public int getPatternSlots(ItemStack element) {
        return Integer.MAX_VALUE;
    }

    @Override
    public List<MatterPattern> getPatterns(World world, ItemStack element) {
        if (cache == null) {
            List<MatterPattern> items = new ArrayList<>();
            for (Item item : ForgeRegistries.ITEMS.getValuesCollection()) items.add(new MatterPattern(new ItemStack(item), 1));
            cache = items;
        }
        return cache;
    }
}
