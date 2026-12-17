package com.buuz135.replication.tile;

import com.buuz135.replication.block.INetworkDirectionalConnection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;

import javax.annotation.Nullable;

/** Upstream ReplicationMachine: a network tile with a 25k FE buffer, exposed on the faces the block can connect on. */
public abstract class TileMachine extends TileNetwork {

    public final MachineEnergy energyStorage = createEnergyStorage();

    protected MachineEnergy createEnergyStorage() {
        return new MachineEnergy(25000, 9, 28);
    }

    public MachineEnergy getEnergyStorage() {
        return energyStorage;
    }

    protected boolean energyFace(@Nullable EnumFacing facing) {
        if (facing == null) return true;
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof INetworkDirectionalConnection && ((INetworkDirectionalConnection) state.getBlock()).canConnect(world, pos, state, facing);
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityEnergy.ENERGY) return energyFace(facing);
        return super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityEnergy.ENERGY) return energyFace(facing) ? CapabilityEnergy.ENERGY.cast(energyStorage) : null;
        return super.getCapability(capability, facing);
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        energyStorage.setEnergy(compound.getInteger("energyStorage"));
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("energyStorage", energyStorage.getEnergyStored());
        return compound;
    }

    public class MachineEnergy extends EnergyStorage {
        public final int posX;
        public final int posY;

        public MachineEnergy(int capacity, int posX, int posY) {
            super(capacity, capacity, 0);
            this.posX = posX;
            this.posY = posY;
        }

        public void setEnergy(int energy) {
            this.energy = Math.max(0, Math.min(capacity, energy));
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int r = super.receiveEnergy(maxReceive, simulate);
            if (r > 0 && !simulate) markForUpdate();
            return r;
        }

        /** Internal use by the machine itself (the capability side cannot extract). */
        public int consume(int amount) {
            int r = Math.min(energy, amount);
            if (r > 0) {
                energy -= r;
                markForUpdate();
            }
            return r;
        }
    }
}
