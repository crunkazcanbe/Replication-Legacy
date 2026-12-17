package com.buuz135.replication.tile;

import com.buuz135.replication.api.IMatterPatternHolder;
import com.buuz135.replication.api.IMatterPatternModifier;
import com.buuz135.replication.api.MatterPattern;
import com.buuz135.replication.calculation.ReplicationCalculation;
import com.buuz135.replication.network.MatterNetwork;
import com.buuz135.replication.util.ItemKeys;
import com.buuz135.replication.util.MachineInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class TileChipStorage extends TileNetwork implements IMatterPatternHolder<TileChipStorage>, IMatterPatternModifier<TileChipStorage> {

    public final MachineInventory chips;
    private List<MatterPattern> cachedPatterns = new ArrayList<>();
    private boolean hasInvChanged;
    private boolean loaded;
    private int seenGeneration = -1;

    public TileChipStorage() {
        chips = new MachineInventory("input", 68, 18, 8)
                .setSlotPosition(TileChipStorage::getSlotPos)
                .setSlotLimit(1)
                .setOutputFilter((stack, slot) -> false)
                .setInputFilter((stack, slot) -> stack.getItem() instanceof IMatterPatternHolder)
                .setOnSlotChanged(i -> {
                    markForUpdate();
                    if (loaded) notifyNetworkOfSlotChange();
                });
    }

    public static int[] getSlotPos(int slot) {
        int s = 21;
        switch (slot) {
            case 1:
                return new int[]{s, 0};
            case 2:
                return new int[]{s * 2, s};
            case 3:
                return new int[]{s * 2, s * 2};
            case 4:
                return new int[]{s, s * 3};
            case 5:
                return new int[]{0, s * 3};
            case 6:
                return new int[]{-s, s * 2};
            case 7:
                return new int[]{-s, s};
            default:
                return new int[]{0, 0};
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        loaded = true;
        if (!world.isRemote) cachePatterns();
    }

    @Override
    public void serverTick() {
        if (seenGeneration != ReplicationCalculation.GENERATION && ReplicationCalculation.STATUS == ReplicationCalculation.MatterCalculationStatus.CALCULATED) {
            seenGeneration = ReplicationCalculation.GENERATION;
            hasInvChanged = true;
        }
        if (hasInvChanged) {
            notifyNetworkOfSlotChange();
            hasInvChanged = false;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void notifyNetworkOfSlotChange() {
        if (world == null || world.isRemote) return;
        // a pattern that lives on one chip is removed from the other chips (upstream de-duplication)
        for (int i = 0; i < chips.getSlots(); i++) {
            ItemStack stack = chips.getStackInSlot(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof IMatterPatternHolder)) continue;
            List<MatterPattern> patterns = ((IMatterPatternHolder) stack.getItem()).getPatterns(world, stack);
            for (int j = 0; j < chips.getSlots(); j++) {
                if (i == j) continue;
                ItemStack other = chips.getStackInSlot(j);
                if (other.getItem() instanceof IMatterPatternHolder && other.getItem() instanceof IMatterPatternModifier) {
                    List<MatterPattern> otherPatterns = ((IMatterPatternHolder) other.getItem()).getPatterns(world, other);
                    for (MatterPattern pattern : patterns) {
                        for (MatterPattern otherPattern : otherPatterns) {
                            if (!pattern.getStack().isEmpty() && ItemKeys.sameItemSameTags(pattern.getStack(), otherPattern.getStack())) {
                                ((IMatterPatternModifier) other.getItem()).removePattern(world, other, otherPattern.getStack());
                            }
                        }
                    }
                }
            }
        }
        cachePatterns();
        MatterNetwork network = getNetwork();
        if (network != null) network.onChipValuesChanged(world, this, pos);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void cachePatterns() {
        List<MatterPattern> list = new ArrayList<>();
        for (int i = 0; i < chips.getSlots(); i++) {
            ItemStack slot = chips.getStackInSlot(i);
            if (!slot.isEmpty() && slot.getItem() instanceof IMatterPatternHolder) {
                List<MatterPattern> patterns = ((IMatterPatternHolder) slot.getItem()).getPatterns(world, slot);
                for (MatterPattern pattern : patterns) {
                    if (!pattern.getStack().isEmpty() && pattern.getCompletion() >= 1 && ReplicationCalculation.getMatterCompound(pattern.getStack()) != null) list.add(pattern);
                }
            }
        }
        cachedPatterns = list;
    }

    @Override
    public int getPatternSlots(TileChipStorage element) {
        return element.chips.getSlots();
    }

    @Override
    public List<MatterPattern> getPatterns(World world, TileChipStorage element) {
        return cachedPatterns;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public ModifierAction addPattern(World world, TileChipStorage element, ItemStack stack, float progress) {
        for (int i = 0; i < chips.getSlots(); i++) {
            ItemStack chip = chips.getStackInSlot(i);
            if (!chip.isEmpty() && chip.getItem() instanceof IMatterPatternModifier) {
                ModifierAction returned = ((IMatterPatternModifier<ItemStack>) chip.getItem()).addPattern(world, chip, stack, progress);
                if (returned == null) continue;
                if (returned.getType() == ModifierType.FULL && returned.getPattern() != null) return ModifierAction.isFull(returned.getPattern());
                if (returned.getType() == ModifierType.FULL && returned.getPattern() == null) continue;
                hasInvChanged = true;
                markForUpdate();
                return returned;
            }
        }
        return ModifierAction.isFull(null);
    }

    @Override
    public void removePattern(World world, TileChipStorage element, ItemStack stack) {
    }

    /** Used by the matter blueprint (sneak + right click). */
    public void onChipsEdited() {
        hasInvChanged = true;
        markForUpdate();
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        chips.deserializeNBT(compound.getCompoundTag("chips"));
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setTag("chips", chips.serializeNBT());
        return compound;
    }

    @Override
    public java.util.List<MachineInventory> guiInventories() {
        return java.util.Collections.singletonList(chips);
    }
}
