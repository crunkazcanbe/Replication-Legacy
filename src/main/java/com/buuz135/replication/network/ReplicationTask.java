package com.buuz135.replication.network;

import com.buuz135.replication.api.IMatterTanksSupplier;
import com.buuz135.replication.api.MatterStack;
import com.buuz135.replication.api.MatterTank;
import com.buuz135.replication.api.MatterType;
import com.buuz135.replication.calculation.MatterCompound;
import com.buuz135.replication.calculation.MatterValue;
import com.buuz135.replication.calculation.ReplicationCalculation;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.*;

/** Port of upstream ReplicationTask (IReplicationTask folded in, it only had this one implementation). */
public class ReplicationTask {

    public enum Mode {SINGLE, MULTIPLE}

    private UUID uuid;
    private ItemStack crafting;
    private int currentAmount;
    private int totalAmount;
    private HashMap<Long, List<MatterStack>> matterStacks;
    private Mode mode;
    private List<Long> replicatorsOnTask;
    private BlockPos source;
    private boolean dirty;
    private boolean isInfinteMode;

    public ReplicationTask(ItemStack crafting, int totalAmount, Mode mode, BlockPos source, boolean isInfinteMode) {
        this.crafting = crafting;
        this.totalAmount = totalAmount;
        this.mode = mode;
        this.uuid = UUID.randomUUID();
        this.currentAmount = 0;
        this.matterStacks = new HashMap<>();
        this.replicatorsOnTask = new ArrayList<>();
        this.source = source;
        this.dirty = false;
        this.isInfinteMode = isInfinteMode;
    }

    public static ReplicationTask fromNBT(NBTTagCompound tag) {
        ReplicationTask task = new ReplicationTask(ItemStack.EMPTY, Integer.MAX_VALUE, Mode.SINGLE, BlockPos.ORIGIN, true);
        task.deserializeNBT(tag);
        return task;
    }

    public ItemStack getReplicatingStack() {
        return crafting;
    }

    public int getCurrentAmount() {
        return currentAmount;
    }

    public int getTotalAmount() {
        return totalAmount;
    }

    public HashMap<Long, List<MatterStack>> getStoredMatterStack() {
        return matterStacks;
    }

    public Mode getMode() {
        return mode;
    }

    public UUID getUuid() {
        return uuid;
    }

    public List<Long> getReplicatorsOnTask() {
        return replicatorsOnTask;
    }

    public BlockPos getSource() {
        return source;
    }

    public boolean isInfinteMode() {
        return isInfinteMode;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public boolean isValid() {
        return ReplicationCalculation.getMatterCompound(crafting) != null;
    }

    public boolean canAcceptReplicator(BlockPos replicator, int maxReplicatorsInMultipleMode) {
        return isValid() && ((mode == Mode.SINGLE && replicatorsOnTask.isEmpty()) ||
                (mode == Mode.MULTIPLE && replicatorsOnTask.size() < maxReplicatorsInMultipleMode && (totalAmount - currentAmount - replicatorsOnTask.size()) > 0));
    }

    public void acceptReplicator(BlockPos replicator) {
        replicatorsOnTask.add(replicator.toLong());
    }

    public void storeMatterStacksFor(World world, BlockPos pos, MatterNetwork network) {
        MatterCompound data = ReplicationCalculation.getMatterCompound(crafting);
        List<MatterStack> list = new ArrayList<>();
        if (data != null && checkHasEnough(data, world, network)) {
            List<IMatterTanksSupplier> holders = new ArrayList<>();
            for (BlockPos p : network.getMatterStacksHolders()) {
                if (world.isBlockLoaded(p) && world.getTileEntity(p) instanceof IMatterTanksSupplier) holders.add((IMatterTanksSupplier) world.getTileEntity(p));
            }
            holders.sort(Comparator.comparingInt(IMatterTanksSupplier::getPriority));
            for (MatterValue value : data.getValues().values()) {
                MatterType type = value.getMatter();
                double amount = MathHelper.ceil(value.getAmount());
                outer:
                for (IMatterTanksSupplier supplier : holders) {
                    for (MatterTank tank : supplier.getTanks()) {
                        if (!tank.getMatter().isEmpty() && tank.getMatter().getMatterType() == type) {
                            amount -= tank.drain(amount, true).getAmount();
                            if (amount <= 0) break outer;
                        }
                    }
                }
                list.add(new MatterStack(type, Math.ceil(value.getAmount())));
            }
            matterStacks.put(pos.toLong(), list);
        }
    }

    public void finalizeReplication(World world, BlockPos pos, MatterNetwork network) {
        ++currentAmount;
        matterStacks.remove(pos.toLong());
        replicatorsOnTask.remove(pos.toLong());
        if (currentAmount >= totalAmount) network.getTaskManager().getPendingTasks().remove(uuid.toString());
    }

    private boolean checkHasEnough(MatterCompound data, World world, MatterNetwork network) {
        for (MatterValue value : data.getValues().values()) {
            MatterType type = value.getMatter();
            double amount = Math.ceil(value.getAmount());
            for (BlockPos p : network.getMatterStacksHolders()) {
                if (!world.isBlockLoaded(p)) continue;
                if (world.getTileEntity(p) instanceof IMatterTanksSupplier) {
                    for (MatterTank tank : ((IMatterTanksSupplier) world.getTileEntity(p)).getTanks()) {
                        if (!tank.getMatter().isEmpty() && tank.getMatter().getMatterType() == type) {
                            amount -= tank.drain(amount, false).getAmount();
                            if (amount <= 0) break;
                        }
                    }
                }
                if (amount <= 0) break;
            }
            if (amount > 0) return false;
        }
        return true;
    }

    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Crafting", crafting.writeToNBT(new NBTTagCompound()));
        tag.setInteger("Current", currentAmount);
        tag.setInteger("Total", totalAmount);
        NBTTagCompound stacks = new NBTTagCompound();
        for (Map.Entry<Long, List<MatterStack>> e : matterStacks.entrySet()) {
            NBTTagCompound list = new NBTTagCompound();
            for (int i = 0; i < e.getValue().size(); i++) list.setTag(i + "", e.getValue().get(i).writeToNBT(new NBTTagCompound()));
            stacks.setTag(e.getKey() + "", list);
        }
        tag.setTag("MatterStacks", stacks);
        tag.setString("Mode", mode.name());
        tag.setUniqueId("UUID", uuid);
        net.minecraft.nbt.NBTTagList onTask = new net.minecraft.nbt.NBTTagList();
        for (Long l : replicatorsOnTask) onTask.appendTag(new net.minecraft.nbt.NBTTagLong(l));
        tag.setTag("OnTask", onTask);
        tag.setLong("Source", source.toLong());
        tag.setBoolean("Infinte", isInfinteMode);
        return tag;
    }

    public void deserializeNBT(NBTTagCompound tag) {
        crafting = new ItemStack(tag.getCompoundTag("Crafting"));
        currentAmount = tag.getInteger("Current");
        totalAmount = tag.getInteger("Total");
        matterStacks = new HashMap<>();
        NBTTagCompound stacks = tag.getCompoundTag("MatterStacks");
        for (String key : stacks.getKeySet()) {
            NBTTagCompound list = stacks.getCompoundTag(key);
            List<MatterStack> l = new ArrayList<>();
            for (String k : list.getKeySet()) l.add(MatterStack.loadMatterStackFromNBT(list.getCompoundTag(k)));
            matterStacks.put(Long.parseLong(key), l);
        }
        mode = Mode.valueOf(tag.getString("Mode"));
        uuid = tag.getUniqueId("UUID");
        replicatorsOnTask = new ArrayList<>();
        net.minecraft.nbt.NBTTagList onTask = tag.getTagList("OnTask", 4);
        for (int i = 0; i < onTask.tagCount(); i++) replicatorsOnTask.add(((net.minecraft.nbt.NBTTagLong) onTask.get(i)).getLong());
        source = BlockPos.fromLong(tag.getLong("Source"));
        isInfinteMode = tag.getBoolean("Infinte");
    }
}
