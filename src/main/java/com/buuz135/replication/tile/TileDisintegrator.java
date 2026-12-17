package com.buuz135.replication.tile;

import com.buuz135.replication.ReplicationConfig;
import com.buuz135.replication.api.IMatterTanksSupplier;
import com.buuz135.replication.api.MatterStack;
import com.buuz135.replication.api.MatterTank;
import com.buuz135.replication.block.BlockMachine;
import com.buuz135.replication.calculation.MatterCompound;
import com.buuz135.replication.calculation.MatterLookup;
import com.buuz135.replication.calculation.MatterValue;
import com.buuz135.replication.calculation.ReplicationCalculation;
import com.buuz135.replication.util.MachineInventory;
import com.buuz135.replication.util.NumberUtils;
import com.buuz135.replication.util.ReplicationTags;
import com.buuz135.replication.util.Sideness;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

public class TileDisintegrator extends TileMachine implements IMatterTanksSupplier {

    public final MachineInventory input;
    public int progress;
    private final Queue<MatterStack> queuedMatterStacks = new ArrayDeque<>();

    public TileDisintegrator() {
        input = new MachineInventory("input", 29, 30, 3)
                .setInputFilter((stack, slot) -> MatterLookup.get(world, stack) != null)
                .setOutputFilter((stack, slot) -> false)
                .setSlotLimit(64)
                .setSlotPosition(i -> new int[]{0, 18 * i})
                .setOnSlotChanged(i -> markForUpdate());
        for (int i = 1; i <= 6; i++) {
            addMatterTank(new MatterTank("tank" + i, ReplicationConfig.disintegrator.TANK_CAPACITY, 42 + i * 18, 28).setTankAction(MatterTank.Action.DRAIN));
        }
    }

    public int getMaxProgress() {
        return ReplicationConfig.disintegrator.MAX_PROGRESS;
    }

    private boolean canIncrease() {
        if (ReplicationCalculation.STATUS != ReplicationCalculation.MatterCalculationStatus.CALCULATED) return false;
        if (!queuedMatterStacks.isEmpty()) return false;
        if (energyStorage.getEnergyStored() < ReplicationConfig.disintegrator.POWER_USAGE) return false;
        for (int i = 0; i < input.getSlots(); i++) if (!input.getStackInSlot(i).isEmpty()) return true;
        return false;
    }

    private void onFinish() {
        for (int i = 0; i < input.getSlots(); i++) {
            ItemStack stack = input.getStackInSlot(i);
            if (!stack.isEmpty() && !ReplicationTags.CANT_BE_DISINTEGRATED.contains(stack) && energyStorage.getEnergyStored() >= ReplicationConfig.disintegrator.POWER_USAGE) {
                MatterCompound data = ReplicationCalculation.getMatterCompound(stack);
                if (data != null) {
                    for (MatterValue value : data.getValues().values()) queuedMatterStacks.add(new MatterStack(value.getMatter(), NumberUtils.customCeil(value.getAmount())));
                    stack.shrink(1);
                    input.setStackInSlot(i, stack);
                    energyStorage.consume(ReplicationConfig.disintegrator.POWER_USAGE);
                }
            }
        }
        markForUpdate();
    }

    @Override
    public void serverTick() {
        if (canIncrease()) {
            progress++;
            if (progress >= getMaxProgress()) {
                onFinish();
                progress = 0;
            }
            markForUpdate();
        }
        if (world.getTotalWorldTime() % 5 == 0) splitItems();
        if (!queuedMatterStacks.isEmpty()) {
            MatterStack peeked = queuedMatterStacks.peek();
            if (peeked.getAmount() <= 0) {
                queuedMatterStacks.poll();
                return;
            }
            for (MatterTank tank : getMatterTankComponents()) {
                if (!tank.isEmpty() && tank.getMatter().isMatterEqual(peeked) && tank.fillForced(peeked, false) <= peeked.getAmount()) {
                    peeked.setAmount(peeked.getAmount() - tank.fillForced(peeked, true));
                    markForUpdate();
                    if (peeked.isEmpty()) {
                        queuedMatterStacks.poll();
                        return;
                    }
                }
            }
            for (MatterTank tank : getMatterTankComponents()) {
                if (tank.isEmpty()) {
                    peeked.setAmount(peeked.getAmount() - tank.fillForced(peeked, true));
                    markForUpdate();
                    if (peeked.isEmpty()) {
                        queuedMatterStacks.poll();
                        return;
                    }
                }
            }
        }
    }

    public void splitItems() {
        for (int i = 0; i < input.getSlots(); i++) {
            ItemStack stack = input.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            for (int j = 0; j < input.getSlots(); j++) {
                if (i == j) continue;
                ItemStack other = input.getStackInSlot(j);
                if (stack.getCount() > 1 && other.isEmpty()) {
                    ItemStack copied = stack.copy();
                    copied.setCount(1);
                    stack.shrink(1);
                    input.setStackInSlot(j, copied);
                    input.setStackInSlot(i, stack);
                } else if (ItemStack.areItemsEqual(stack, other) && ItemStack.areItemStackTagsEqual(stack, other) && stack.getCount() > other.getCount() + 1) {
                    other.grow(1);
                    stack.shrink(1);
                    input.setStackInSlot(j, other);
                    input.setStackInSlot(i, stack);
                }
            }
        }
    }

    @Override
    public List<? extends MatterTank> getTanks() {
        return getMatterTankComponents();
    }

    @Override
    public int getPriority() {
        return 0;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return itemFace(facing);
        return super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return itemFace(facing) ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(input.automation()) : null;
        return super.getCapability(capability, facing);
    }

    private boolean itemFace(@Nullable EnumFacing facing) {
        if (facing == null) return true;
        Sideness s = Sideness.of(facing, BlockMachine.facing(world, pos));
        return s == Sideness.BOTTOM || s == Sideness.BACK || s == Sideness.TOP;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        input.deserializeNBT(compound.getCompoundTag("input"));
        progress = compound.getInteger("progress");
        queuedMatterStacks.clear();
        NBTTagCompound queued = compound.getCompoundTag("queuedMatterStacks");
        for (String key : queued.getKeySet()) queuedMatterStacks.add(MatterStack.loadMatterStackFromNBT(queued.getCompoundTag(key)));
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setTag("input", input.serializeNBT());
        compound.setInteger("progress", progress);
        NBTTagCompound queued = new NBTTagCompound();
        int i = 0;
        for (MatterStack stack : queuedMatterStacks) queued.setTag((i++) + "", stack.writeToNBT(new NBTTagCompound()));
        compound.setTag("queuedMatterStacks", queued);
        return compound;
    }

    @Override
    public java.util.List<MachineInventory> guiInventories() {
        return java.util.Collections.singletonList(input);
    }
}
