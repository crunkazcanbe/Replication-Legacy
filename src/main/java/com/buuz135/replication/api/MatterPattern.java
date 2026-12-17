package com.buuz135.replication.api;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public class MatterPattern {
    private ItemStack stack;
    private float completion;

    public MatterPattern() {
        this(ItemStack.EMPTY, 0);
    }

    public MatterPattern(ItemStack stack, float completion) {
        this.stack = stack;
        this.completion = completion;
    }

    public ItemStack getStack() {
        return stack;
    }

    public void setStack(ItemStack stack) {
        this.stack = stack;
    }

    public float getCompletion() {
        return completion;
    }

    public void setCompletion(float completion) {
        this.completion = completion;
    }

    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Stack", stack.writeToNBT(new NBTTagCompound()));
        tag.setFloat("Completion", completion);
        return tag;
    }

    public void deserializeNBT(NBTTagCompound nbt) {
        this.stack = new ItemStack(nbt.getCompoundTag("Stack"));
        this.completion = nbt.getFloat("Completion");
    }
}
