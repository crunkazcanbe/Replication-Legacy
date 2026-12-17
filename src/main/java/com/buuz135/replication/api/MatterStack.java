package com.buuz135.replication.api;

import net.minecraft.nbt.NBTTagCompound;

public class MatterStack {

    public static final MatterStack EMPTY = new MatterStack(MatterType.EMPTY, 0);

    private final MatterType matter;
    private double amount;
    private boolean isEmpty;

    public MatterStack(MatterType matter, double amount) {
        this.matter = matter == null ? MatterType.EMPTY : matter;
        this.amount = amount;
        updateEmpty();
    }

    public MatterStack(MatterStack other, double amount) {
        this(other.getMatterType(), amount);
    }

    public static MatterStack loadMatterStackFromNBT(NBTTagCompound nbt) {
        if (nbt == null || !nbt.hasKey("MatterName", 8)) return EMPTY;
        MatterType type = MatterType.byName(nbt.getString("MatterName"));
        if (type == MatterType.EMPTY) return EMPTY;
        return new MatterStack(type, nbt.getDouble("Amount"));
    }

    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        nbt.setString("MatterName", matter.getId());
        nbt.setDouble("Amount", amount);
        return nbt;
    }

    public MatterType getMatterType() {
        return matter;
    }

    public boolean isEmpty() {
        return isEmpty;
    }

    protected void updateEmpty() {
        isEmpty = matter == MatterType.EMPTY || amount <= 0;
    }

    public double getAmount() {
        return isEmpty ? 0 : amount;
    }

    public void setAmount(double amount) {
        if (matter == MatterType.EMPTY) throw new IllegalStateException("Can't modify the empty stack.");
        this.amount = amount;
        updateEmpty();
    }

    public void grow(double amount) {
        setAmount(this.amount + amount);
    }

    public void shrink(double amount) {
        setAmount(this.amount - amount);
    }

    public String getTranslationKey() {
        return matter.getTranslationKey();
    }

    public MatterStack copy() {
        return new MatterStack(matter, amount);
    }

    public boolean isMatterEqual(MatterStack other) {
        return other != null && matter == other.matter;
    }

    @Override
    public int hashCode() {
        return matter.hashCode();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MatterStack && isMatterEqual((MatterStack) o);
    }
}
