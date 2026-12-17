package com.buuz135.replication.api;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.relauncher.Side;

import java.util.function.Supplier;

/**
 * The matter types of Replication (same names, colours and max values as upstream).
 * Upstream keeps them in a custom registry so KubeJS can add more; 1.12 has no KubeJS, so an enum is enough.
 */
public enum MatterType {

    EMPTY("empty", new float[]{1f, 1f, 1f, 1f}, 1),
    EARTH("earth", new float[]{95 / 256f, 209 / 256f, 77 / 256f, 1f}, 16),
    NETHER("nether", new float[]{173 / 256f, 3 / 256f, 32 / 256f, 1f}, 32),
    ORGANIC("organic", new float[]{209 / 256f, 152 / 256f, 77 / 256f, 1f}, 16),
    ENDER("ender", new float[]{0, 130 / 256f, 87 / 256f, 1f}, 32),
    METALLIC("metallic", new float[]{0.75f, 0.75f, 0.75f, 1f}, 128),
    PRECIOUS("precious", new float[]{237 / 256f, 222 / 256f, 121 / 256f, 1f}, 128),
    LIVING("living", new float[]{181 / 256f, 69 / 256f, 177 / 256f, 1f}, 32),
    QUANTUM("quantum", MatterType::quantumColor, 64);

    public static final MatterType[] REAL = {EARTH, NETHER, ORGANIC, ENDER, METALLIC, PRECIOUS, LIVING, QUANTUM};

    private final String name;
    private final Supplier<float[]> color;
    private final int max;

    MatterType(String name, float[] color, int max) {
        this(name, () -> color, max);
    }

    MatterType(String name, Supplier<float[]> color, int max) {
        this.name = name;
        this.color = color;
        this.max = max;
    }

    private static float[] quantumColor() {
        if (FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT) return ClientColor.quantum();
        return new float[]{181 / 256f, 132 / 256f, 227 / 256f, 1f};
    }

    public String getName() {
        return name;
    }

    /** Registry style id, e.g. replication:earth (same strings as the upstream matter registry). */
    public String getId() {
        return "replication:" + name;
    }

    public Supplier<float[]> getColor() {
        return color;
    }

    public int getColorRGB() {
        float[] c = color.get();
        return ((int) (c[0] * 255) << 16) | ((int) (c[1] * 255) << 8) | (int) (c[2] * 255);
    }

    public int getMax() {
        return max;
    }

    public String getTranslationKey() {
        return "replication.matter_type." + name;
    }

    public static MatterType byName(String s) {
        if (s == null) return EMPTY;
        if (s.contains(":")) s = s.substring(s.indexOf(':') + 1);
        for (MatterType value : values()) if (value.name.equals(s)) return value;
        return EMPTY;
    }

    /** Client-only flicker of the quantum colour, kept in its own class so servers never load Minecraft. */
    public static class ClientColor {
        static float[] quantum() {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.world != null) {
                float alpha = mc.world.rand.nextDouble() < 0.95 ? (float) (Math.sin((mc.world.getTotalWorldTime() % 300) / 30f) + 1.25) * 0.5f : 1f;
                return new float[]{181 / 256f, 132 / 256f, 227 / 256f, MathHelper.clamp(alpha, 0, 1)};
            }
            return new float[]{181 / 256f, 132 / 256f, 227 / 256f, 1f};
        }
    }
}
