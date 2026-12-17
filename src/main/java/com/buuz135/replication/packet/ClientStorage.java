package com.buuz135.replication.packet;

import com.buuz135.replication.api.MatterType;
import com.buuz135.replication.network.ReplicationTask;
import net.minecraft.item.ItemStack;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

/** Client-side copies of the terminal data (upstream keeps these as statics on the sync packets). */
public class ClientStorage {
    public static final HashMap<String, HashMap<Long, List<ItemStack>>> CLIENT_PATTERN_STORAGE = new HashMap<>();
    public static final HashMap<String, HashMap<MatterType, Long>> CLIENT_MATTER_STORAGE = new HashMap<>();
    public static final HashMap<String, LinkedHashMap<String, ReplicationTask>> CLIENT_TASK_STORAGE = new HashMap<>();
}
