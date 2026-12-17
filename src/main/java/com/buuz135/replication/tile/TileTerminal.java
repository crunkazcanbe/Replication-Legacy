package com.buuz135.replication.tile;

import com.buuz135.replication.gui.ContainerTerminal;
import com.buuz135.replication.util.MachineInventory;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TileTerminal extends TileNetwork {

    public final MachineInventory output;
    public int sortingTypeValue = 0;
    public int sortingDirection = 1;
    public int matterOpediaSortingTypeValue = 0;
    public int matterOpediaSortingDirection = 1;
    private final TerminalPlayerTracker terminalPlayerTracker = new TerminalPlayerTracker();

    public TileTerminal() {
        output = new MachineInventory("output", 11, 131, 18).setSlotPosition(i -> new int[]{(i % 9) * 18, (i / 9) * 18}).setOnSlotChanged(i -> markDirty());
    }

    @Override
    public void serverTick() {
        terminalPlayerTracker.checkIfValid();
    }

    public TerminalPlayerTracker getTerminalPlayerTracker() {
        return terminalPlayerTracker;
    }

    @Override
    public void handleButtonMessage(int id, EntityPlayer player, NBTTagCompound compound) {
        if (id == 999) {
            String type = compound.getString("type");
            int value = compound.getInteger("state");
            if (type.equals("SORTING_TYPE")) sortingTypeValue = value;
            else if (type.equals("SORTING_DIRECTION")) sortingDirection = value;
            else if (type.equals("MATTEROPEDIA_TYPE")) matterOpediaSortingTypeValue = value;
            else if (type.equals("MATTEROPEDIA_DIRECTION")) matterOpediaSortingDirection = value;
            markDirty();
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(output);
        return super.getCapability(capability, facing);
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        output.deserializeNBT(compound.getCompoundTag("output"));
        sortingTypeValue = compound.getInteger("sortingTypeValue");
        sortingDirection = compound.hasKey("sortingDirection") ? compound.getInteger("sortingDirection") : 1;
        matterOpediaSortingTypeValue = compound.getInteger("matterOpediaSortingTypeValue");
        matterOpediaSortingDirection = compound.hasKey("matterOpediaSortingDirection") ? compound.getInteger("matterOpediaSortingDirection") : 1;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setTag("output", output.serializeNBT());
        compound.setInteger("sortingTypeValue", sortingTypeValue);
        compound.setInteger("sortingDirection", sortingDirection);
        compound.setInteger("matterOpediaSortingTypeValue", matterOpediaSortingTypeValue);
        compound.setInteger("matterOpediaSortingDirection", matterOpediaSortingDirection);
        return compound;
    }

    public static class TerminalPlayerTracker {
        private List<EntityPlayerMP> players = new ArrayList<>();
        private List<UUID> uuidsToRemove = new ArrayList<>();
        private List<EntityPlayerMP> playersToAdd = new ArrayList<>();

        public void checkIfValid() {
            List<EntityPlayerMP> output = new ArrayList<>(playersToAdd);
            for (EntityPlayerMP player : players) {
                if (player.openContainer instanceof ContainerTerminal && !uuidsToRemove.contains(player.getUniqueID()) && !output.contains(player)) output.add(player);
            }
            players = output;
            uuidsToRemove = new ArrayList<>();
            playersToAdd = new ArrayList<>();
        }

        public void removePlayer(EntityPlayerMP player) {
            uuidsToRemove.add(player.getUniqueID());
        }

        public void addPlayer(EntityPlayerMP player) {
            playersToAdd.add(player);
        }

        public List<EntityPlayerMP> getPlayers() {
            List<EntityPlayerMP> all = new ArrayList<>(players);
            for (EntityPlayerMP p : playersToAdd) if (!all.contains(p)) all.add(p);
            return all;
        }
    }
}
