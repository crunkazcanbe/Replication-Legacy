package com.buuz135.replication;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Same options and defaults as upstream ReplicationConfig (plus the 1.12 stand-ins for item tags and ore gen). */
@Config(modid = Replication.MOD_ID, name = "replication")
public class ReplicationConfig {

    public static Disintegrator disintegrator = new Disintegrator();
    public static IdentificationChamber identificationChamber = new IdentificationChamber();
    public static MatterPipe matterPipe = new MatterPipe();
    public static Replicator replicator = new Replicator();
    public static RecipeCalculation recipeCalculation = new RecipeCalculation();
    public static MatterTank matterTank = new MatterTank();
    public static Client client = new Client();
    @Config.Comment("1.12 has no item tags: these lists replace the replication:* item tags. Entries are modid:item or modid:item@meta")
    public static Tags tags = new Tags();
    @Config.Comment("1.12 has no deepslate: the ore spawns in the deep stone layer instead")
    public static Worldgen worldgen = new Worldgen();

    public static class Disintegrator {
        @Config.RangeInt(min = 1)
        public int MAX_PROGRESS = 40;
        @Config.RangeInt(min = 1)
        public int POWER_USAGE = 1500;
        @Config.RangeInt(min = 1)
        public int TANK_CAPACITY = 16000;
    }

    public static class IdentificationChamber {
        @Config.Comment("The progress shown in game will be double")
        @Config.RangeInt(min = 1)
        public int MAX_PROGRESS = 100;
        @Config.RangeInt(min = 1)
        public int POWER_USAGE = 5000;
        @Config.RangeDouble(min = 0, max = 1)
        public double IDENTIFICATION_PROGRESS = 0.5;
    }

    public static class MatterPipe {
        @Config.RangeInt(min = 1)
        public int POWER_TRANSFER = 2560;
    }

    public static class Replicator {
        @Config.Comment("The progress shown in game will be double")
        @Config.RangeInt(min = 1)
        public int MAX_PROGRESS = 100;
        @Config.RangeInt(min = 1)
        public int POWER_TICK = 80;
        @Config.RangeDouble(min = 0, max = 1)
        public double ENCLOSURE_SPEED_MULTIPLIER = 0.8;
        @Config.RangeDouble(min = 0)
        public double ENCLOSURE_POWER_MULTIPLIER = 1.1;
    }

    public static class RecipeCalculation {
        @Config.Comment("Setting this to 0 will disable the recipe calculation")
        @Config.RangeInt(min = 0)
        public int MAX_RECIPE_DEPTH = 11;
        @Config.RangeInt(min = 1)
        public int MAX_VISITED_RECIPES = 50;
        @Config.Comment("If enabled, values of items that have a crafting remaining item like milk buckets in the cake recipe, will subtract their remaining item matter value from the calculation")
        public boolean SUBTRACT_CRAFTING_REMAINING_ITEM = true;
        @Config.Comment("Recipes from the mods on this list will get ignored when calculating matter values")
        public String[] IGNORED_RECIPE_MODS = {"ae2qolrecipes"};
    }

    public static class MatterTank {
        @Config.RangeInt(min = 1)
        public int CAPACITY = 256000;
    }

    public static class Client {
        public boolean SHOW_PRESS_SHIFT_TEXT = true;
        public boolean SHOW_MATTER_TOOLTIP_VALUES_OUTSIDE_TERMINAL = true;
    }

    public static class Tags {
        @Config.Comment("replication:cant_be_scanned")
        public String[] CANT_BE_SCANNED = {};
        @Config.Comment("replication:cant_be_disintegrated")
        public String[] CANT_BE_DISINTEGRATED = {};
        @Config.Comment("replication:skip_calculation")
        public String[] SKIP_CALCULATION = {};
        @Config.Comment("replication:ignore_crafting_result")
        public String[] DONT_CHECK_FOR_CRAFTING_RESULT = {};
    }

    public static class Worldgen {
        public boolean GENERATE_ORE = true;
        @Config.RangeInt(min = 0, max = 64)
        public int VEINS_PER_CHUNK = 5;
        @Config.RangeInt(min = 1, max = 32)
        public int VEIN_SIZE = 10;
        @Config.RangeInt(min = 1, max = 255)
        public int MIN_Y = 4;
        @Config.RangeInt(min = 1, max = 255)
        public int MAX_Y = 32;
        public int[] DIMENSION_WHITELIST = {0};
    }

    @Mod.EventBusSubscriber(modid = Replication.MOD_ID)
    public static class Sync {
        @SubscribeEvent
        public static void onChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (event.getModID().equals(Replication.MOD_ID)) ConfigManager.sync(Replication.MOD_ID, Config.Type.INSTANCE);
        }
    }
}
