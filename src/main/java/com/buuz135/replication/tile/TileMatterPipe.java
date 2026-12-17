package com.buuz135.replication.tile;

import com.buuz135.replication.ReplicationConfig;
import com.buuz135.replication.network.MatterNetwork;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

import javax.annotation.Nullable;

/** Upstream MatterPipeBlockEntity: exposes the network power buffer and pushes it into adjacent machines every 2 ticks. */
public class TileMatterPipe extends TileNetwork {

    @Override
    public void serverTick() {
        if (world.getTotalWorldTime() % 2 != 0) return;
        MatterNetwork network = getNetwork();
        if (network == null) return;
        for (EnumFacing dir : EnumFacing.VALUES) {
            TileEntity tile = world.getTileEntity(pos.offset(dir));
            if (tile == null || tile instanceof TileMatterPipe) continue;
            if (!tile.hasCapability(CapabilityEnergy.ENERGY, dir.getOpposite())) continue;
            IEnergyStorage storage = tile.getCapability(CapabilityEnergy.ENERGY, dir.getOpposite());
            if (storage == null || !storage.canReceive()) continue;
            int simulated = network.getEnergyStorage().extractEnergy(ReplicationConfig.matterPipe.POWER_TRANSFER, true);
            int received = storage.receiveEnergy(simulated, false);
            network.getEnergyStorage().extractEnergy(received, false);
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityEnergy.ENERGY) return world != null && !world.isRemote && getNetwork() != null;
        return super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityEnergy.ENERGY) {
            MatterNetwork network = world == null || world.isRemote ? null : getNetwork();
            return network == null ? null : CapabilityEnergy.ENERGY.cast(network.getEnergyStorage());
        }
        return super.getCapability(capability, facing);
    }
}
