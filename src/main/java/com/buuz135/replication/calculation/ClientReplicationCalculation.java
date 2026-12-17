package com.buuz135.replication.calculation;

import com.buuz135.replication.util.ItemKeys;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

/** Client copy of the calculated values (filled by PacketCalculationSync). */
public class ClientReplicationCalculation {

    public static Map<String, MatterCompound> DEFAULT_MATTER_COMPOUND = new LinkedHashMap<>();

    @Nullable
    public static MatterCompound getMatterCompound(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return DEFAULT_MATTER_COMPOUND.get(ItemKeys.key(stack));
    }

    public static void acceptData(NBTTagCompound tag) {
        Map<String, MatterCompound> map = new LinkedHashMap<>();
        for (String key : tag.getKeySet()) {
            MatterCompound compound = new MatterCompound();
            compound.deserializeNBT(tag.getCompoundTag(key));
            map.put(key, compound);
        }
        DEFAULT_MATTER_COMPOUND = map;
    }
}
