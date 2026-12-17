package com.buuz135.replication.tile;

import com.buuz135.replication.ReplicationConfig;
import com.buuz135.replication.ReplicationRegistry;
import com.buuz135.replication.api.IMatterPatternHolder;
import com.buuz135.replication.api.IMatterPatternModifier;
import com.buuz135.replication.block.BlockMachine;
import com.buuz135.replication.calculation.MatterLookup;
import com.buuz135.replication.util.MachineInventory;
import com.buuz135.replication.util.ReplicationTags;
import com.buuz135.replication.util.Sideness;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;

import javax.annotation.Nullable;

public class TileIdentificationChamber extends TileMachine {

    public static final float LOWER_PROGRESS = 0.78f - 0.2f;

    public final MachineInventory input;
    public final MachineInventory memoryChipInput;
    public final MachineInventory memoryChipOutput;
    public int progress;

    public TileIdentificationChamber() {
        input = new MachineInventory("input", 44, 48, 1)
                .setInputFilter((stack, slot) -> MatterLookup.get(world, stack) != null || stack.getItem() == ReplicationRegistry.MATTER_BLUEPRINT)
                .setOutputFilter((stack, slot) -> false)
                .setSlotLimit(1)
                .setOnSlotChanged(i -> markForUpdate());
        memoryChipInput = new MachineInventory("memoryChipInput", 106, 48 - 18, 3)
                .setInputFilter((stack, slot) -> stack.getItem() instanceof IMatterPatternHolder)
                .setOutputFilter((stack, slot) -> false)
                .setSlotPosition(i -> new int[]{0, 18 * i})
                .setOnSlotChanged(i -> markForUpdate());
        memoryChipOutput = new MachineInventory("memoryChipOutput", 142, 48 - 18, 3)
                .setInputFilter((stack, slot) -> false)
                .setOutputFilter((stack, slot) -> true)
                .setSlotPosition(i -> new int[]{0, 18 * i})
                .setOnSlotChanged(i -> markForUpdate());
    }

    public int getMaxProgressBar() {
        return ReplicationConfig.identificationChamber.MAX_PROGRESS * 2;
    }

    /** Scanner sweep for the renderer: goes up then back down. */
    public int getProgress() {
        int max = ReplicationConfig.identificationChamber.MAX_PROGRESS;
        return progress > max ? max * 2 - progress : progress;
    }

    @Override
    public void serverTick() {
        if (canIncrease()) {
            progress++;
            if (progress >= getMaxProgressBar()) {
                onFinish();
                progress = 0;
            }
            markForUpdate();
        }
    }

    private boolean canIncrease() {
        if (energyStorage.getEnergyStored() <= ReplicationConfig.identificationChamber.POWER_USAGE) return false;
        if (input.getStackInSlot(0).isEmpty()) return false;
        if (ReplicationTags.CANT_BE_SCANNED.contains(input.getStackInSlot(0))) return false;
        boolean hasOutputSlot = false;
        for (int i = 0; i < memoryChipOutput.getSlots(); i++) {
            if (memoryChipOutput.getStackInSlot(i).isEmpty()) {
                hasOutputSlot = true;
                break;
            }
        }
        if (!hasOutputSlot) return false;
        for (int i = 0; i < memoryChipInput.getSlots(); i++) if (!memoryChipInput.getStackInSlot(i).isEmpty()) return true;
        return world.getTileEntity(pos.up()) instanceof IMatterPatternModifier;
    }

    @SuppressWarnings("unchecked")
    private void onFinish() {
        ItemStack in = input.getStackInSlot(0);
        if (in.isEmpty()) return;
        for (int i = 0; i < memoryChipInput.getSlots(); i++) {
            ItemStack chip = memoryChipInput.getStackInSlot(i);
            if (!chip.isEmpty() && chip.getItem() instanceof IMatterPatternModifier) {
                IMatterPatternModifier.ModifierAction returned = executeProgress((IMatterPatternModifier<ItemStack>) chip.getItem(), in, chip);
                if (returned != null && returned.getType() == IMatterPatternModifier.ModifierType.FULL && returned.getPattern() != null) {
                    ItemStack exporting = chip.copy();
                    for (int z = 0; z < memoryChipOutput.getSlots(); z++) {
                        if (memoryChipOutput.getStackInSlot(z).isEmpty()) {
                            memoryChipOutput.setStackInSlot(z, exporting);
                            chip.shrink(1);
                            memoryChipInput.setStackInSlot(i, chip);
                            return;
                        }
                    }
                }
                memoryChipInput.setStackInSlot(i, chip); // persist the chip NBT change
                if (returned != null && returned.getPattern() != null) break;
            }
        }
        TileEntity above = world.getTileEntity(pos.up());
        if (above instanceof IMatterPatternModifier && !input.getStackInSlot(0).isEmpty()) {
            executeProgress((IMatterPatternModifier<TileEntity>) above, input.getStackInSlot(0), above);
        }
    }

    @Nullable
    private <T> IMatterPatternModifier.ModifierAction executeProgress(IMatterPatternModifier<T> modifier, ItemStack in, T element) {
        IMatterPatternModifier.ModifierAction returned;
        if (in.getItem() == ReplicationRegistry.MATTER_BLUEPRINT && in.hasTagCompound() && in.getTagCompound().hasKey("Blueprint")) {
            NBTTagCompound bp = in.getTagCompound().getCompoundTag("Blueprint");
            ItemStack item = new ItemStack(bp.getCompoundTag("Item"));
            returned = modifier.addPattern(world, element, item, (float) bp.getDouble("Progress"));
            in.shrink(1);
            input.setStackInSlot(0, in);
        } else {
            ItemStack scanned = new ItemStack(in.getItem(), 1, in.getMetadata());
            returned = modifier.addPattern(world, element, scanned, (float) ReplicationConfig.identificationChamber.IDENTIFICATION_PROGRESS);
        }
        if (returned != null && returned.getPattern() != null && returned.getPattern().getCompletion() >= 1 && !input.getStackInSlot(0).isEmpty()) {
            ItemStack s = input.getStackInSlot(0);
            s.shrink(1);
            input.setStackInSlot(0, s);
        }
        if (returned != null && returned.getPattern() != null) energyStorage.consume(ReplicationConfig.identificationChamber.POWER_USAGE);
        return returned;
    }

    private boolean itemFace(@Nullable EnumFacing facing) {
        if (facing == null) return true;
        Sideness s = Sideness.of(facing, BlockMachine.facing(world, pos));
        return s == Sideness.BOTTOM || s == Sideness.BACK;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return itemFace(facing);
        return super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            if (!itemFace(facing)) return null;
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(new CombinedInvWrapper(
                    (net.minecraftforge.items.IItemHandlerModifiable) wrap(input), wrap(memoryChipInput), wrap(memoryChipOutput)));
        }
        return super.getCapability(capability, facing);
    }

    private static net.minecraftforge.items.IItemHandlerModifiable wrap(MachineInventory inv) {
        net.minecraftforge.items.IItemHandler a = inv.automation();
        return new net.minecraftforge.items.IItemHandlerModifiable() {
            public void setStackInSlot(int slot, ItemStack stack) {
                inv.setStackInSlot(slot, stack);
            }

            public int getSlots() {
                return a.getSlots();
            }

            public ItemStack getStackInSlot(int slot) {
                return a.getStackInSlot(slot);
            }

            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return a.insertItem(slot, stack, simulate);
            }

            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return a.extractItem(slot, amount, simulate);
            }

            public int getSlotLimit(int slot) {
                return a.getSlotLimit(slot);
            }
        };
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        input.deserializeNBT(compound.getCompoundTag("input"));
        memoryChipInput.deserializeNBT(compound.getCompoundTag("memoryChipInput"));
        memoryChipOutput.deserializeNBT(compound.getCompoundTag("memoryChipOutput"));
        progress = compound.getInteger("progress");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setTag("input", input.serializeNBT());
        compound.setTag("memoryChipInput", memoryChipInput.serializeNBT());
        compound.setTag("memoryChipOutput", memoryChipOutput.serializeNBT());
        compound.setInteger("progress", progress);
        return compound;
    }

    @Override
    public java.util.List<MachineInventory> guiInventories() {
        return java.util.Arrays.asList(input, memoryChipInput, memoryChipOutput);
    }
}
