package com.buuz135.replication.gui;

import com.buuz135.replication.tile.TileTerminal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

public class ContainerTerminal extends Container {

    public enum SlotVisualType {NONE, INVENTORY_ONLY, ALL}

    public final TileTerminal tile;
    private final InventoryPlayer inventory;
    private final String network;
    public SlotVisualType visualType = SlotVisualType.ALL;

    public ContainerTerminal(TileTerminal tile, InventoryPlayer inventory, String network) {
        this.tile = tile;
        this.inventory = inventory;
        this.network = network;
        if (inventory.player instanceof EntityPlayerMP) tile.getTerminalPlayerTracker().addPlayer((EntityPlayerMP) inventory.player);
        for (int i = 0; i < tile.output.getSlots(); i++) {
            int[] p = tile.output.getSlotPos(i);
            addSlotToContainer(new OutputSlot(tile.output, i, p[0], p[1]));
        }
        for (int i = 0; i < 3; i++) for (int j = 0; j < 9; j++) addSlotToContainer(new PlayerSlot(inventory, j + i * 9 + 9, 9 + j * 18 + 2, 174 + i * 18 - 3));
        for (int k = 0; k < 9; k++) addSlotToContainer(new PlayerSlot(inventory, k, 9 + k * 18 + 2, 232 - 3));
    }

    public String getNetwork() {
        return network;
    }

    public BlockPos getPosition() {
        return tile.getPos();
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        return !tile.isInvalid() && playerIn.getDistanceSq(tile.getPos()) <= 64;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (player instanceof EntityPlayerMP) tile.getTerminalPlayerTracker().removePlayer((EntityPlayerMP) player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = inventorySlots.get(index);
        if (slot != null && slot.getHasStack()) {
            ItemStack stack = slot.getStack();
            itemstack = stack.copy();
            int containerSlots = inventorySlots.size() - 9 * 4;
            if (index < containerSlots) {
                if (!mergeItemStack(stack, containerSlots, inventorySlots.size(), true)) return ItemStack.EMPTY;
            } else if (!mergeItemStack(stack, 0, containerSlots, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
            else slot.onSlotChanged();
        }
        return itemstack;
    }

    private class OutputSlot extends SlotItemHandler {
        OutputSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @SideOnly(Side.CLIENT)
        @Override
        public boolean isEnabled() {
            return visualType == SlotVisualType.ALL;
        }
    }

    private class PlayerSlot extends Slot {
        PlayerSlot(IInventory inv, int index, int x, int y) {
            super(inv, index, x, y);
        }

        @SideOnly(Side.CLIENT)
        @Override
        public boolean isEnabled() {
            return visualType == SlotVisualType.ALL || visualType == SlotVisualType.INVENTORY_ONLY;
        }
    }
}
