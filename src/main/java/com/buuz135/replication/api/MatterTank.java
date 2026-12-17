package com.buuz135.replication.api;

import net.minecraft.nbt.NBTTagCompound;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Port of upstream MatterTank (+ the Titanium MatterTankComponent bits: name, gui position, drain/fill action, content listener).
 */
public class MatterTank {

    public enum Action {FILL, DRAIN, BOTH}

    private final String name;
    private final int posX;
    private final int posY;
    protected Predicate<MatterStack> validator = s -> true;
    protected MatterStack matterStack = MatterStack.EMPTY;
    protected int capacity;
    protected BooleanSupplier voidExcess = () -> false;
    protected BooleanSupplier creative = () -> false;
    private Action action = Action.BOTH;
    private Runnable onContentChange = () -> {};

    public MatterTank(String name, int capacity, int posX, int posY) {
        this.name = name;
        this.capacity = capacity;
        this.posX = posX;
        this.posY = posY;
    }

    public MatterTank setVoidExcess(BooleanSupplier voidExcess) {
        this.voidExcess = voidExcess;
        return this;
    }

    public MatterTank setCreative(BooleanSupplier creative) {
        this.creative = creative;
        return this;
    }

    public MatterTank setTankAction(Action action) {
        this.action = action;
        return this;
    }

    public MatterTank setOnContentChange(Runnable r) {
        this.onContentChange = r;
        return this;
    }

    public Runnable getOnContentChange() {
        return onContentChange;
    }

    public Predicate<MatterStack> getInsertPredicate() {
        return validator;
    }

    public MatterTank setInputFilter(Predicate<MatterStack> validator) {
        if (validator != null) this.validator = validator;
        return this;
    }

    public String getName() {
        return name;
    }

    public int getPosX() {
        return posX;
    }

    public int getPosY() {
        return posY;
    }

    public Action getAction() {
        return action;
    }

    public boolean isMatterValid(MatterStack stack) {
        return validator.test(stack);
    }

    public double getCapacity() {
        return capacity;
    }

    public MatterStack getMatter() {
        return matterStack;
    }

    public double getMatterAmount() {
        if (creative.getAsBoolean()) return Double.MAX_VALUE;
        return matterStack.getAmount();
    }

    public boolean isEmpty() {
        return matterStack.isEmpty();
    }

    public double getSpace() {
        return Math.max(0, capacity - matterStack.getAmount());
    }

    public void setMatter(MatterStack stack) {
        this.matterStack = stack;
    }

    /** Network fill: honours the tank action (a DRAIN-only tank can't be filled from outside). */
    public double fill(MatterStack resource, boolean execute) {
        if (action == Action.DRAIN) return 0;
        return fillForced(resource, execute);
    }

    public double fillForced(MatterStack resource, boolean execute) {
        if (resource.isEmpty() || !isMatterValid(resource)) return 0;
        if (!execute) {
            if (matterStack.isEmpty()) return Math.min(capacity, resource.getAmount());
            if (!matterStack.isMatterEqual(resource)) return 0;
            if (voidExcess.getAsBoolean()) return resource.getAmount();
            return Math.min(capacity - matterStack.getAmount(), resource.getAmount());
        }
        if (matterStack.isEmpty()) {
            matterStack = new MatterStack(resource, Math.min(capacity, resource.getAmount()));
            onContentsChanged();
            return voidExcess.getAsBoolean() ? resource.getAmount() : matterStack.getAmount();
        }
        if (!matterStack.isMatterEqual(resource)) return 0;
        double filled = capacity - matterStack.getAmount();
        if (resource.getAmount() < filled) {
            matterStack.grow(resource.getAmount());
            filled = resource.getAmount();
        } else {
            matterStack.setAmount(capacity);
        }
        if (voidExcess.getAsBoolean()) filled = resource.getAmount();
        if (filled > 0) onContentsChanged();
        return filled;
    }

    public MatterStack drain(double maxDrain, boolean execute) {
        if (creative.getAsBoolean() && !matterStack.isEmpty()) {
            return new MatterStack(matterStack, maxDrain);
        }
        double drained = Math.min(maxDrain, matterStack.getAmount());
        if (matterStack.isEmpty()) return MatterStack.EMPTY;
        MatterStack stack = new MatterStack(matterStack, drained);
        if (execute && drained > 0) {
            matterStack.shrink(drained);
            if (matterStack.isEmpty()) matterStack = MatterStack.EMPTY;
            onContentsChanged();
        }
        return stack;
    }

    protected void onContentsChanged() {
        onContentChange.run();
    }

    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        return matterStack.writeToNBT(nbt);
    }

    public MatterTank readFromNBT(NBTTagCompound nbt) {
        setMatter(MatterStack.loadMatterStackFromNBT(nbt));
        return this;
    }
}
