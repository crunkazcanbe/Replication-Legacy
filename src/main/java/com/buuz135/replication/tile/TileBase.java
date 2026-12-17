package com.buuz135.replication.tile;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** Save + client sync plumbing (what Titanium's @Save/syncObject does upstream): changes are pushed at most every 2 ticks. */
public abstract class TileBase extends TileEntity implements ITickable {

    private boolean syncPending;

    public void markForUpdate() {
        syncPending = true;
        markDirty();
    }

    @Override
    public void update() {
        if (world.isRemote) {
            clientTick();
            return;
        }
        serverTick();
        if (syncPending && world.getTotalWorldTime() % 2 == 0) {
            syncPending = false;
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 2);
        }
    }

    public void serverTick() {
    }

    public void clientTick() {
    }

    public boolean isServer() {
        return world != null && !world.isRemote;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        readFromNBT(pkt.getNbtCompound());
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newSate) {
        return oldState.getBlock() != newSate.getBlock();
    }
}
