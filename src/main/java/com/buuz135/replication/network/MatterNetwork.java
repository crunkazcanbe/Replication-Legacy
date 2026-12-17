package com.buuz135.replication.network;

import com.buuz135.replication.Replication;
import com.buuz135.replication.api.*;
import com.buuz135.replication.packet.PacketMatterSync;
import com.buuz135.replication.packet.PacketPatternSync;
import com.buuz135.replication.packet.PacketTaskCancelResponse;
import com.buuz135.replication.packet.PacketTaskSync;
import com.buuz135.replication.tile.TileMatterPipe;
import com.buuz135.replication.tile.TileReplicator;
import com.buuz135.replication.tile.TileTerminal;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.EnergyStorage;

import java.util.*;

/**
 * Port of upstream MatterNetwork. Upstream builds on Titanium's pipe network graph; here NetworkManager owns the graph
 * and this class keeps the same element lists, shared power buffer, task manager and terminal sync logic.
 */
public class MatterNetwork {

    private final String id;
    private final NetworkEnergy energyStorage;
    private final ReplicationTaskManager taskManager;
    final Set<BlockPos> elements = new HashSet<>();
    private boolean dirtyLists = true;

    private final List<BlockPos> matterStacksConsumers = new ArrayList<>();
    private final List<BlockPos> matterStacksSuppliers = new ArrayList<>();
    private final List<BlockPos> matterStacksHolders = new ArrayList<>();
    private final List<BlockPos> chipSuppliers = new ArrayList<>();
    private final List<BlockPos> terminals = new ArrayList<>();
    private final List<BlockPos> replicators = new ArrayList<>();
    private final List<BlockPos> pipes = new ArrayList<>();

    public MatterNetwork(String id, int power, ReplicationTaskManager taskManager) {
        this.id = id;
        this.energyStorage = new NetworkEnergy(power);
        this.taskManager = taskManager;
    }

    public String getId() {
        return id;
    }

    public void markListsDirty() {
        dirtyLists = true;
    }

    private void rebuildLists(World world) {
        matterStacksConsumers.clear();
        matterStacksSuppliers.clear();
        matterStacksHolders.clear();
        chipSuppliers.clear();
        terminals.clear();
        replicators.clear();
        pipes.clear();
        List<BlockPos> sorted = new ArrayList<>(elements);
        sorted.sort(Comparator.comparingLong(BlockPos::toLong));
        for (BlockPos pos : sorted) {
            if (!world.isBlockLoaded(pos)) continue;
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof IMatterTanksSupplier && tile instanceof IMatterTanksConsumer) matterStacksHolders.add(pos);
            else if (tile instanceof IMatterTanksSupplier) matterStacksSuppliers.add(pos);
            else if (tile instanceof IMatterTanksConsumer) matterStacksConsumers.add(pos);
            else if (tile instanceof IMatterPatternHolder) chipSuppliers.add(pos);
            else if (tile instanceof TileTerminal) terminals.add(pos);
            if (tile instanceof TileReplicator) replicators.add(pos);
            if (tile instanceof TileMatterPipe) pipes.add(pos);
        }
        dirtyLists = false;
    }

    public void update(World world) {
        if (dirtyLists || world.getTotalWorldTime() % 100 == 0) rebuildLists(world);
        if (world.getTotalWorldTime() % 5 == 0) {
            for (BlockPos supplierPos : matterStacksSuppliers) {
                if (!world.isBlockLoaded(supplierPos)) continue;
                TileEntity origin = world.getTileEntity(supplierPos);
                if (!(origin instanceof IMatterTanksSupplier)) continue;
                for (MatterTank inputTank : ((IMatterTanksSupplier) origin).getTanks()) {
                    if (inputTank.getMatter().isEmpty()) continue;
                    List<IMatterTanksConsumer> holders = new ArrayList<>();
                    for (BlockPos p : matterStacksHolders) {
                        if (world.isBlockLoaded(p) && world.getTileEntity(p) instanceof IMatterTanksConsumer) holders.add((IMatterTanksConsumer) world.getTileEntity(p));
                    }
                    holders.sort(Comparator.comparingInt(IMatterTanksConsumer::getPriority).reversed());
                    boolean didWork = false;
                    for (IMatterTanksConsumer destination : holders) {
                        for (MatterTank outputTank : destination.getTanks()) {
                            if (outputTank.getMatter().isMatterEqual(inputTank.getMatter()) || outputTank.getMatter().isEmpty()) {
                                MatterStack stack = inputTank.drain(outputTank.fill(inputTank.drain(outputTank.getCapacity(), false), true), true);
                                if (!stack.isEmpty()) {
                                    didWork = true;
                                    break;
                                }
                            }
                        }
                        if (didWork) break;
                    }
                }
            }
        }
        for (ReplicationTask task : taskManager.getPendingTasks().values()) {
            if (task.isDirty()) {
                for (EntityPlayerMP player : terminalPlayers(world)) sendTaskSyncPacket(player, task);
                task.markDirty(false);
            }
        }
    }

    public List<EntityPlayerMP> terminalPlayers(World world) {
        List<EntityPlayerMP> players = new ArrayList<>();
        for (BlockPos pos : terminals) {
            if (!world.isBlockLoaded(pos)) continue;
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileTerminal) for (EntityPlayerMP p : ((TileTerminal) tile).getTerminalPlayerTracker().getPlayers()) if (!players.contains(p)) players.add(p);
        }
        return players;
    }

    public void onChipValuesChanged(World world, IMatterPatternHolder<?> holder, BlockPos pos) {
        for (EntityPlayerMP player : terminalPlayers(world)) sendPatternSyncPacket(player, holder, pos);
    }

    public void onTankValueChanged(World world, MatterType type) {
        if (type == MatterType.EMPTY) return;
        List<EntityPlayerMP> players = terminalPlayers(world);
        if (players.isEmpty()) return;
        long amount = calculateMatterAmount(world, type);
        for (EntityPlayerMP player : players) sendMatterSyncPacket(player, amount, type);
    }

    public void onTaskValueChanged(ReplicationTask task, World world) {
        task.markDirty(true);
        if (task.getTotalAmount() == task.getCurrentAmount()) {
            for (EntityPlayerMP player : terminalPlayers(world)) sendTaskSyncPacket(player, task);
        }
        NetworkManager.get(world).markDirty();
    }

    public void sendTaskSyncPacket(EntityPlayerMP player, ReplicationTask task) {
        Replication.NETWORK.sendTo(new PacketTaskSync(id, task.getUuid().toString(), task.serializeNBT()), player);
    }

    public long calculateMatterAmount(World world, MatterType type) {
        long amount = 0;
        for (BlockPos pos : matterStacksHolders) {
            if (!world.isBlockLoaded(pos)) continue;
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof IMatterTanksSupplier) {
                for (MatterTank tank : ((IMatterTanksSupplier) tile).getTanks()) {
                    if (tank.getMatter().getMatterType() == type) amount += (long) Math.min(Long.MAX_VALUE / 16, tank.getMatterAmount());
                }
            }
        }
        return amount;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void sendPatternSyncPacket(EntityPlayerMP player, IMatterPatternHolder holder, BlockPos pos) {
        List<MatterPattern> patterns = holder.getPatterns(player.world, holder);
        List<ItemStack> stacks = new ArrayList<>();
        for (MatterPattern pattern : patterns) stacks.add(pattern.getStack());
        Replication.NETWORK.sendTo(new PacketPatternSync(id, pos.toLong(), stacks), player);
    }

    public void sendMatterSyncPacket(EntityPlayerMP player, long amount, MatterType type) {
        Replication.NETWORK.sendTo(new PacketMatterSync(id, amount, type), player);
    }

    /** Everything a terminal needs when a player opens it (same order as upstream onActivated). */
    public void sendFullSync(World world, EntityPlayerMP player) {
        if (dirtyLists) rebuildLists(world);
        for (BlockPos pos : chipSuppliers) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof IMatterPatternHolder) sendPatternSyncPacket(player, (IMatterPatternHolder<?>) tile, pos);
        }
        for (MatterType type : MatterType.values()) sendMatterSyncPacket(player, calculateMatterAmount(world, type), type);
        for (ReplicationTask task : new ArrayList<>(taskManager.getPendingTasks().values())) sendTaskSyncPacket(player, task);
    }

    public void cancelTask(String task, World world) {
        ReplicationTask replicationTask = taskManager.getPendingTasks().remove(task);
        if (replicationTask != null) {
            for (Long l : new ArrayList<>(replicationTask.getReplicatorsOnTask())) {
                BlockPos pos = BlockPos.fromLong(l);
                if (world.isBlockLoaded(pos) && world.getTileEntity(pos) instanceof TileReplicator) ((TileReplicator) world.getTileEntity(pos)).cancelTask();
            }
            // return the matter that was reserved for the task
            for (List<MatterStack> valueList : replicationTask.getStoredMatterStack().values()) {
                for (MatterStack matterStack : valueList) {
                    for (int pass = 0; pass < 2; pass++) {
                        for (BlockPos pos : matterStacksHolders) {
                            if (matterStack.isEmpty()) break;
                            if (!world.isBlockLoaded(pos)) continue;
                            TileEntity destination = world.getTileEntity(pos);
                            if (!(destination instanceof IMatterTanksConsumer)) continue;
                            for (MatterTank tank : ((IMatterTanksConsumer) destination).getTanks()) {
                                if (matterStack.isEmpty()) break;
                                boolean ok = pass == 0 ? tank.getMatter().getMatterType() == matterStack.getMatterType() : tank.getMatter().isEmpty();
                                if (ok) matterStack.setAmount(matterStack.getAmount() - tank.fill(matterStack, true));
                            }
                        }
                    }
                }
            }
        }
        for (EntityPlayerMP player : terminalPlayers(world)) Replication.NETWORK.sendTo(new PacketTaskCancelResponse(task, id), player);
        NetworkManager.get(world).markDirty();
    }

    /** Upstream onMergedWith: the surviving network takes the power and the pending tasks. */
    void absorb(MatterNetwork other) {
        energyStorage.receiveEnergy(other.energyStorage.getEnergyStored(), false);
        taskManager.getPendingTasks().putAll(other.taskManager.getPendingTasks());
        dirtyLists = true;
    }

    public NBTTagCompound writeToNbt() {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setString("id", id);
        nbt.setInteger("Power", energyStorage.getEnergyStored());
        nbt.setTag("TaskManager", taskManager.serializeNBT());
        return nbt;
    }

    public static MatterNetwork readFromNbt(NBTTagCompound tag) {
        ReplicationTaskManager manager = new ReplicationTaskManager();
        manager.deserializeNBT(tag.getCompoundTag("TaskManager"));
        return new MatterNetwork(tag.getString("id"), tag.getInteger("Power"), manager);
    }

    public EnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public ReplicationTaskManager getTaskManager() {
        return taskManager;
    }

    public List<BlockPos> getChipSuppliers() {
        return chipSuppliers;
    }

    public List<BlockPos> getMatterStacksSuppliers() {
        return matterStacksSuppliers;
    }

    public List<BlockPos> getMatterStacksConsumers() {
        return matterStacksConsumers;
    }

    public List<BlockPos> getMatterStacksHolders() {
        return matterStacksHolders;
    }

    public List<BlockPos> getTerminals() {
        return terminals;
    }

    public List<BlockPos> getReplicators() {
        return replicators;
    }

    public Set<BlockPos> getElements() {
        return elements;
    }

    /** The shared 100k FE buffer every pipe exposes (upstream: EnergyStorage(100_000, 100_000, 100_000, power)). */
    public static class NetworkEnergy extends EnergyStorage {
        public NetworkEnergy(int energy) {
            super(100_000, 100_000, 100_000, energy);
        }
    }
}
