package com.buuz135.replication.calculation;

import com.buuz135.replication.Replication;
import com.buuz135.replication.ReplicationConfig;
import com.buuz135.replication.api.MatterType;
import com.buuz135.replication.packet.PacketCalculationSync;
import com.buuz135.replication.util.ItemKeys;
import com.buuz135.replication.util.ReplicationTags;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.Reader;
import java.util.*;

/**
 * Port of upstream ReplicationCalculation: default values + crafting/smelting recipe walk, run in a background thread
 * when the server starts, then synced to clients. 1.12 recipes come from the IRecipe registry and FurnaceRecipes.
 */
public class ReplicationCalculation {

    public static final Logger CALCULATOR_LOG = LogManager.getLogger("Replication Calculator");

    public static Map<String, CalculationReference> SORTED_CALCULATION_REFERENCE = new HashMap<>();
    public static Map<String, MatterCompound> DEFAULT_MATTER_COMPOUND = new HashMap<>();
    /** Every item that got a value, by item key. Read by machines (server thread). */
    public static volatile Map<String, MatterCompound> RESOLVED = new HashMap<>();
    private static volatile NBTTagCompound cachedSyncTag = new NBTTagCompound();
    /** Bumped every time a calculation finishes, so tiles can refresh pattern caches. */
    public static volatile int GENERATION = 0;
    public static volatile MatterCalculationStatus STATUS = MatterCalculationStatus.NOT_CALCULATED;
    private static Map<Ingredient, MatterCompound> INGREDIENT_CACHE = new HashMap<>();

    public enum MatterCalculationStatus {NOT_CALCULATED, CALCULATING, CALCULATED}

    /** Called on server start (the 1.12 stand-in for the datapack reload listener + tag update event). */
    public static void start() {
        STATUS = MatterCalculationStatus.CALCULATING;
        organizeRecipes();
        loadDefaults();
        Thread thread = new Thread(ReplicationCalculation::calculateRecipes, "Replication");
        thread.setDaemon(true);
        thread.start();
    }

    public static void onPlayerLogin(EntityPlayerMP player) {
        if (!cachedSyncTag.isEmpty()) Replication.NETWORK.sendTo(new PacketCalculationSync(cachedSyncTag), player);
    }

    private static void organizeRecipes() {
        CALCULATOR_LOG.info("Sorting recipes");
        long time = System.currentTimeMillis();
        INGREDIENT_CACHE = new HashMap<>();
        SORTED_CALCULATION_REFERENCE = new HashMap<>();
        Set<String> ignored = new HashSet<>();
        for (String s : ReplicationConfig.recipeCalculation.IGNORED_RECIPE_MODS) ignored.add(s.toLowerCase(Locale.ROOT));
        for (IRecipe recipe : ForgeRegistries.RECIPES.getValuesCollection()) {
            try {
                ResourceLocation id = recipe.getRegistryName();
                if (id != null && ignored.contains(id.getNamespace().toLowerCase(Locale.ROOT))) continue;
                ItemStack result = recipe.getRecipeOutput();
                if (result.isEmpty()) continue;
                NonNullList<Ingredient> ingredients = recipe.getIngredients();
                if (ingredients.isEmpty()) continue;
                addReference(String.valueOf(id), result, new ArrayList<>(ingredients));
            } catch (Throwable t) {
                CALCULATOR_LOG.debug("Skipping recipe " + recipe.getRegistryName(), t);
            }
        }
        int i = 0;
        for (Map.Entry<ItemStack, ItemStack> entry : FurnaceRecipes.instance().getSmeltingList().entrySet()) {
            if (entry.getValue().isEmpty() || entry.getKey().isEmpty()) continue;
            addReference("smelting/" + (i++), entry.getValue(), Collections.singletonList(Ingredient.fromStacks(entry.getKey())));
        }
        CALCULATOR_LOG.info("Sorted " + SORTED_CALCULATION_REFERENCE.size() + " Recipes in " + (System.currentTimeMillis() - time) + "ms");
    }

    private static void addReference(String id, ItemStack result, List<Ingredient> inputs) {
        String key = ItemKeys.key(result);
        if (key.isEmpty()) return;
        SORTED_CALCULATION_REFERENCE.computeIfAbsent(key, s -> new CalculationReference(key, result)).getReferences().add(new RecipeReference(id, result, inputs));
    }

    private static void loadDefaults() {
        long time = System.currentTimeMillis();
        Map<String, MatterCompound> defaults = new HashMap<>();
        for (DefaultMatterValues.Entry entry : DefaultMatterValues.ENTRIES) {
            for (String key : keysFor(entry.item, entry.ore)) defaults.put(key, compoundOf(entry.values));
        }
        loadJsonValues(defaults);
        DEFAULT_MATTER_COMPOUND = defaults;
        CALCULATOR_LOG.info("Loaded " + defaults.size() + " default values in " + (System.currentTimeMillis() - time) + "ms");
    }

    private static MatterCompound compoundOf(MatterValue[] values) {
        MatterCompound compound = new MatterCompound();
        for (MatterValue v : values) compound.add(new MatterValue(v.getMatter(), v.getAmount()));
        return compound;
    }

    private static List<String> keysFor(@Nullable String item, @Nullable String ore) {
        List<String> keys = new ArrayList<>();
        if (item != null) {
            ItemStack stack = ItemKeys.fromKey(item);
            if (!stack.isEmpty()) keys.add(ItemKeys.key(stack));
        } else if (ore != null) {
            List<String> names = new ArrayList<>();
            if (ore.endsWith("*")) {
                String prefix = ore.substring(0, ore.length() - 1);
                for (String name : OreDictionary.getOreNames()) if (name.startsWith(prefix)) names.add(name);
            } else {
                names.add(ore);
            }
            for (String name : names) {
                if (!OreDictionary.doesOreNameExist(name)) continue;
                for (ItemStack s : OreDictionary.getOres(name, false)) for (ItemStack e : ItemKeys.expand(s)) keys.add(ItemKeys.key(e));
            }
        }
        return keys;
    }

    /**
     * Datapack stand-in: config/replication/matter_values/*.json, same shape as the upstream matter_value recipe
     * ({"input": {"item": "minecraft:stone", "data": 0} | {"ore": "logWood"} | {"tag": "logWood"}, "matter": [{"type": "replication:earth", "amount": 2}]}).
     * A file may also hold a JSON array of those objects.
     */
    private static void loadJsonValues(Map<String, MatterCompound> defaults) {
        File dir = new File(Loader.instance().getConfigDir(), "replication/matter_values");
        if (!dir.exists() && dir.mkdirs()) writeExample(dir);
        File[] files = dir.listFiles((d, n) -> n.endsWith(".json"));
        if (files == null) return;
        Arrays.sort(files);
        for (File file : files) {
            try (Reader reader = new FileReader(file)) {
                JsonElement root = new JsonParser().parse(reader);
                List<JsonObject> objects = new ArrayList<>();
                if (root.isJsonArray()) for (JsonElement e : root.getAsJsonArray()) objects.add(e.getAsJsonObject());
                else objects.add(root.getAsJsonObject());
                for (JsonObject obj : objects) {
                    JsonObject input = obj.getAsJsonObject("input");
                    String item = null, ore = null;
                    if (input.has("item")) item = input.get("item").getAsString() + (input.has("data") ? "@" + input.get("data").getAsInt() : "");
                    if (input.has("ore")) ore = input.get("ore").getAsString();
                    if (input.has("tag")) ore = input.get("tag").getAsString();
                    MatterCompound compound = new MatterCompound();
                    for (JsonElement m : obj.getAsJsonArray("matter")) {
                        JsonObject mo = m.getAsJsonObject();
                        MatterType type = MatterType.byName(mo.get("type").getAsString());
                        if (type != MatterType.EMPTY) compound.add(new MatterValue(type, mo.get("amount").getAsDouble()));
                    }
                    for (String key : keysFor(item, ore)) {
                        if (compound.getValues().isEmpty()) defaults.remove(key);
                        else defaults.put(key, compound.duplicate());
                    }
                }
            } catch (Exception e) {
                CALCULATOR_LOG.error("Failed to read matter values from " + file, e);
            }
        }
    }

    private static void writeExample(File dir) {
        JsonArray array = new JsonArray();
        JsonObject obj = new JsonObject();
        JsonObject input = new JsonObject();
        input.addProperty("item", "minecraft:dirt");
        input.addProperty("data", 0);
        obj.add("input", input);
        JsonArray matter = new JsonArray();
        JsonObject earth = new JsonObject();
        earth.addProperty("type", "replication:earth");
        earth.addProperty("amount", 1);
        matter.add(earth);
        obj.add("matter", matter);
        array.add(obj);
        try (FileWriter w = new FileWriter(new File(dir, "example.json.disabled"))) {
            w.write(array.toString());
        } catch (Exception ignored) {
        }
    }

    private static void calculateRecipes() {
        try {
            long time = System.currentTimeMillis();
            NBTTagCompound tempTag = new NBTTagCompound();
            Map<String, MatterCompound> resolved = new HashMap<>();
            long timeTracker = System.currentTimeMillis();
            int checked = 0;
            int total = ForgeRegistries.ITEMS.getValuesCollection().size();
            for (Item item : ForgeRegistries.ITEMS.getValuesCollection()) {
                checked++;
                if (System.currentTimeMillis() - timeTracker > 10000) {
                    CALCULATOR_LOG.info("Progress " + checked + " of " + total + " items");
                    timeTracker = System.currentTimeMillis();
                }
                for (ItemStack stack : subtypes(item)) {
                    try {
                        String key = ItemKeys.key(stack);
                        if (key.isEmpty() || resolved.containsKey(key)) continue;
                        if (!DEFAULT_MATTER_COMPOUND.containsKey(key) && !SORTED_CALCULATION_REFERENCE.containsKey(key)) continue;
                        MatterCompound compound = getMatterCompound(stack, 0, new HashSet<>(), new HashSet<>());
                        if (compound != null && !compound.getValues().isEmpty()) {
                            resolved.put(key, compound);
                            tempTag.setTag(key, compound.serializeNBT());
                        }
                    } catch (Throwable e) {
                        CALCULATOR_LOG.info("Failed to calculate " + item.getRegistryName(), e);
                    }
                }
            }
            CALCULATOR_LOG.info("Resolved " + resolved.size() + " values in " + (System.currentTimeMillis() - time) + "ms");
            RESOLVED = resolved;
            cachedSyncTag = tempTag;
            STATUS = MatterCalculationStatus.CALCULATED;
            GENERATION++;
            if (FMLCommonHandler.instance().getMinecraftServerInstance() != null) {
                FMLCommonHandler.instance().getMinecraftServerInstance().addScheduledTask(() -> {
                    for (EntityPlayerMP player : FMLCommonHandler.instance().getMinecraftServerInstance().getPlayerList().getPlayers()) {
                        Replication.NETWORK.sendTo(new PacketCalculationSync(cachedSyncTag), player);
                    }
                });
            }
        } catch (Throwable t) {
            CALCULATOR_LOG.error("Matter calculation failed", t);
            STATUS = MatterCalculationStatus.CALCULATED;
        }
    }

    private static List<ItemStack> subtypes(Item item) {
        if (item.getHasSubtypes()) return ItemKeys.expand(new ItemStack(item, 1, OreDictionary.WILDCARD_VALUE));
        return Collections.singletonList(new ItemStack(item));
    }

    /** Value of a stack as used by the machines (server side). */
    @Nullable
    public static MatterCompound getMatterCompound(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return RESOLVED.get(ItemKeys.key(stack));
    }

    @Nullable
    private static MatterCompound getMatterCompound(ItemStack item, int depth, Set<String> visitedRecipes, Set<String> visitedCalculations) {
        return getMatterCompound(item, depth, visitedRecipes, visitedCalculations, null);
    }

    @Nullable
    private static MatterCompound getMatterCompound(ItemStack item, int depth, Set<String> visitedRecipes, Set<String> visitedCalculations, @Nullable MatterCompound result) {
        String key = ItemKeys.key(item);
        MatterCompound defaultValue = DEFAULT_MATTER_COMPOUND.get(key);
        if (defaultValue != null) {
            result = result == null ? defaultValue : result.compare(defaultValue);
        } else {
            if (ReplicationConfig.recipeCalculation.MAX_RECIPE_DEPTH == 0) return null;
            if (ReplicationTags.SKIP_CALCULATION.contains(item)) return null;
            CalculationReference reference = SORTED_CALCULATION_REFERENCE.get(key);
            if (reference != null) {
                MatterCompound temp = reference.resolve(depth, visitedRecipes, visitedCalculations);
                if (temp != null) result = result == null ? temp : result.compare(temp);
            }
        }
        return result;
    }

    @Nullable
    private static MatterCompound getMatterCompound(Ingredient input, int depth, Set<String> visitedRecipes, Set<String> visitedCalculations) {
        MatterCompound cached = INGREDIENT_CACHE.get(input);
        if (cached != null) return cached;
        MatterCompound result = null;
        for (ItemStack raw : input.getMatchingStacks()) {
            for (ItemStack item : ItemKeys.expand(raw)) {
                MatterCompound temp = getMatterCompound(item, depth, visitedRecipes, visitedCalculations, result);
                if (ReplicationConfig.recipeCalculation.SUBTRACT_CRAFTING_REMAINING_ITEM && temp != null && item.getItem().hasContainerItem(item)
                        && !ReplicationTags.DONT_CHECK_FOR_CRAFTING_RESULT.contains(item)) {
                    ItemStack remaining = item.getItem().getContainerItem(item);
                    if (ItemStack.areItemsEqualIgnoreDurability(remaining, item)) {
                        temp = new MatterCompound();
                    } else if (!remaining.isEmpty()) {
                        MatterCompound rem = getMatterCompound(remaining, depth, visitedRecipes, visitedCalculations, result);
                        if (rem != null) temp = temp.duplicate().substract(rem);
                    }
                }
                result = result == null ? temp : result.compare(temp);
            }
        }
        if (result != null) INGREDIENT_CACHE.put(input, result);
        return result;
    }

    private static class RecipeReference {
        private final String name;
        private final ItemStack output;
        private final List<Ingredient> inputs;
        private MatterCompound cachedCompound;

        RecipeReference(String name, ItemStack output, List<Ingredient> inputs) {
            this.name = name;
            this.output = output;
            this.inputs = inputs;
        }
    }

    public static class CalculationReference {
        private final Set<RecipeReference> references = new LinkedHashSet<>();
        private final ItemStack stack;
        private final String name;
        private boolean resolved = false;
        private MatterCompound cached;

        CalculationReference(String name, ItemStack stack) {
            this.name = name;
            this.stack = stack;
        }

        Set<RecipeReference> getReferences() {
            return references;
        }

        @Nullable
        MatterCompound resolve(int depth, Set<String> visitedRecipes, Set<String> visitedCalculations) {
            if (visitedCalculations.contains(name)) return null;
            visitedCalculations.add(name);
            if (resolved) return cached;
            MatterCompound result = DEFAULT_MATTER_COMPOUND.get(name);
            if (result != null) {
                resolved = true;
                cached = result;
                return cached;
            }
            if (visitedCalculations.size() > ReplicationConfig.recipeCalculation.MAX_RECIPE_DEPTH
                    || visitedRecipes.size() > ReplicationConfig.recipeCalculation.MAX_VISITED_RECIPES) {
                return cached;
            }
            for (RecipeReference reference : references) {
                if (visitedRecipes.contains(reference.name)) continue;
                MatterCompound temp = null;
                if (reference.cachedCompound != null) {
                    temp = reference.cachedCompound;
                } else {
                    visitedRecipes.add(reference.name);
                    for (Ingredient input : reference.inputs) {
                        if (input == Ingredient.EMPTY || input.getMatchingStacks().length == 0) continue;
                        MatterCompound inputMatter = getMatterCompound(input, depth + 1, new HashSet<>(visitedRecipes), new HashSet<>(visitedCalculations));
                        if (inputMatter == null) {
                            temp = null;
                            break;
                        }
                        if (temp == null) temp = new MatterCompound();
                        temp.add(inputMatter);
                    }
                    if (temp != null) {
                        temp.divide(reference.output.getCount());
                        reference.cachedCompound = temp;
                    }
                }
                if (temp != null) {
                    if (result == null) {
                        if (!temp.getValues().isEmpty()) result = temp;
                    } else {
                        result = result.compare(temp);
                    }
                }
            }
            if (result != null) {
                resolved = true;
                cached = result;
            }
            return result;
        }
    }

    /** Used by the /replication export-to-csv command. */
    public static String csvHeader() {
        StringBuilder b = new StringBuilder();
        for (MatterType type : MatterType.values()) {
            if (b.length() > 0) b.append(',');
            b.append(type == MatterType.EMPTY ? "" : type.getId());
        }
        return b.toString();
    }

    public static void exportCsv(File file, Map<String, MatterCompound> values) throws Exception {
        try (FileWriter pw = new FileWriter(file)) {
            pw.write(csvHeader() + "\n");
            for (Map.Entry<String, MatterCompound> e : values.entrySet()) {
                StringBuilder line = new StringBuilder(e.getKey());
                for (MatterType type : MatterType.REAL) {
                    MatterValue v = e.getValue().getValues().get(type);
                    line.append(',').append(v == null ? "0.0" : String.valueOf(v.getAmount()));
                }
                pw.write(line + "\n");
            }
        }
    }
}
