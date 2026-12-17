package com.buuz135.replication.network;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;

public class ReplicationTaskManager {

    private LinkedHashMap<String, ReplicationTask> pendingTasks = new LinkedHashMap<>();

    public LinkedHashMap<String, ReplicationTask> getPendingTasks() {
        return pendingTasks;
    }

    @Nullable
    public ReplicationTask findTaskForReplicator(BlockPos pos, MatterNetwork network) {
        int replicatorsAmount = network.getReplicators().size();
        long pendingTasksAmount = pendingTasks.values().stream().filter(t -> t.getMode() == ReplicationTask.Mode.MULTIPLE).count();
        long singleWorkers = pendingTasks.size() - pendingTasksAmount;
        replicatorsAmount -= (int) singleWorkers;
        if (pendingTasksAmount == 0) pendingTasksAmount = 1;
        for (ReplicationTask value : pendingTasks.values()) {
            if (value.canAcceptReplicator(pos, (int) Math.max(1, Math.ceil(replicatorsAmount / (double) pendingTasksAmount)))) return value;
        }
        return null;
    }

    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        pendingTasks.forEach((s, task) -> tag.setTag(s, task.serializeNBT()));
        return tag;
    }

    public void deserializeNBT(NBTTagCompound tag) {
        pendingTasks = new LinkedHashMap<>();
        for (String s : tag.getKeySet()) pendingTasks.put(s, ReplicationTask.fromNBT(tag.getCompoundTag(s)));
    }
}
