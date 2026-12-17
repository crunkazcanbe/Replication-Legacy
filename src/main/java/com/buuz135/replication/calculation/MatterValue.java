package com.buuz135.replication.calculation;

import com.buuz135.replication.api.MatterType;
import net.minecraft.nbt.NBTTagCompound;

public class MatterValue {
    private MatterType matter;
    private double amount;

    public MatterValue(MatterType matter, double amount) {
        this.matter = matter;
        this.amount = amount;
    }

    public MatterValue add(double amount) {
        this.amount += amount;
        return this;
    }

    public MatterType getMatter() {
        return matter;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setDouble("amount", amount);
        tag.setString("matter", matter.getId());
        return tag;
    }

    public void deserializeNBT(NBTTagCompound tag) {
        this.amount = tag.getDouble("amount");
        this.matter = MatterType.byName(tag.getString("matter"));
    }

    @Override
    public String toString() {
        return "MatterValue{matter=" + matter + ", amount=" + amount + '}';
    }
}
