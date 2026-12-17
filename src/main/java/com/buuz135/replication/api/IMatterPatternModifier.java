package com.buuz135.replication.api;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public interface IMatterPatternModifier<T> {

    /** @return null if it can't add more items to it */
    @Nullable
    ModifierAction addPattern(World world, T element, ItemStack stack, float progress);

    void removePattern(World world, T element, ItemStack stack);

    enum ModifierType {FULL, CAN_KEEP_ADDING}

    class ModifierAction {
        private final MatterPattern pattern;
        private final ModifierType type;

        public ModifierAction(@Nullable MatterPattern pattern, ModifierType type) {
            this.pattern = pattern;
            this.type = type;
        }

        public static ModifierAction isFull(MatterPattern pattern) {
            return new ModifierAction(pattern, ModifierType.FULL);
        }

        public static ModifierAction canKeepAdding(MatterPattern pattern) {
            return new ModifierAction(pattern, ModifierType.CAN_KEEP_ADDING);
        }

        @Nullable
        public MatterPattern getPattern() {
            return pattern;
        }

        public ModifierType getType() {
            return type;
        }
    }
}
