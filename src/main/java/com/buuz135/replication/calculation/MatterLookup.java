package com.buuz135.replication.calculation;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** Server reads the calculated values, the client reads the synced copy (slot filters run on both sides). */
public final class MatterLookup {
    private MatterLookup() {
    }

    @Nullable
    public static MatterCompound get(@Nullable World world, ItemStack stack) {
        if (world != null && world.isRemote) return ClientReplicationCalculation.getMatterCompound(stack);
        return ReplicationCalculation.getMatterCompound(stack);
    }
}
