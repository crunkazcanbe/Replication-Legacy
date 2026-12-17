package com.buuz135.replication.gui;

import com.buuz135.replication.tile.TileNetwork;
import com.buuz135.replication.util.MachineInventory;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/** Titanium BasicAddonContainer: machine slots + player inventory at the Replication background positions (8,102 / 8,160). */
public class ContainerMachine extends Container {

    public final TileNetwork tile;
    private final int machineSlots;

    public ContainerMachine(TileNetwork tile, InventoryPlayer inv) {
        this.tile = tile;
        int count = 0;
        for (MachineInventory handler : tile.guiInventories()) {
            for (int i = 0; i < handler.getSlots(); i++) {
                int[] p = handler.getSlotPos(i);
                addSlotToContainer(new SlotItemHandler(handler, i, p[0], p[1]));
                count++;
            }
        }
        machineSlots = count;
        for (int i = 0; i < 3; i++) for (int j = 0; j < 9; j++) addSlotToContainer(new Slot(inv, j + i * 9 + 9, 8 + j * 18, 102 + i * 18));
        for (int k = 0; k < 9; k++) addSlotToContainer(new Slot(inv, k, 8 + k * 18, 160));
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        return !tile.isInvalid() && playerIn.getDistanceSq(tile.getPos()) <= 64;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = inventorySlots.get(index);
        if (slot != null && slot.getHasStack()) {
            ItemStack stack = slot.getStack();
            result = stack.copy();
            if (index < machineSlots) {
                if (!mergeItemStack(stack, machineSlots, inventorySlots.size(), true)) return ItemStack.EMPTY;
            } else if (!mergeItemStack(stack, 0, machineSlots, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
            else slot.onSlotChanged();
            if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
            slot.onTake(player, stack);
        }
        return result;
    }
}
