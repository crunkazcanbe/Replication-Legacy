package com.buuz135.replication.calculation;

import com.buuz135.replication.api.MatterType;
import net.minecraft.nbt.NBTTagCompound;

import java.util.LinkedHashMap;

public class MatterCompound {

    private final LinkedHashMap<MatterType, MatterValue> values = new LinkedHashMap<>();
    private double cachedWeight = Integer.MAX_VALUE;

    public MatterCompound add(MatterValue value) {
        values.computeIfAbsent(value.getMatter(), t -> new MatterValue(t, 0)).add(value.getAmount());
        this.cachedWeight = getWeight();
        return this;
    }

    public MatterCompound add(MatterCompound other) {
        if (other != null) for (MatterValue value : other.getValues().values()) this.add(value);
        return this;
    }

    public MatterCompound substract(MatterCompound value) {
        for (MatterType type : value.values.keySet()) {
            MatterValue matter = this.values.get(type);
            if (matter != null) {
                matter.add(-value.getValues().get(type).getAmount());
                if (matter.getAmount() <= 0) this.values.remove(type);
            }
        }
        this.cachedWeight = getWeight();
        return this;
    }

    public MatterCompound duplicate() {
        MatterCompound copy = new MatterCompound();
        for (MatterValue v : values.values()) copy.add(new MatterValue(v.getMatter(), v.getAmount()));
        return copy;
    }

    /** Returns whichever compound weighs less (same rule as upstream). */
    public MatterCompound compare(MatterCompound other) {
        return other == null || getCachedWeight() < other.getCachedWeight() ? this : other;
    }

    public MatterCompound divide(double amount) {
        for (MatterValue value : values.values()) value.setAmount(value.getAmount() / amount);
        this.cachedWeight = getWeight();
        return this;
    }

    public double getWeight() {
        double amount = 0;
        for (MatterValue value : values.values()) amount += value.getAmount();
        return amount;
    }

    public double getCachedWeight() {
        return cachedWeight;
    }

    public LinkedHashMap<MatterType, MatterValue> getValues() {
        return values;
    }

    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        for (MatterValue value : values.values()) tag.setTag(value.getMatter().getName(), value.serializeNBT());
        return tag;
    }

    public void deserializeNBT(NBTTagCompound tag) {
        values.clear();
        for (String key : tag.getKeySet()) {
            MatterValue v = new MatterValue(MatterType.EMPTY, 0);
            v.deserializeNBT(tag.getCompoundTag(key));
            values.put(v.getMatter(), v);
        }
        cachedWeight = getWeight();
    }

    @Override
    public String toString() {
        return "MatterCompound{values=" + values + '}';
    }
}
