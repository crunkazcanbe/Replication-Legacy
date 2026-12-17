package com.buuz135.replication.api;

import net.minecraft.world.World;

import java.util.List;

public interface IMatterPatternHolder<T> {
    int getPatternSlots(T element);

    List<MatterPattern> getPatterns(World world, T element);
}
