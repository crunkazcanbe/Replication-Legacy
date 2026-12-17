package com.buuz135.replication.network;

import com.buuz135.replication.block.INetworkDirectionalConnection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Per-dimension matter network graph (the job Titanium's NetworkManager does upstream).
 * Two adjacent elements connect when both sides allow the face (pipes allow every face, machines only some).
 * Merging keeps the biggest network's id and moves power + tasks over; splitting keeps the id for the biggest part.
 */
public class NetworkManager extends WorldSavedData {

    public static final String NAME = "replication_networks";

    private final Map<BlockPos, String> elementNetwork = new HashMap<>();
    private final Map<String, MatterNetwork> networks = new LinkedHashMap<>();
    private World world;

    public NetworkManager() {
        super(NAME);
    }

    public NetworkManager(String name) {
        super(name);
    }

    public static NetworkManager get(World world) {
        NetworkManager manager = (NetworkManager) world.getPerWorldStorage().getOrLoadData(NetworkManager.class, NAME);
        if (manager == null) {
            manager = new NetworkManager();
            world.getPerWorldStorage().setData(NAME, manager);
        }
        manager.world = world;
        return manager;
    }

    public Collection<MatterNetwork> getNetworks() {
        return networks.values();
    }

    @Nullable
    public MatterNetwork getNetwork(String id) {
        return networks.get(id);
    }

    @Nullable
    public MatterNetwork getNetworkAt(BlockPos pos) {
        String id = elementNetwork.get(pos);
        return id == null ? null : networks.get(id);
    }

    public boolean hasElement(BlockPos pos) {
        return elementNetwork.containsKey(pos);
    }

    private static String randomId(Random random) {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 8; i++) b.append(chars.charAt(random.nextInt(chars.length())));
        return b.toString();
    }

    private MatterNetwork createNetwork() {
        String id;
        do {
            id = randomId(world.rand);
        } while (networks.containsKey(id));
        MatterNetwork network = new MatterNetwork(id, 0, new ReplicationTaskManager());
        networks.put(id, network);
        return network;
    }

    private boolean connects(BlockPos a, EnumFacing dir) {
        BlockPos b = a.offset(dir);
        if (!elementNetwork.containsKey(b)) return false;
        if (!world.isBlockLoaded(a) || !world.isBlockLoaded(b)) return true; // keep links across unloaded chunks
        IBlockState sa = world.getBlockState(a);
        IBlockState sb = world.getBlockState(b);
        if (!(sa.getBlock() instanceof INetworkDirectionalConnection) || !(sb.getBlock() instanceof INetworkDirectionalConnection)) return false;
        return ((INetworkDirectionalConnection) sa.getBlock()).canConnect(world, a, sa, dir)
                && ((INetworkDirectionalConnection) sb.getBlock()).canConnect(world, b, sb, dir.getOpposite());
    }

    public void addElement(BlockPos pos) {
        pos = pos.toImmutable();
        if (elementNetwork.containsKey(pos)) return;
        elementNetwork.put(pos, "");
        Set<MatterNetwork> touching = new LinkedHashSet<>();
        for (EnumFacing dir : EnumFacing.VALUES) {
            if (connects(pos, dir)) {
                MatterNetwork n = getNetworkAt(pos.offset(dir));
                if (n != null) touching.add(n);
            }
        }
        MatterNetwork target;
        if (touching.isEmpty()) {
            target = createNetwork();
        } else {
            target = touching.stream().max(Comparator.comparingInt(n -> n.elements.size())).get();
            for (MatterNetwork other : touching) {
                if (other == target) continue;
                target.absorb(other);
                for (BlockPos p : other.elements) {
                    elementNetwork.put(p, target.getId());
                    target.elements.add(p);
                }
                networks.remove(other.getId());
            }
        }
        target.elements.add(pos);
        elementNetwork.put(pos, target.getId());
        target.markListsDirty();
        markDirty();
    }

    public void removeElement(BlockPos pos) {
        String id = elementNetwork.remove(pos);
        if (id == null) return;
        MatterNetwork network = networks.get(id);
        if (network != null) {
            network.elements.remove(pos);
            rescan(network);
        }
        markDirty();
    }

    /** Re-checks a network's graph (block rotated or removed) and splits it if it fell apart. */
    public void rescanAt(BlockPos pos) {
        MatterNetwork network = getNetworkAt(pos);
        if (network == null) return;
        rescan(network);
        // a rotated machine may now touch another network: re-add to merge
        Set<String> touching = new HashSet<>();
        for (EnumFacing dir : EnumFacing.VALUES) {
            if (connects(pos, dir)) {
                String other = elementNetwork.get(pos.offset(dir));
                if (other != null && !other.equals(elementNetwork.get(pos))) touching.add(other);
            }
        }
        if (!touching.isEmpty()) {
            elementNetwork.remove(pos);
            MatterNetwork own = networks.get(network.getId());
            if (own != null) {
                own.elements.remove(pos);
                if (own.elements.isEmpty()) networks.remove(own.getId());
            }
            addElement(pos);
        }
    }

    private void rescan(MatterNetwork network) {
        if (network.elements.isEmpty()) {
            networks.remove(network.getId());
            return;
        }
        List<Set<BlockPos>> components = new ArrayList<>();
        Set<BlockPos> remaining = new HashSet<>(network.elements);
        while (!remaining.isEmpty()) {
            BlockPos start = remaining.iterator().next();
            Set<BlockPos> component = new HashSet<>();
            Deque<BlockPos> queue = new ArrayDeque<>();
            queue.add(start);
            remaining.remove(start);
            while (!queue.isEmpty()) {
                BlockPos p = queue.poll();
                component.add(p);
                for (EnumFacing dir : EnumFacing.VALUES) {
                    BlockPos o = p.offset(dir);
                    if (remaining.contains(o) && connects(p, dir)) {
                        remaining.remove(o);
                        queue.add(o);
                    }
                }
            }
            components.add(component);
        }
        if (components.size() == 1) {
            network.markListsDirty();
            return;
        }
        components.sort(Comparator.comparingInt(Set<BlockPos>::size).reversed());
        network.elements.clear();
        network.elements.addAll(components.get(0));
        network.markListsDirty();
        for (int i = 1; i < components.size(); i++) {
            MatterNetwork split = createNetwork();
            for (BlockPos p : components.get(i)) {
                split.elements.add(p);
                elementNetwork.put(p, split.getId());
            }
            split.markListsDirty();
        }
    }

    public void tick() {
        for (MatterNetwork network : new ArrayList<>(networks.values())) network.update(world);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        networks.clear();
        elementNetwork.clear();
        NBTTagList list = nbt.getTagList("Networks", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            MatterNetwork network = MatterNetwork.readFromNbt(list.getCompoundTagAt(i));
            networks.put(network.getId(), network);
        }
        NBTTagList elements = nbt.getTagList("Elements", 10);
        for (int i = 0; i < elements.tagCount(); i++) {
            NBTTagCompound e = elements.getCompoundTagAt(i);
            BlockPos pos = BlockPos.fromLong(e.getLong("pos"));
            MatterNetwork network = networks.get(e.getString("network"));
            if (network == null) continue;
            elementNetwork.put(pos, network.getId());
            network.elements.add(pos);
        }
        networks.values().removeIf(n -> n.elements.isEmpty());
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagList list = new NBTTagList();
        for (MatterNetwork network : networks.values()) list.appendTag(network.writeToNbt());
        compound.setTag("Networks", list);
        NBTTagList elements = new NBTTagList();
        for (Map.Entry<BlockPos, String> e : elementNetwork.entrySet()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setLong("pos", e.getKey().toLong());
            tag.setString("network", e.getValue());
            elements.appendTag(tag);
        }
        compound.setTag("Elements", elements);
        return compound;
    }

    @Override
    public boolean isDirty() {
        return true; // power + tasks change constantly; saving a few KB per autosave is cheaper than tracking it
    }
}
