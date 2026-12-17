package com.buuz135.replication.util;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import java.util.function.BiPredicate;
import java.util.function.IntConsumer;

/**
 * Titanium SidedInventoryComponent stand-in: named handler with an input filter, an output filter, a slot limit,
 * gui slot positions and a change listener. {@link #automation()} is what pipes/hoppers see.
 */
public class MachineInventory extends ItemStackHandler {

    public interface SlotPos {
        int[] apply(int slot);
    }

    private final String name;
    private final int posX;
    private final int posY;
    private BiPredicate<ItemStack, Integer> inputFilter = (s, i) -> true;
    private BiPredicate<ItemStack, Integer> outputFilter = (s, i) -> true;
    private int slotLimit = 64;
    private SlotPos slotPos;
    private IntConsumer onChange = i -> {};

    public MachineInventory(String name, int posX, int posY, int size) {
        super(size);
        this.name = name;
        this.posX = posX;
        this.posY = posY;
        this.slotPos = i -> new int[]{i * 18, 0};
    }

    public MachineInventory setInputFilter(BiPredicate<ItemStack, Integer> f) {
        inputFilter = f;
        return this;
    }

    public MachineInventory setOutputFilter(BiPredicate<ItemStack, Integer> f) {
        outputFilter = f;
        return this;
    }

    public MachineInventory setSlotLimit(int limit) {
        slotLimit = limit;
        return this;
    }

    public MachineInventory setSlotPosition(SlotPos pos) {
        slotPos = pos;
        return this;
    }

    public MachineInventory setOnSlotChanged(IntConsumer c) {
        onChange = c;
        return this;
    }

    public String getName() {
        return name;
    }

    public int getXPos() {
        return posX;
    }

    public int getYPos() {
        return posY;
    }

    public int[] getSlotPos(int slot) {
        int[] p = slotPos.apply(slot);
        return new int[]{posX + p[0], posY + p[1]};
    }

    @Override
    public int getSlotLimit(int slot) {
        return slotLimit;
    }

    @Override
    public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
        return inputFilter.test(stack, slot);
    }

    public boolean canExtract(int slot) {
        return outputFilter.test(getStackInSlot(slot), slot);
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChange.accept(slot);
    }

    /** Insert/extract with the filters applied, for capabilities. */
    public IItemHandler automation() {
        MachineInventory self = this;
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return self.getSlots();
            }

            @Nonnull
            @Override
            public ItemStack getStackInSlot(int slot) {
                return self.getStackInSlot(slot);
            }

            @Nonnull
            @Override
            public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
                if (!self.isItemValid(slot, stack)) return stack;
                return self.insertItem(slot, stack, simulate);
            }

            @Nonnull
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (!self.canExtract(slot)) return ItemStack.EMPTY;
                return self.extractItem(slot, amount, simulate);
            }

            @Override
            public int getSlotLimit(int slot) {
                return self.getSlotLimit(slot);
            }
        };
    }
}
