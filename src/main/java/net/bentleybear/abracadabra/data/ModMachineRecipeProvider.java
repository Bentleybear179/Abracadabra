package net.bentleybear.abracadabra.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

/**
 * Recipes for other mods' machines, ported from AllTheOres' generators. Each recipe only
 * loads when its mod is installed. Allthemodium, vibranium and unobtainium have
 * hand-written ones from ATM Compat in data/abracadabra/recipe/compat instead.
 *
 * - Ender IO SAG Mill: ores, raw ores, ingots and gems into dust or gems
 * - Ender IO Alloy Smelter: the alloys
 * - Energized Power Pulverizer: the same as the SAG Mill
 */
public final class ModMachineRecipeProvider implements DataProvider {

    private static final String A = Abracadabra.MODID + ":";

    /** Extra dust a raw ore gives in the SAG Mill: another metal, with this chance. */
    private record Byproduct(String metal, double chance) {
    }

    private static final Map<String, Byproduct> RAW_BYPRODUCTS = Map.of(
            "aluminum", new Byproduct("zinc", 0.05),
            "lead", new Byproduct("silver", 0.45),
            "nickel", new Byproduct("platinum", 0.25),
            "osmium", new Byproduct("iridium", 0.3),
            "platinum", new Byproduct("gold", 0.1),
            "silver", new Byproduct("lead", 0.45),
            "tin", new Byproduct("iron", 0.2),
            "uranium", new Byproduct("lead", 0.5),
            "zinc", new Byproduct("aluminum", 0.05),
            "iridium", new Byproduct("osmium", 0.3));

    // Energized Power output chances: one entry per item, basic and advanced pulverizer.
    private static final List<Double> SINGLE = List.of(1.0);
    private static final List<Double> ORE = List.of(1.0, 1.0, 0.25);
    private static final List<Double> ORE_ADVANCED = List.of(1.0, 1.0, 0.5, 0.25);
    private static final List<Double> RAW = List.of(1.0, 0.25);
    private static final List<Double> RAW_ADVANCED = List.of(1.0, 0.5);
    private static final List<Double> RAW_BLOCK = List.of(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 0.5, 0.5, 0.25);
    private static final List<Double> RAW_BLOCK_ADVANCED =
            List.of(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 0.75, 0.5, 0.25, 0.25);
    private static final List<Double> GEM_ORE = List.of(1.0, 0.67, 0.17);
    private static final List<Double> GEM_ORE_ADVANCED = List.of(1.0, 0.67, 0.33, 0.17);

    private final PackOutput.PathProvider recipes;
    private final List<CompletableFuture<?>> saves = new ArrayList<>();
    private CachedOutput cache;

    public ModMachineRecipeProvider(PackOutput output) {
        this.recipes = output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");
    }

    @Override
    public String getName() {
        return "Abracadabra machine recipes (Ender IO, Energized Power)";
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        this.cache = cache;
        saves.clear();
        for (MaterialDefinition material : Materials.ALL) {
            String id = material.id();
            switch (material.category()) {
                case METAL -> metal(id);
                case ALLOY -> {
                    sag(id + "_ingot", "c:ingots/" + id, List.of(output(id + "_dust")), false);
                    pulverizer(id, "ingot", "c:ingots/" + id, id + "_dust", SINGLE, SINGLE);
                }
                case GEM -> {
                    sag(id + "_ore", "c:ores/" + id, List.of(output(id, 6), output("minecraft:cobblestone", 1, 0.15)), true);
                    sag(id + "_gem", "c:gems/" + id, List.of(output(id + "_dust")), false);
                    pulverizer(id, "ore", "c:ores/" + id, id, GEM_ORE, GEM_ORE_ADVANCED);
                    pulverizer(id, "gem", "c:gems/" + id, id + "_dust", SINGLE, SINGLE);
                }
                case MINERAL -> {
                    sag(id + "_ore", "c:ores/" + id, List.of(output(id + "_dust", 6)), false);
                    pulverizer(id, "ore", "c:ores/" + id, id + "_dust", ORE, ORE_ADVANCED);
                }
                case VANILLA -> {
                }
            }
        }
        alloy("steel", 1, "c:ingots/iron", 1, "minecraft:coals", 1);
        alloy("invar", 3, "c:ingots/iron", 2, "c:ingots/nickel", 1);
        alloy("electrum", 2, "c:ingots/gold", 1, "c:ingots/silver", 1);
        alloy("bronze", 4, "c:ingots/copper", 3, "c:ingots/tin", 1);
        alloy("brass", 4, "c:ingots/copper", 3, "c:ingots/zinc", 1);
        alloy("enderium", 4, "c:ingots/lead", 3, "c:ingots/platinum", 1, "c:ender_pearls", 2);
        alloy("lumium", 4, "c:dusts/glowstone", 4, "c:ingots/silver", 1, "c:ingots/tin", 3);
        alloy("signalum", 4, "c:ingots/copper", 3, "c:ingots/silver", 1, "c:dusts/redstone", 4);
        alloy("constantan", 2, "c:ingots/copper", 1, "c:ingots/nickel", 1);
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private void metal(String id) {
        String dust = id + "_dust";
        List<JsonObject> raw = new ArrayList<>(List.of(output(dust), output(dust, 1, 0.25)));
        Byproduct byproduct = RAW_BYPRODUCTS.get(id);
        if (byproduct != null) raw.add(output(byproduct.metal() + "_dust", 1, byproduct.chance()));
        sag("raw_" + id, "c:raw_materials/" + id, raw, true);
        sag(id + "_ore", "c:ores/" + id,
                List.of(output("raw_" + id), output("raw_" + id, 1, 0.33), output("minecraft:cobblestone", 1, 0.15)), true);
        sag(id + "_ingot", "c:ingots/" + id, List.of(output(dust)), false);

        if (id.equals("tin")) return; // Energized Power has its own tin recipes
        pulverizer(id, "ore", "c:ores/" + id, dust, ORE, ORE_ADVANCED);
        pulverizer(id, "raw", "c:raw_materials/" + id, dust, RAW, RAW_ADVANCED);
        pulverizer(id, "raw_block", "c:storage_blocks/raw_" + id, dust, RAW_BLOCK, RAW_BLOCK_ADVANCED);
        pulverizer(id, "ingot", "c:ingots/" + id, dust, SINGLE, SINGLE);
    }

    // --------------------------------------------------
    // Ender IO
    // --------------------------------------------------

    /** {@code multiply}: grinding balls raise the output. Ingots and dust ores don't get that bonus. */
    private void sag(String name, String inputTag, List<JsonObject> outputs, boolean multiply) {
        JsonObject recipe = recipe("enderio", "enderio:sag_milling");
        if (!multiply) recipe.addProperty("bonus", "none");
        recipe.addProperty("energy", 2400);
        recipe.addProperty("input", "#" + inputTag);
        recipe.add("outputs", array(outputs));
        save("compat/enderio/sag_milling/" + name, recipe);
    }

    /** Ingredients alternate tag, count. */
    private void alloy(String alloy, int count, Object... ingredients) {
        JsonArray inputs = new JsonArray();
        for (int i = 0; i < ingredients.length; i += 2) {
            JsonObject input = new JsonObject();
            input.addProperty("count", (Integer) ingredients[i + 1]);
            input.addProperty("ingredient", "#" + ingredients[i]);
            inputs.add(input);
        }
        JsonObject recipe = recipe("enderio", "enderio:alloy_smelting");
        recipe.addProperty("energy", 4800);
        recipe.addProperty("experience", 0.3);
        recipe.add("inputs", inputs);
        recipe.add("output", item(alloy + "_ingot", count));
        save("compat/enderio/alloy_smelting/" + alloy + "_ingot", recipe);
    }

    private static JsonObject output(String item) {
        return output(item, 1);
    }

    private static JsonObject output(String item, int count) {
        JsonObject output = new JsonObject();
        output.add("item", item(item, count));
        return output;
    }

    private static JsonObject output(String item, int count, double chance) {
        JsonObject output = output(item, count);
        output.addProperty("chance", chance);
        return output;
    }

    // --------------------------------------------------
    // Energized Power
    // --------------------------------------------------

    private void pulverizer(String material, String kind, String inputTag, String result,
                            List<Double> chances, List<Double> advancedChances) {
        JsonObject output = new JsonObject();
        output.add("percentages", numbers(chances));
        output.add("percentagesAdvanced", numbers(advancedChances));
        JsonObject resultItem = new JsonObject();
        resultItem.addProperty("id", id(result));
        output.add("result", resultItem);

        JsonObject recipe = recipe("energizedpower", "energizedpower:pulverizer");
        recipe.addProperty("ingredient", "#" + inputTag);
        recipe.add("result", output);
        save("compat/energizedpower/pulverizer/" + material + "/" + kind, recipe);
    }

    // --------------------------------------------------
    // Shared
    // --------------------------------------------------

    /** A recipe that only loads when {@code mod} is installed. */
    private static JsonObject recipe(String mod, String type) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "neoforge:mod_loaded");
        condition.addProperty("modid", mod);
        JsonArray conditions = new JsonArray();
        conditions.add(condition);
        JsonObject recipe = new JsonObject();
        recipe.add("neoforge:conditions", conditions);
        recipe.addProperty("type", type);
        return recipe;
    }

    /** Names without a namespace are Abracadabra items. */
    private static String id(String item) {
        return item.contains(":") ? item : A + item;
    }

    private static JsonObject item(String item, int count) {
        JsonObject json = new JsonObject();
        json.addProperty("count", count);
        json.addProperty("id", id(item));
        return json;
    }

    private static JsonArray array(List<? extends JsonElement> elements) {
        JsonArray array = new JsonArray();
        elements.forEach(array::add);
        return array;
    }

    private static JsonArray numbers(List<Double> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }

    private void save(String path, JsonObject recipe) {
        saves.add(DataProvider.saveStable(cache, recipe,
                recipes.json(Identifier.fromNamespaceAndPath(Abracadabra.MODID, path))));
    }
}
