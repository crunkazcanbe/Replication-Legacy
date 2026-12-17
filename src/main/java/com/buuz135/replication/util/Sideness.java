package com.buuz135.replication.util;

import net.minecraft.util.EnumFacing;

/** Titanium FacingUtil.Sideness: a world direction seen from a block that faces {@code facing}. */
public enum Sideness {
    FRONT, BACK, TOP, BOTTOM, LEFT, RIGHT;

    public static Sideness of(EnumFacing direction, EnumFacing facing) {
        if (direction == EnumFacing.UP) return TOP;
        if (direction == EnumFacing.DOWN) return BOTTOM;
        if (direction == facing) return FRONT;
        if (direction == facing.getOpposite()) return BACK;
        if (direction == facing.rotateY()) return LEFT;
        return RIGHT;
    }
}
