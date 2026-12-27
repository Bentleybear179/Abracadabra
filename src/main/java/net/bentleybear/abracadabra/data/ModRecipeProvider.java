
package net.bentleybear.abracadabra.data;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.data.tags.ModItemTags;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModCompressedBlocks;
import net.bentleybear.abracadabra.registry.ModItems;

import net.bentleybear.abracadabra.registry.ModEquipment;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.Identifier;
import net.minecraft.core.HolderGetter;
import net.minecraft.advancements.Advancement;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class ModRecipeProvider extends RecipeProvider {

    public ModRecipeProvider(
            BootstrapContext<Recipe<?>> recipes,
            BootstrapContext<Advancement> advancements
    ) {
        super(recipes, advancements);
    }

    @Override
    protected void buildRecipes() {

        // Each tier defines its ingredient and output multiplier once.
        List<HammerTier> hammerTiers = List.of(
                new HammerTier("standard",
                        Ingredient.of(this.items.getOrThrow(ModItemTags.STANDARD_ORE_HAMMERS)), 1),
                new HammerTier("allthemodium",
                        Ingredient.of(ModItems.ALLTHEMODIUM_ORE_HAMMER.get()), 2),
                new HammerTier("vibranium",
                        Ingredient.of(ModItems.VIBRANIUM_ORE_HAMMER.get()), 3),
                new HammerTier("unobtainium",
                        Ingredient.of(ModItems.UNOBTAINIUM_ORE_HAMMER.get()), 4)
        );

        addHammerRecipes(hammerTiers);

        // Stage 2: Custom material conversions.
        addMaterialConversions();

        // Stage 3: Smelting and blasting recipes.
        addSmeltingAndBlastingRecipes();

        // Stage 4: Vanilla dust smelting and blasting.
        addVanillaDustRecipes();

        // Stage 5: Gear, plate and rod crafting.
        addPartCraftingRecipes(hammerTiers);

        addTeleportPadRecipe();
        addGemEquipmentRecipes();

        addCompressedRecipes();
    }

    /** Nine of a block make its next compressed level, and each level crafts back into nine. */
    private void addCompressedRecipes() {
        for (var entry : ModCompressedBlocks.ALL.entrySet()) {
            Block block = entry.getValue().block().get();
            Block previous = BuiltInRegistries.BLOCK.getValue(entry.getValue().previous());
            ShapedRecipeBuilder.shaped(this.items, RecipeCategory.BUILDING_BLOCKS, block)
                    .pattern("###")
                    .pattern("###")
                    .pattern("###")
                    .define('#', previous)
                    .group("compressed")
                    .unlockedBy("has_block", this.has(previous))
                    .save(this.output, Abracadabra.MODID + ":compressed/compress/" + entry.getKey());
            ShapelessRecipeBuilder.shapeless(this.items, RecipeCategory.BUILDING_BLOCKS, previous, 9)
                    .requires(block)
                    .group("compressed")
                    .unlockedBy("has_block", this.has(block))
                    .save(this.output, Abracadabra.MODID + ":compressed/decompress/" + entry.getKey());
        }

        // Crush compressed stone and cobblestone into compressed gravel, and that into compressed
        // sand, with any ore hammer, keeping the level.
        Ingredient hammer = Ingredient.of(this.items.getOrThrow(ModItemTags.ORE_HAMMERS));
        for (int level = 1; level <= ModCompressedBlocks.LEVELS; level++) {
            crush(hammer, "stone", "gravel", level);
            crush(hammer, "cobblestone", "gravel", level);
            crush(hammer, "gravel", "sand", level);
        }
    }

    private void crush(Ingredient hammer, String from, String to, int level) {
        Block input = ModCompressedBlocks.ALL.get(from + "_" + level + "x").block().get();
        Block result = ModCompressedBlocks.ALL.get(to + "_" + level + "x").block().get();
        ShapelessRecipeBuilder.shapeless(this.items, RecipeCategory.BUILDING_BLOCKS, result)
                .requires(hammer)
                .requires(input)
                .group("compressed_crushing")
                .unlockedBy("has_block", this.has(input))
                .save(this.output, Abracadabra.MODID + ":compressed/crush/" + from + "_" + level + "x_to_" + to);
    }

    /** Ruby, sapphire and peridot tools and armor, in the usual patterns. */
    private void addGemEquipmentRecipes() {
        for (String gem : ModEquipment.GEMS) {
            TagKey<Item> gems = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "gems/" + gem));
            addGemRecipe(gem, "sword", gems, true, "G", "G", "S");
            addGemRecipe(gem, "pickaxe", gems, true, "GGG", " S ", " S ");
            addGemRecipe(gem, "axe", gems, true, "GG", "GS", " S");
            addGemRecipe(gem, "shovel", gems, true, "G", "S", "S");
            addGemRecipe(gem, "hoe", gems, true, "GG", " S", " S");
            addGemRecipe(gem, "helmet", gems, false, "GGG", "G G");
            addGemRecipe(gem, "chestplate", gems, false, "G G", "GGG", "GGG");
            addGemRecipe(gem, "leggings", gems, false, "GGG", "G G", "G G");
            addGemRecipe(gem, "boots", gems, false, "G G", "G G");
        }
    }

    private void addGemRecipe(String gem, String piece, TagKey<Item> gems, boolean stick, String... pattern) {
        var recipe = ShapedRecipeBuilder.shaped(this.items, piece.equals("sword") || !stick ? RecipeCategory.COMBAT : RecipeCategory.TOOLS,
                ModEquipment.EQUIPMENT.get(gem + "_" + piece).get());
        for (String row : pattern) recipe.pattern(row);
        recipe.define('G', gems);
        if (stick) recipe.define('S', Items.STICK);
        recipe.unlockedBy("has_" + gem, this.has(gems)).save(this.output, Abracadabra.MODID + ":equipment/" + gem + "_" + piece);
    }

    private void addTeleportPadRecipe() {
        Item nugget = ModItems.getMaterialItem("allthemodium_nugget").get();
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.MISC,
                        ModBlocks.getMaterialBlock("teleport_pad").get())
                .pattern(" E ")
                .pattern("EAE")
                .pattern(" E ")
                .define('E', nugget)
                .define('A', Items.ENDER_PEARL)
                .unlockedBy("has_allthemodium_nugget", this.has(nugget))
                .save(this.output); // id defaults to abracadabra:teleport_pad
    }

    // --------------------------------------------------
    // STAGE 1: HAMMER RECIPES
    // --------------------------------------------------

    private record HammerTier(String name, Ingredient ingredient, int multiplier) {}

    private void addHammerRecipes(List<HammerTier> hammerTiers) {
        for (HammerTier tier : hammerTiers) {
            for (MaterialDefinition material : Materials.ITEM_MATERIALS) {
                addMaterialRecipes(material, tier.ingredient(), tier.name(), tier.multiplier());
            }
        }
    }

    private void addMaterialRecipes(
            MaterialDefinition material,
            Ingredient hammer,
            String hammerName,
            int multiplier
    ) {

        Item dust = getMaterialItem(
                material,
                MaterialDefinition.Part.DUST
        );

        // Ingot -> Dust.
        if (dust != null
                && material.parts().contains(MaterialDefinition.Part.INGOT)) {

            Item ingot = getMaterialItem(
                    material,
                    MaterialDefinition.Part.INGOT
            );

            if (ingot != null) {
                hammer(
                        material, hammer, hammerName, multiplier,
                        ingot, dust, 1, "ingot", "dust"
                );
            }
        }

        // Raw material -> Dust.
        if (dust != null
                && material.parts().contains(MaterialDefinition.Part.RAW)) {

            Item raw = getMaterialItem(
                    material,
                    MaterialDefinition.Part.RAW
            );

            if (raw != null) {
                hammer(
                        material, hammer, hammerName, multiplier,
                        raw, dust, 2, "raw", "dust"
                );
            }
        }

        // Gem -> Dust.
        if (dust != null
                && material.parts().contains(MaterialDefinition.Part.GEM)) {

            Item gem = getMaterialItem(
                    material,
                    MaterialDefinition.Part.GEM
            );

            if (gem != null) {
                hammer(
                        material, hammer, hammerName, multiplier,
                        gem, dust, 1, "gem", "dust"
                );
            }
        }

        // Ore processing.
        for (MaterialDefinition.Part part : material.parts()) {

            if (!isOrePart(part)) {
                continue;
            }

            Item ore = getOreItem(material, part);

            if (ore == null) {
                continue;
            }

            Item result;
            String outputName;

            switch (material.category()) {

                case METAL -> {
                    // Metal ore -> 2 raw materials.
                    result = getMaterialItem(
                            material,
                            MaterialDefinition.Part.RAW
                    );
                    outputName = "raw";
                }

                case GEM -> {
                    // Gem ore -> 2 gems.
                    result = getMaterialItem(
                            material,
                            MaterialDefinition.Part.GEM
                    );
                    outputName = "gem";
                }

                default -> {
                    // Mineral ore -> 2 dust.
                    result = dust;
                    outputName = "dust";
                }
            }

            if (result == null) {
                continue;
            }

            hammer(
                    material, hammer, hammerName, multiplier,
                    ore, result, 2, getPartName(part), outputName
            );
        }
    }


    private void hammer(
            MaterialDefinition material,
            Ingredient hammer,
            String hammerName,
            int multiplier,
            Item input,
            Item result,
            int normalAmount,
            String inputName,
            String outputName
    ) {

        int amount = normalAmount * multiplier;

        ShapelessRecipeBuilder.shapeless(
                        this.items,
                        RecipeCategory.MISC,
                        result,
                        amount
                )
                .requires(hammer)
                .requires(input)
                .unlockedBy("has_hammer", this.has(ModItems.DIAMOND_ORE_HAMMER.get()))
                .unlockedBy("has_input", this.has(input))
                .save(
                        this.output,
                        recipePath(
                                material,
                                hammerName,
                                inputName,
                                outputName
                        )
                );
    }

    // --------------------------------------------------
    // STAGE 2: MATERIAL CONVERSIONS
    // --------------------------------------------------

    private void addMaterialConversions() {

        for (MaterialDefinition material : Materials.ITEM_MATERIALS) {

            // Leave all vanilla materials alone.
            if (material.vanilla()) {
                continue;
            }

            // Only custom metals and alloys.
            if (material.category() != MaterialDefinition.Category.METAL
                    && material.category() != MaterialDefinition.Category.ALLOY) {
                continue;
            }

            addIngotBlockConversions(material);
            addNuggetConversions(material);
            addRawBlockConversions(material);
        }
    }

    private void addIngotBlockConversions(
            MaterialDefinition material
    ) {

        if (!material.parts().contains(MaterialDefinition.Part.INGOT)
                || !material.parts().contains(MaterialDefinition.Part.BLOCK)) {
            return;
        }

        Item ingot = getMaterialItem(
                material,
                MaterialDefinition.Part.INGOT
        );

        Item block = getMaterialBlockItem(
                material,
                MaterialDefinition.Part.BLOCK
        );

        if (ingot == null || block == null) {
            return;
        }

        // Nine ingots -> one block.
        ShapedRecipeBuilder.shaped(
                        this.items,
                        RecipeCategory.MISC,
                        block
                )
                .pattern("III")
                .pattern("III")
                .pattern("III")
                .define('I', ingot)
                .unlockedBy("has_ingot", this.has(ingot))
                .save(
                        this.output,
                        conversionPath(material, "block_from_ingots")
                );

        // One block -> nine ingots.
        ShapelessRecipeBuilder.shapeless(
                        this.items,
                        RecipeCategory.MISC,
                        ingot,
                        9
                )
                .requires(block)
                .unlockedBy("has_block", this.has(block))
                .save(
                        this.output,
                        conversionPath(material, "ingots_from_block")
                );
    }

    private void addNuggetConversions(
            MaterialDefinition material
    ) {

        if (!material.parts().contains(MaterialDefinition.Part.INGOT)
                || !material.parts().contains(MaterialDefinition.Part.NUGGET)) {
            return;
        }

        Item ingot = getMaterialItem(
                material,
                MaterialDefinition.Part.INGOT
        );

        Item nugget = getMaterialItem(
                material,
                MaterialDefinition.Part.NUGGET
        );

        if (ingot == null || nugget == null) {
            return;
        }

        // Nine nuggets -> one ingot.
        ShapedRecipeBuilder.shaped(
                        this.items,
                        RecipeCategory.MISC,
                        ingot
                )
                .pattern("NNN")
                .pattern("NNN")
                .pattern("NNN")
                .define('N', nugget)
                .unlockedBy("has_nugget", this.has(nugget))
                .save(
                        this.output,
                        conversionPath(material, "ingot_from_nuggets")
                );

        // One ingot -> nine nuggets.
        ShapelessRecipeBuilder.shapeless(
                        this.items,
                        RecipeCategory.MISC,
                        nugget,
                        9
                )
                .requires(ingot)
                .unlockedBy("has_ingot", this.has(ingot))
                .save(
                        this.output,
                        conversionPath(material, "nuggets_from_ingot")
                );
    }

    private void addRawBlockConversions(
            MaterialDefinition material
    ) {

        if (!material.parts().contains(MaterialDefinition.Part.RAW)
                || !material.parts().contains(MaterialDefinition.Part.RAW_BLOCK)) {
            return;
        }

        Item raw = getMaterialItem(
                material,
                MaterialDefinition.Part.RAW
        );

        Item rawBlock = getMaterialBlockItem(
                material,
                MaterialDefinition.Part.RAW_BLOCK
        );

        if (raw == null || rawBlock == null) {
            return;
        }

        // Nine raw materials -> one raw block.
        ShapedRecipeBuilder.shaped(
                        this.items,
                        RecipeCategory.MISC,
                        rawBlock
                )
                .pattern("RRR")
                .pattern("RRR")
                .pattern("RRR")
                .define('R', raw)
                .unlockedBy("has_raw_material", this.has(raw))
                .save(
                        this.output,
                        conversionPath(material, "raw_block_from_raw")
                );

        // One raw block -> nine raw materials.
        ShapelessRecipeBuilder.shapeless(
                        this.items,
                        RecipeCategory.MISC,
                        raw,
                        9
                )
                .requires(rawBlock)
                .unlockedBy("has_raw_block", this.has(rawBlock))
                .save(
                        this.output,
                        conversionPath(material, "raw_from_raw_block")
                );
    }

    // --------------------------------------------------
    // STAGE 3: SMELTING AND BLASTING
    // --------------------------------------------------

    private void addSmeltingAndBlastingRecipes() {

        for (MaterialDefinition material : Materials.ITEM_MATERIALS) {

            // Do not generate recipes for vanilla materials.
            if (material.vanilla()) {
                continue;
            }

            // Only custom metals and alloys.
            if (material.category() != MaterialDefinition.Category.METAL
                    && material.category() != MaterialDefinition.Category.ALLOY) {
                continue;
            }

            Item ingot = getMaterialItem(
                    material,
                    MaterialDefinition.Part.INGOT
            );

            if (ingot == null) {
                continue;
            }

            // Raw material -> ingot.
            if (material.parts().contains(MaterialDefinition.Part.RAW)) {

                Item raw = getMaterialItem(
                        material,
                        MaterialDefinition.Part.RAW
                );

                if (raw != null) {
                    addCookingRecipes(
                            material,
                            raw,
                            ingot,
                            "ingot_from_raw"
                    );
                }
            }

            // Dust -> ingot.
            if (material.parts().contains(MaterialDefinition.Part.DUST)) {

                Item dust = getMaterialItem(
                        material,
                        MaterialDefinition.Part.DUST
                );

                if (dust != null) {
                    addCookingRecipes(
                            material,
                            dust,
                            ingot,
                            "ingot_from_dust"
                    );
                }
            }

            // Ore -> ingot. Only custom metals have ore smelting.
            if (material.category() == MaterialDefinition.Category.METAL) {

                for (MaterialDefinition.Part part : material.parts()) {

                    if (!isOrePart(part)) {
                        continue;
                    }

                    Item ore = getOreItem(material, part);

                    if (ore != null) {
                        addCookingRecipes(
                                material,
                                ore,
                                ingot,
                                "ingot_from_" + getPartName(part)
                        );
                    }
                }
            }
        }
    }

// --------------------------------------------------
// STAGE 4: VANILLA DUST SMELTING AND BLASTING
// --------------------------------------------------

    private void addVanillaDustRecipes() {

        for (MaterialDefinition material : Materials.ITEM_MATERIALS) {

            if (!material.vanilla()) {
                continue;
            }

            // Get the vanilla material's dust item.
            Item dust = getMaterialItem(
                    material,
                    MaterialDefinition.Part.DUST
            );

            if (dust == null) {
                continue;
            }

            // Determine the resulting vanilla item.
            Item result = switch (material.id()) {
                case "copper" -> Items.COPPER_INGOT;
                case "iron" -> Items.IRON_INGOT;
                case "gold" -> Items.GOLD_INGOT;
                case "diamond" -> Items.DIAMOND;
                case "netherite" -> Items.NETHERITE_INGOT;
                default -> null;
            };

            if (result == null) {
                continue;
            }

            addCookingRecipes(
                    material,
                    dust,
                    result,
                    "result_from_dust"
            );
        }
    }

    // --------------------------------------------------
// STAGE 5: GEARS, PLATES AND RODS
// --------------------------------------------------

    private void addPartCraftingRecipes(List<HammerTier> hammerTiers) {

        for (MaterialDefinition material : Materials.ITEM_MATERIALS) {

            Item ingot = getMaterialItem(
                    material,
                    MaterialDefinition.Part.INGOT
            );

            Item nugget = getMaterialItem(
                    material,
                    MaterialDefinition.Part.NUGGET
            );

            // Gear: four ingots around one nugget.
            if (material.parts().contains(MaterialDefinition.Part.GEAR)
                    && ingot != null
                    && nugget != null) {

                Item gear = getMaterialItem(
                        material,
                        MaterialDefinition.Part.GEAR
                );

                if (gear != null) {
                    ShapedRecipeBuilder.shaped(
                                    this.items,
                                    RecipeCategory.MISC,
                                    gear
                            )
                            .pattern(" I ")
                            .pattern("INI")
                            .pattern(" I ")
                            .define('I', ingot)
                            .define('N', nugget)
                            .unlockedBy("has_ingot", this.has(ingot))
                            .save(
                                    this.output,
                                    partRecipePath(material, "gear")
                            );
                }
            }

            // Plates: all hammer tiers.
            if (material.parts().contains(MaterialDefinition.Part.PLATE)
                    && ingot != null) {

                Item plate = getMaterialItem(
                        material,
                        MaterialDefinition.Part.PLATE
                );

                if (plate != null) {
                    for (HammerTier tier : hammerTiers) {
                        addPlateRecipe(material, tier.ingredient(), ingot, plate, tier.name());
                    }
                }
            }

            // Rods: all hammer tiers.
            if (material.parts().contains(MaterialDefinition.Part.ROD)
                    && nugget != null) {

                Item rod = getMaterialItem(
                        material,
                        MaterialDefinition.Part.ROD
                );

                if (rod != null) {
                    for (HammerTier tier : hammerTiers) {
                        addRodRecipe(material, tier.ingredient(), nugget, rod, tier.name());
                    }
                }
            }
        }
    }

    private void addPlateRecipe(
            MaterialDefinition material,
            Ingredient hammer,
            Item ingot,
            Item plate,
            String hammerName
    ) {
        ShapedRecipeBuilder.shaped(
                        this.items,
                        RecipeCategory.MISC,
                        plate
                )
                .pattern("AB ")
                .pattern("B  ")
                .pattern("   ")
                .define('A', hammer)
                .define('B', ingot)
                .unlockedBy("has_ingot", this.has(ingot))
                .save(
                        this.output,
                        partRecipePath(material, "plate_from_" + hammerName)
                );
    }

    private void addRodRecipe(
            MaterialDefinition material,
            Ingredient hammer,
            Item nugget,
            Item rod,
            String hammerName
    ) {
        ShapedRecipeBuilder.shaped(
                        this.items,
                        RecipeCategory.MISC,
                        rod
                )
                .pattern("AB ")
                .pattern(" B ")
                .pattern(" B ")
                .define('A', hammer)
                .define('B', nugget)
                .unlockedBy("has_nugget", this.has(nugget))
                .save(
                        this.output,
                        partRecipePath(material, "rod_from_" + hammerName)
                );
    }

    private String partRecipePath(
            MaterialDefinition material,
            String recipeName
    ) {
        return Abracadabra.MODID
                + ":crafting/parts/"
                + material.id()
                + "/"
                + recipeName;
    }

    private void addCookingRecipes(
            MaterialDefinition material,
            Item input,
            Item result,
            String recipeName
    ) {

        String recipeBase = Abracadabra.MODID
                + ":crafting/smelting/"
                + material.id()
                + "/";

        // Normal furnace: 200 ticks.
        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(input),
                        RecipeCategory.MISC,
                        CookingBookCategory.MISC,
                        result,
                        0.7F,
                        200
                )
                .unlockedBy("has_input", this.has(input))
                .save(
                        this.output,
                        recipeBase + recipeName + "_smelting"
                );

        // Blast furnace: 100 ticks.
        SimpleCookingRecipeBuilder.blasting(
                        Ingredient.of(input),
                        RecipeCategory.MISC,
                        CookingBookCategory.MISC,
                        result,
                        0.7F,
                        100
                )
                .unlockedBy("has_input", this.has(input))
                .save(
                        this.output,
                        recipeBase + recipeName + "_blasting"
                );
    }

    // --------------------------------------------------
    // ITEM LOOKUPS
    // --------------------------------------------------

    private Item getMaterialItem(
            MaterialDefinition material,
            MaterialDefinition.Part part
    ) {

        String id = material.id();

        if (material.vanilla()) {

            Item vanillaItem = switch (id) {

                case "copper" -> switch (part) {
                    case RAW -> Items.RAW_COPPER;
                    case INGOT -> Items.COPPER_INGOT;
                    default -> null;
                };

                case "iron" -> switch (part) {
                    case RAW -> Items.RAW_IRON;
                    case INGOT -> Items.IRON_INGOT;
                    default -> null;
                };

                case "gold" -> switch (part) {
                    case RAW -> Items.RAW_GOLD;
                    case INGOT -> Items.GOLD_INGOT;
                    default -> null;
                };

                case "diamond" -> switch (part) {
                    case GEM -> Items.DIAMOND;
                    default -> null;
                };

                case "netherite" -> switch (part) {
                    case INGOT -> Items.NETHERITE_INGOT;
                    default -> null;
                };

                default -> null;
            };

            if (vanillaItem != null) {
                return vanillaItem;
            }
        }

        String itemName = switch (part) {

            case RAW -> "raw_" + id;
            case GEM -> id;
            case DUST -> id + "_dust";
            case INGOT -> id + "_ingot";
            case NUGGET -> id + "_nugget";
            case GEAR -> id + "_gear";
            case PLATE -> id + "_plate";
            case ROD -> id + "_rod";

            default -> null;
        };

        if (itemName == null) {
            return null;
        }

        var deferredItem = ModItems.getMaterialItem(itemName);

        return deferredItem == null ? null : deferredItem.get();
    }

    private Item getMaterialBlockItem(
            MaterialDefinition material,
            MaterialDefinition.Part part
    ) {

        String blockName = switch (part) {

            case BLOCK -> material.id() + "_block";
            case RAW_BLOCK -> "raw_" + material.id() + "_block";

            default -> null;
        };

        if (blockName == null) {
            return null;
        }

        var deferredItem = ModBlocks.getMaterialBlockItem(blockName);

        return deferredItem == null ? null : deferredItem.get();
    }

    private Item getOreItem(
            MaterialDefinition material,
            MaterialDefinition.Part part
    ) {

        String id = material.id();

        if (material.vanilla()) {

            Block block = switch (id) {

                case "copper" -> switch (part) {
                    case STONE_ORE -> Blocks.COPPER_ORE;
                    case DEEPSLATE_ORE -> Blocks.DEEPSLATE_COPPER_ORE;
                    default -> null;
                };

                case "iron" -> switch (part) {
                    case STONE_ORE -> Blocks.IRON_ORE;
                    case DEEPSLATE_ORE -> Blocks.DEEPSLATE_IRON_ORE;
                    default -> null;
                };

                case "gold" -> switch (part) {
                    case STONE_ORE -> Blocks.GOLD_ORE;
                    case DEEPSLATE_ORE -> Blocks.DEEPSLATE_GOLD_ORE;
                    case NETHER_ORE -> Blocks.NETHER_GOLD_ORE;
                    default -> null;
                };

                case "diamond" -> switch (part) {
                    case STONE_ORE -> Blocks.DIAMOND_ORE;
                    case DEEPSLATE_ORE -> Blocks.DEEPSLATE_DIAMOND_ORE;
                    default -> null;
                };

                default -> null;
            };

            return block == null ? null : block.asItem();
        }

        String blockName = switch (part) {

            case STONE_ORE -> id + "_ore";
            case DEEPSLATE_ORE -> "deepslate_" + id + "_ore";
            case NETHER_ORE -> "nether_" + id + "_ore";
            case END_ORE -> "end_" + id + "_ore";
            case OTHER_ORE -> "other_" + id + "_ore";

            default -> null;
        };

        if (blockName == null) {
            return null;
        }

        var deferredItem = ModBlocks.getMaterialBlockItem(blockName);

        return deferredItem == null ? null : deferredItem.get();
    }

    // --------------------------------------------------
    // RECIPE HELPERS
    // --------------------------------------------------

    private boolean isOrePart(MaterialDefinition.Part part) {

        return switch (part) {
            case STONE_ORE,
                 DEEPSLATE_ORE,
                 NETHER_ORE,
                 END_ORE,
                 OTHER_ORE -> true;
            default -> false;
        };
    }

    private String getPartName(MaterialDefinition.Part part) {

        return switch (part) {
            case STONE_ORE -> "stone_ore";
            case DEEPSLATE_ORE -> "deepslate_ore";
            case NETHER_ORE -> "nether_ore";
            case END_ORE -> "end_ore";
            case OTHER_ORE -> "other_ore";
            default -> part.name().toLowerCase();
        };
    }

    private String recipePath(
            MaterialDefinition material,
            String hammerName,
            String inputName,
            String outputName
    ) {

        String group = material.category()
                .name()
                .toLowerCase();

        return Abracadabra.MODID
                + ":crafting/hammer/"
                + hammerName + "/"
                + group + "/"
                + material.id() + "/"
                + outputName + "_from_" + inputName;
    }

    private String conversionPath(
            MaterialDefinition material,
            String recipeName
    ) {

        return Abracadabra.MODID
                + ":crafting/materials/"
                + material.id()
                + "/"
                + recipeName;
    }
}
