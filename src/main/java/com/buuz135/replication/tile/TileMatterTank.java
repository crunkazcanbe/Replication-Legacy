package com.buuz135.replication.tile;

import com.buuz135.replication.ReplicationConfig;
import com.buuz135.replication.api.*;
import com.buuz135.replication.network.MatterNetwork;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

import java.util.List;

/** Upstream BaseMatterTankBlockEntity (+ LockableMatterTankBundle): one 256k tank with lock, void excess and priority. */
public class TileMatterTank extends TileNetwork implements IMatterTanksSupplier, IMatterTanksConsumer {

    public static final int BUTTON_LOCK = 1;
    public static final int BUTTON_VOID = 234;
    public static final int BUTTON_PRIORITY = 124578;

    private boolean creative;
    public final MatterTank tank;
    public boolean voidExcess;
    public int tankPriority;
    public boolean isLocked;
    public MatterStack filter = MatterStack.EMPTY;
    private MatterType cachedType = MatterType.EMPTY;

    public TileMatterTank() {
        this(false);
    }

    public TileMatterTank(boolean creative) {
        this.creative = creative;
        tank = addMatterTank(new MatterTank("tank", ReplicationConfig.matterTank.CAPACITY, 32, 28)
                .setVoidExcess(() -> voidExcess)
                .setCreative(() -> this.creative)
                .setTankAction(MatterTank.Action.BOTH)
                .setOnContentChange(this::onTankContentChange));
    }

    public boolean isCreative() {
        return creative;
    }

    private void onTankContentChange() {
        if (world == null || world.isRemote) return;
        MatterNetwork network = getNetwork();
        if (network == null) return;
        network.onTankValueChanged(world, cachedType);
        MatterType now = tank.getMatter().getMatterType();
        if (cachedType != now) {
            cachedType = now;
            network.onTankValueChanged(world, cachedType);
        }
    }

    @Override
    public void handleButtonMessage(int id, EntityPlayer player, NBTTagCompound compound) {
        if (id == BUTTON_VOID) voidExcess = !voidExcess;
        if (id == BUTTON_PRIORITY) tankPriority = compound.getInteger("Priority");
        if (id == BUTTON_LOCK) {
            isLocked = !isLocked;
            filter = tank.getMatter().copy();
            updateFilter();
        }
        markForUpdate();
    }

    private void updateFilter() {
        if (isLocked) {
            MatterStack f = filter;
            tank.setInputFilter(stack -> f.isMatterEqual(stack));
        } else {
            filter = MatterStack.EMPTY;
            tank.setInputFilter(stack -> true);
        }
    }

    @Override
    public List<? extends MatterTank> getTanks() {
        return getMatterTankComponents();
    }

    @Override
    public int getPriority() {
        return tankPriority;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        creative = compound.getBoolean("creative") || creative;
        voidExcess = compound.getBoolean("voidExcess");
        tankPriority = compound.getInteger("tankPriority");
        isLocked = compound.getBoolean("Locked");
        filter = MatterStack.loadMatterStackFromNBT(compound.getCompoundTag("Filter"));
        updateFilter();
        if (world != null && !world.isRemote) cachedType = tank.getMatter().getMatterType();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setBoolean("creative", creative);
        compound.setBoolean("voidExcess", voidExcess);
        compound.setInteger("tankPriority", tankPriority);
        compound.setBoolean("Locked", isLocked);
        compound.setTag("Filter", filter.writeToNBT(new NBTTagCompound()));
        return compound;
    }
}
