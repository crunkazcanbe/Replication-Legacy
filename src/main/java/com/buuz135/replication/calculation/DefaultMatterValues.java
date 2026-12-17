package com.buuz135.replication.calculation;

import com.buuz135.replication.api.MatterType;

import java.util.ArrayList;
import java.util.List;

/**
 * Upstream MatterValueDataProvider translated to 1.12 ids. 1.21 tags became ore dictionary names
 * (c:ingots/osmium -> ingotOsmium) and flattened ids became item@meta. Items that do not exist in
 * 1.12 (copper oxidation, amethyst, sculk, cherry, mud, nether fungi...) are left out.
 */
public final class DefaultMatterValues {

    public static final class Entry {
        public final String item; // "modid:item" or "modid:item@meta"; null when ore is used
        public final String ore;  // ore dictionary name, or "prefix*" for every ore name with that prefix
        public final MatterValue[] values;

        Entry(String item, String ore, MatterValue[] values) {
            this.item = item;
            this.ore = ore;
            this.values = values;
        }
    }

    public static final List<Entry> ENTRIES = new ArrayList<>();

    static {
        item("minecraft:iron_ingot", metallic(9));
        item("minecraft:gold_ingot", metallic(9), precious(9));
        item("minecraft:diamond", precious(9 * 4));
        item("minecraft:dye@4", precious(1), earth(2), organic(2)); // lapis lazuli
        ore("ingotCopper", precious(2), metallic(2));
        item("minecraft:coal@0", earth(2), precious(0.25), organic(0.25));
        item("minecraft:emerald", precious(9 * 4));

        ore("logWood", earth(8), organic(8));
        ore("treeSapling", earth(16), organic(16));
        ore("treeLeaves", organic(4));
        items(new String[]{"minecraft:yellow_flower", "minecraft:red_flower@0", "minecraft:red_flower@1", "minecraft:red_flower@2", "minecraft:red_flower@3",
                "minecraft:red_flower@4", "minecraft:red_flower@5", "minecraft:red_flower@6", "minecraft:red_flower@7", "minecraft:red_flower@8"}, earth(2), organic(2));
        items(new String[]{"minecraft:double_plant@0", "minecraft:double_plant@1", "minecraft:double_plant@4", "minecraft:double_plant@5"}, earth(4), organic(4));
        items(new String[]{"minecraft:brown_mushroom", "minecraft:red_mushroom"}, earth(2), living(2));

        item("minecraft:string", organic(2), living(2));
        item("minecraft:web", organic(18), living(18));
        item("minecraft:grass", organic(4));
        item("minecraft:tallgrass@2", organic(4)); // fern
        item("minecraft:sponge@1", organic(12), living(4), precious(4)); // wet sponge

        item("minecraft:deadbush", earth(1), organic(1));
        item("minecraft:reeds", earth(2), organic(2));
        item("minecraft:prismarine_shard", earth(4), organic(4));
        item("minecraft:prismarine_crystals", earth(4), organic(4));

        ore("stone", earth(2));
        items(new String[]{"minecraft:stone@0", "minecraft:stone@1", "minecraft:stone@3", "minecraft:stone@5"}, earth(2));
        ore("cobblestone", earth(2));
        item("minecraft:mossy_cobblestone", earth(2));
        item("minecraft:obsidian", earth(4), nether(1));
        item("minecraft:dirt@0", earth(1));
        item("minecraft:mycelium", earth(1), organic(4));
        item("minecraft:tallgrass@1", earth(1), organic(1)); // short grass
        item("minecraft:dirt@2", earth(1), organic(1)); // podzol
        item("minecraft:ice", earth(4), organic(4));
        item("minecraft:snowball", earth(1));
        item("minecraft:flint", earth(1));
        item("minecraft:clay_ball", earth(2));
        ore("sand", earth(2));
        ore("gravel", earth(2));
        for (int i = 0; i < 16; i++) item("minecraft:concrete@" + i, earth(1.25), organic(0.25));

        item("minecraft:netherrack", nether(1));
        item("minecraft:soul_sand", nether(2), earth(2));
        item("minecraft:end_stone", ender(1));

        item("minecraft:nether_star", quantum(64), nether(16));

        item("minecraft:redstone", precious(2), earth(2));
        item("minecraft:slime_ball", living(2), earth(2));
        item("minecraft:nether_wart", living(2), nether(2));
        item("minecraft:chorus_fruit", living(2), ender(8));

        item("minecraft:quartz", precious(4), nether(2));
        item("minecraft:glowstone_dust", precious(1), nether(2));

        item("minecraft:feather", living(2), organic(2));
        item("minecraft:leather", living(2), organic(2));
        item("minecraft:wheat", organic(2), earth(2));
        item("minecraft:gunpowder", organic(2), earth(2));
        item("minecraft:ender_pearl", organic(4), quantum(1), ender(2));
        items(new String[]{"minecraft:chorus_plant", "minecraft:chorus_flower"}, organic(1), quantum(1));
        item("minecraft:glowstone", nether(4), precious(4));
        items(new String[]{"minecraft:egg", "minecraft:pumpkin", "minecraft:porkchop", "minecraft:apple", "minecraft:fish@0", "minecraft:fish@1",
                "minecraft:fish@2", "minecraft:fish@3", "minecraft:melon", "minecraft:beef", "minecraft:chicken", "minecraft:potato",
                "minecraft:poisonous_potato", "minecraft:carrot", "minecraft:mutton", "minecraft:rabbit", "minecraft:beetroot", "minecraft:rabbit_foot"}, organic(4), living(4));
        item("minecraft:ghast_tear", living(2), organic(2), nether(2));
        item("minecraft:blaze_rod", living(2), organic(2), nether(2));
        items(new String[]{"minecraft:rotten_flesh", "minecraft:spider_eye", "minecraft:dye@0", "minecraft:rabbit_hide"}, living(2), organic(2));
        item("minecraft:bone", living(3), organic(3));
        item("minecraft:dragon_breath", living(2), organic(2), quantum(2));
        item("minecraft:shulker_shell", living(4), nether(8));
        item("minecraft:totem_of_undying", precious(16), quantum(8));
        item("minecraft:dye@3", organic(1), earth(1)); // cocoa beans
        item("minecraft:golden_apple@1", living(4), precious(9 * 8 * 9)); // enchanted golden apple

        items(new String[]{"minecraft:record_13", "minecraft:record_cat", "minecraft:record_blocks", "minecraft:record_chirp", "minecraft:record_far",
                "minecraft:record_mall", "minecraft:record_mellohi", "minecraft:record_stal", "minecraft:record_strad", "minecraft:record_ward",
                "minecraft:record_11", "minecraft:record_wait"}, precious(3.3), quantum(1));
        for (int i = 0; i <= 5; i++) item("minecraft:skull@" + i, organic(8));
        items(new String[]{"minecraft:cactus", "minecraft:vine", "minecraft:double_plant@2", "minecraft:double_plant@3", "minecraft:waterlily"}, earth(1), organic(1));

        ore("ingotOsmium", metallic(9), precious(9));
        ore("ingotAluminum", metallic(9), precious(9));
        ore("ingotAluminium", metallic(9), precious(9));
        ore("ingotAntimony", metallic(9));
        ore("ingotLead", metallic(9));
        ore("ingotIridium", metallic(9), precious(9), quantum(9));
        ore("ingotNickel", metallic(9));
        ore("ingotPlatinum", metallic(9), precious(18));
        ore("ingotPlutonium", metallic(9), precious(18), quantum(18));
        ore("ingotSilver", metallic(9), precious(9));
        ore("ingotTin", metallic(9));
        ore("ingotTitanium", metallic(9), precious(9));
        ore("ingotTungsten", metallic(18), precious(9));
        ore("ingotUranium", metallic(9), quantum(9));
        ore("ingotMithril", metallic(9), precious(18));
        ore("itemPlastic", organic(9), precious(2));
        ore("sheetPlastic", organic(9), precious(2));

        ore("itemCork", organic(2));
        ore("gemDark", precious(24));
        ore("dustDark", precious(12));
        ore("itemSilicon", earth(2));

        ore("listAllberry", earth(4), organic(4));
        ore("listAllfruit", earth(4), organic(4));
        ore("listAllnut", earth(4), organic(4));
        ore("crop*", earth(2), organic(2));

        item("replication:replicator_motor", metallic(81 * 2), precious(24 * 2), quantum(1), nether(22));
    }

    private DefaultMatterValues() {
    }

    private static void item(String id, MatterValue... values) {
        ENTRIES.add(new Entry(id, null, values));
    }

    private static void items(String[] ids, MatterValue... values) {
        for (String id : ids) item(id, values);
    }

    private static void ore(String ore, MatterValue... values) {
        ENTRIES.add(new Entry(null, ore, values));
    }

    private static MatterValue metallic(double d) {
        return new MatterValue(MatterType.METALLIC, d);
    }

    private static MatterValue earth(double d) {
        return new MatterValue(MatterType.EARTH, d);
    }

    private static MatterValue organic(double d) {
        return new MatterValue(MatterType.ORGANIC, d);
    }

    private static MatterValue quantum(double d) {
        return new MatterValue(MatterType.QUANTUM, d);
    }

    private static MatterValue nether(double d) {
        return new MatterValue(MatterType.NETHER, d);
    }

    private static MatterValue precious(double d) {
        return new MatterValue(MatterType.PRECIOUS, d);
    }

    private static MatterValue ender(double d) {
        return new MatterValue(MatterType.ENDER, d);
    }

    private static MatterValue living(double d) {
        return new MatterValue(MatterType.LIVING, d);
    }
}
