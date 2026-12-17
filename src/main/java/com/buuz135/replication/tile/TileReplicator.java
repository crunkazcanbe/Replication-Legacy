package com.buuz135.replication.tile;

import com.buuz135.replication.ReplicationConfig;
import com.buuz135.replication.block.BlockMachine;
import com.buuz135.replication.block.BlockReplicator;
import com.buuz135.replication.calculation.MatterLookup;
import com.buuz135.replication.calculation.ReplicationCalculation;
import com.buuz135.replication.network.MatterNetwork;
import com.buuz135.replication.network.ReplicationTask;
import com.buuz135.replication.util.MachineInventory;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;

/** Port of upstream ReplicatorBlockEntity: plate animation, task pickup, infinite mode, enclosure/motor and redstone control. */
public class TileReplicator extends TileMachine {

    public static final float LOWER_PROGRESS = 0.563f;
    public static final int BUTTON_REDSTONE = 2;
    public static final int BUTTON_MOTOR = 124578;
    public static final int BUTTON_FILTER = 3;

    public enum RedstoneAction {
        IGNORE, NO_REDSTONE, WITH_REDSTONE, ONCE;

        boolean canRun(boolean powered) {
            switch (this) {
                case NO_REDSTONE:
                    return !powered;
                case WITH_REDSTONE:
                    return powered;
                default:
                    return true;
            }
        }
    }

    public int progress;
    public int action;
    public int progressBar;
    public int maxProgressBar;
    public final MachineInventory output;
    private String craftingTask;
    public ItemStack craftingStack = ItemStack.EMPTY;
    private ReplicationTask cachedReplicationTask;
    public RedstoneAction redstoneAction = RedstoneAction.IGNORE;
    private boolean lastRedstoneState;
    private boolean pulsePending;
    public ItemStack infiniteCrafting = ItemStack.EMPTY;
    public boolean hasEnclosure;
    public boolean hasMotor;
    public int motorSpeedMultiplier = 100;
    public boolean isCurrentTaskAFailure;

    public TileReplicator() {
        this.progress = ReplicationConfig.replicator.MAX_PROGRESS;
        this.action = 1;
        this.maxProgressBar = ReplicationConfig.replicator.MAX_PROGRESS * 2;
        this.output = new MachineInventory("output", 42, 63, 7)
                .setInputFilter((stack, slot) -> false)
                .setOnSlotChanged(i -> markForUpdate());
    }

    @Override
    protected MachineEnergy createEnergyStorage() {
        return new MachineEnergy(25000, 7, 25);
    }

    public int getMaxProgress() {
        return maxProgressBar / 2;
    }

    @Override
    public void serverTick() {
        IBlockState state = world.getBlockState(pos);
        if (world.getTotalWorldTime() % 20 == 0 && state.getBlock() instanceof BlockReplicator) {
            int maxProgress = ReplicationConfig.replicator.MAX_PROGRESS * 2;
            hasEnclosure = state.getValue(BlockReplicator.HAS_ENCLOSURE);
            hasMotor = state.getValue(BlockReplicator.HAS_MOTOR);
            if (hasEnclosure) maxProgress *= ReplicationConfig.replicator.ENCLOSURE_SPEED_MULTIPLIER;
            if (hasMotor) maxProgress *= (motorSpeedMultiplier / 100D);
            maxProgressBar = maxProgress;
            if (progress > getMaxProgress()) progress = getMaxProgress();
            markForUpdate();
        }
        MatterNetwork network = getNetwork();
        if (network == null) return;
        if (ReplicationCalculation.STATUS != ReplicationCalculation.MatterCalculationStatus.CALCULATED) return;
        boolean powered = world.isBlockPowered(pos);
        if (redstoneAction.canRun(powered) && (redstoneAction != RedstoneAction.ONCE || pulsePending)) {
            tickProgress(network);
            progressBar = action == 1 ? getMaxProgress() - progress : getMaxProgress() + progress;
            markForUpdate();
            long time = world.getTotalWorldTime();
            if (time % 4 == 0 && craftingTask == null && cachedReplicationTask == null && !infiniteCrafting.isEmpty()) {
                ReplicationTask task = new ReplicationTask(infiniteCrafting.copy(), 1, ReplicationTask.Mode.SINGLE, pos, true);
                task.acceptReplicator(pos);
                isCurrentTaskAFailure = world.rand.nextInt(100) < getFailureChance();
                craftingTask = task.getUuid().toString();
                cachedReplicationTask = task;
                craftingStack = task.getReplicatingStack();
                network.getTaskManager().getPendingTasks().put(task.getUuid().toString(), task);
                network.onTaskValueChanged(task, world);
            }
            if (time % 4 == 0 && craftingTask == null) {
                ReplicationTask task = network.getTaskManager().findTaskForReplicator(pos, network);
                if (task != null) {
                    task.acceptReplicator(pos);
                    isCurrentTaskAFailure = world.rand.nextInt(100) < getFailureChance();
                    craftingTask = task.getUuid().toString();
                    cachedReplicationTask = task;
                    craftingStack = task.getReplicatingStack();
                    network.onTaskValueChanged(task, world);
                }
            }
            if (time % 4 == 0 && craftingTask != null && cachedReplicationTask == null) {
                ReplicationTask task = network.getTaskManager().getPendingTasks().get(craftingTask);
                if (task != null) {
                    cachedReplicationTask = task;
                    craftingStack = task.getReplicatingStack();
                } else {
                    cancelTask();
                }
            }
            if (time % 4 == 0 && craftingTask != null && cachedReplicationTask != null && !cachedReplicationTask.getStoredMatterStack().containsKey(pos.toLong())) {
                cachedReplicationTask.storeMatterStacksFor(world, pos, network);
            }
        }
    }

    private void tickProgress(MatterNetwork network) {
        if (craftingTask != null && energyStorage.getEnergyStored() > getPowerConsumption() && cachedReplicationTask != null
                && cachedReplicationTask.getStoredMatterStack().containsKey(pos.toLong())) {
            if (action == 0) {
                if (progress >= getMaxProgress()) {
                    if (!isCurrentTaskAFailure) {
                        if (ItemHandlerHelper.insertItem(output, craftingStack.copy(), true).isEmpty()) {
                            action = 1;
                            replicateItem(network);
                        }
                    } else {
                        isCurrentTaskAFailure = world.rand.nextInt(100) < getFailureChance();
                        action = 1;
                    }
                } else {
                    energyStorage.consume(getPowerConsumption());
                    ++progress;
                }
            } else {
                --progress;
                energyStorage.consume(getPowerConsumption());
                if (progress <= 0) action = 0;
            }
        }
        if (craftingTask == null && progress < getMaxProgress()) {
            action = 1;
            ++progress;
        }
    }

    private void replicateItem(MatterNetwork network) {
        cachedReplicationTask.finalizeReplication(world, pos, network);
        network.onTaskValueChanged(cachedReplicationTask, world);
        ItemStack result = cachedReplicationTask.getReplicatingStack().copy();
        result.setCount(1);
        BlockPos source = cachedReplicationTask.getSource();
        if (!pos.equals(source)) {
            TileEntity tile = world.isBlockLoaded(source) ? world.getTileEntity(source) : null;
            IItemHandler handler = tile != null && tile.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP) ? tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP) : null;
            if (handler != null) {
                ItemStack left = ItemHandlerHelper.insertItem(handler, result, false);
                if (!left.isEmpty()) ItemHandlerHelper.insertItem(output, left, false);
            } else {
                ItemHandlerHelper.insertItem(output, result, false);
            }
        } else {
            ItemHandlerHelper.insertItem(output, result, false);
        }
        cachedReplicationTask = null;
        craftingStack = ItemStack.EMPTY;
        craftingTask = null;
        pulsePending = false;
        markForUpdate();
    }

    public void cancelTask() {
        cachedReplicationTask = null;
        craftingStack = ItemStack.EMPTY;
        craftingTask = null;
        pulsePending = false;
        markForUpdate();
    }

    /** Called from the block when it is broken (upstream setRemoved). */
    public void onBroken() {
        MatterNetwork network = getNetwork();
        if (cachedReplicationTask != null && network != null) {
            cachedReplicationTask.getReplicatorsOnTask().remove(pos.toLong());
            if (cachedReplicationTask.getReplicatorsOnTask().isEmpty()) network.cancelTask(craftingTask, world);
        }
    }

    public void onNeighborChanged() {
        boolean powered = world.isBlockPowered(pos);
        if (powered && !lastRedstoneState) pulsePending = true;
        lastRedstoneState = powered;
    }

    public int getPowerConsumption() {
        int power = ReplicationConfig.replicator.POWER_TICK;
        if (hasEnclosure) power = (int) Math.ceil(power * ReplicationConfig.replicator.ENCLOSURE_POWER_MULTIPLIER);
        return power;
    }

    public int getFailureChance() {
        int value = Math.max(20, Math.min(100, motorSpeedMultiplier));
        return (int) Math.floor((100 - value) * 50 / 80D);
    }

    public boolean isInfinite() {
        return !infiniteCrafting.isEmpty();
    }

    @Override
    public void handleButtonMessage(int id, EntityPlayer player, NBTTagCompound compound) {
        if (id == BUTTON_MOTOR) motorSpeedMultiplier = Math.max(20, Math.min(100, compound.getInteger("Multiplier")));
        if (id == BUTTON_REDSTONE) redstoneAction = RedstoneAction.values()[(redstoneAction.ordinal() + (compound.getBoolean("Back") ? 3 : 1)) % 4];
        if (id == BUTTON_FILTER) {
            ItemStack stack = new ItemStack(compound.getCompoundTag("Stack"));
            if (stack.isEmpty()) infiniteCrafting = ItemStack.EMPTY;
            else if (MatterLookup.get(world, stack) != null) infiniteCrafting = new ItemStack(stack.getItem(), 1, stack.getMetadata());
        }
        markForUpdate();
    }

    private boolean itemFace(@Nullable EnumFacing facing) {
        return true;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return itemFace(facing);
        return super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(output.automation());
        return super.getCapability(capability, facing);
    }

    public EnumFacing getFacing() {
        return BlockMachine.facing(world, pos);
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        progress = compound.getInteger("progress");
        action = compound.getInteger("action");
        progressBar = compound.getInteger("progressBar");
        maxProgressBar = compound.hasKey("maxProgressBar") ? compound.getInteger("maxProgressBar") : ReplicationConfig.replicator.MAX_PROGRESS * 2;
        output.deserializeNBT(compound.getCompoundTag("output"));
        craftingTask = compound.hasKey("craftingTask") ? compound.getString("craftingTask") : null;
        craftingStack = new ItemStack(compound.getCompoundTag("craftingStack"));
        redstoneAction = RedstoneAction.values()[Math.max(0, Math.min(3, compound.getInteger("redstoneAction")))];
        infiniteCrafting = new ItemStack(compound.getCompoundTag("infiniteCrafting"));
        motorSpeedMultiplier = compound.hasKey("motorSpeedMultiplier") ? compound.getInteger("motorSpeedMultiplier") : 100;
        isCurrentTaskAFailure = compound.getBoolean("isCurrentTaskAFailure");
        hasEnclosure = compound.getBoolean("hasEnclosure");
        hasMotor = compound.getBoolean("hasMotor");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("progress", progress);
        compound.setInteger("action", action);
        compound.setInteger("progressBar", progressBar);
        compound.setInteger("maxProgressBar", maxProgressBar);
        compound.setTag("output", output.serializeNBT());
        if (craftingTask != null) compound.setString("craftingTask", craftingTask);
        compound.setTag("craftingStack", craftingStack.writeToNBT(new NBTTagCompound()));
        compound.setInteger("redstoneAction", redstoneAction.ordinal());
        compound.setTag("infiniteCrafting", infiniteCrafting.writeToNBT(new NBTTagCompound()));
        compound.setInteger("motorSpeedMultiplier", motorSpeedMultiplier);
        compound.setBoolean("isCurrentTaskAFailure", isCurrentTaskAFailure);
        compound.setBoolean("hasEnclosure", hasEnclosure);
        compound.setBoolean("hasMotor", hasMotor);
        return compound;
    }

    @Override
    public java.util.List<MachineInventory> guiInventories() {
        return java.util.Collections.singletonList(output);
    }
}
