package com.buuz135.replication;

public class CommonProxy {
    public void preInit() {
    }

    public void init() {
    }

    public void postInit() {
    }

    /** Runs client packet work on the client thread (no-op on servers). */
    public void runClient(Runnable runnable) {
    }

    /** 0 patterns, 1 matter, 2 tasks. */
    public void refreshTerminal(int what) {
    }

    public Object getClientGui(int id, net.minecraft.entity.player.EntityPlayer player, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos) {
        return null;
    }

    public void onCalculationSync(net.minecraft.nbt.NBTTagCompound data) {
    }
}
