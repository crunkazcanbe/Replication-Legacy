package com.buuz135.replication.tile;

import com.buuz135.replication.api.MatterTank;
import com.buuz135.replication.network.MatterNetwork;
import com.buuz135.replication.network.NetworkManager;
import net.minecraft.nbt.NBTTagCompound;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Upstream NetworkBlockEntity: joins the matter network when loaded and owns the machine's matter tanks. */
public abstract class TileNetwork extends TileBase {

    private final List<MatterTank> matterTanks = new ArrayList<>();

    @Override
    public void onLoad() {
        super.onLoad();
        if (!world.isRemote) {
            NetworkManager manager = NetworkManager.get(world);
            if (!manager.hasElement(pos)) manager.addElement(pos);
        }
    }

    public MatterTank addMatterTank(MatterTank tank) {
        Runnable change = tank.getOnContentChange();
        tank.setOnContentChange(() -> {
            markForUpdate();
            change.run();
        });
        matterTanks.add(tank);
        return tank;
    }

    public List<MatterTank> getMatterTankComponents() {
        return matterTanks;
    }

    @Nullable
    public MatterNetwork getNetwork() {
        if (world == null || world.isRemote) return null;
        return NetworkManager.get(world).getNetworkAt(pos);
    }

    /** Titanium ButtonClickNetworkMessage target. */
    public void handleButtonMessage(int id, net.minecraft.entity.player.EntityPlayer player, NBTTagCompound compound) {
    }

    /** Client side: GUIs and renderers read the synced values directly from the tile. */
    public int getTitleColor() {
        return 0x72e567;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        for (MatterTank tank : matterTanks) if (compound.hasKey(tank.getName())) tank.readFromNBT(compound.getCompoundTag(tank.getName()));
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        for (MatterTank tank : matterTanks) compound.setTag(tank.getName(), tank.writeToNBT(new NBTTagCompound()));
        return compound;
    }

    /** Inventories shown as slots in the machine GUI. */
    public java.util.List<com.buuz135.replication.util.MachineInventory> guiInventories() {
        return java.util.Collections.emptyList();
    }
}
