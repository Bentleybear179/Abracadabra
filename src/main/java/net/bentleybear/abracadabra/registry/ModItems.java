
package net.bentleybear.abracadabra.registry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.entity.ModEntities;
import net.bentleybear.abracadabra.item.ModFoods;
import net.bentleybear.abracadabra.item.PermanentTemplateItem;
import net.bentleybear.abracadabra.item.ReusableHammerItem;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.equipment.trim.TrimMaterial;

import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(Abracadabra.MODID);

    /*
     * Material items
     */

    public static final Map<String, DeferredItem<Item>> MATERIAL_ITEMS =
            new LinkedHashMap<>();

    private static final Set<String> TRIM_MATERIALS = Set.of("allthemodium", "vibranium", "unobtainium");

    private static void registerMaterialItems() {

        for (MaterialDefinition material : Materials.ITEM_MATERIALS) {

            for (MaterialDefinition.Part part : material.parts()) {

                // Vanilla materials only register their dust, gear, plate and rod items.
                if (material.vanilla()
                        && part != MaterialDefinition.Part.DUST
                        && part != MaterialDefinition.Part.GEAR
                        && part != MaterialDefinition.Part.PLATE
                        && part != MaterialDefinition.Part.ROD) {
                    continue;
                }

                String itemName = getMaterialItemName(
                        material.id(),
                        part
                );

                if (itemName == null) {
                    continue;
                }

                // Allthemodium, vibranium and unobtainium ingots are armor trim materials
                // (data/abracadabra/trim_material).
                ResourceKey<TrimMaterial> trim = part == MaterialDefinition.Part.INGOT
                        && TRIM_MATERIALS.contains(material.id())
                        ? ResourceKey.create(Registries.TRIM_MATERIAL,
                                Identifier.fromNamespaceAndPath(Abracadabra.MODID, material.id()))
                        : null;

                DeferredItem<Item> item = ITEMS.registerItem(
                        itemName,
                        properties -> new Item(trim == null ? properties : properties.trimMaterial(trim))
                );

                MATERIAL_ITEMS.put(itemName, item);
            }
        }
    }

    private static String getMaterialItemName(
            String materialId,
            MaterialDefinition.Part part
    ) {

        return switch (part) {

            case RAW -> "raw_" + materialId;
            case GEM -> materialId;
            case DUST -> materialId + "_dust";
            case NUGGET -> materialId + "_nugget";
            case INGOT -> materialId + "_ingot";
            case GEAR -> materialId + "_gear";
            case PLATE -> materialId + "_plate";
            case ROD -> materialId + "_rod";

            case BLOCK,
                 RAW_BLOCK,
                 STONE_ORE,
                 DEEPSLATE_ORE,
                 NETHER_ORE,
                 END_ORE,
                 OTHER_ORE -> null;
        };
    }

    public static DeferredItem<Item> getMaterialItem(String name) {
        return MATERIAL_ITEMS.get(name);
    }

    /*
     * Custom dust items
     */

    private static DeferredItem<Item> registerDust(String name) {
        DeferredItem<Item> dust = ITEMS.registerItem(
                name,
                properties -> new Item(properties.stacksTo(64))
        );
        MATERIAL_ITEMS.put(name, dust);
        return dust;
    }

    public static final DeferredItem<Item> COAL_DUST =
            registerDust("coal_dust");

    public static final DeferredItem<Item> QUARTZ_DUST =
            registerDust("quartz_dust");

    public static final DeferredItem<Item> ENDER_PEARL_DUST =
            registerDust("ender_pearl_dust");

    /*
     * Smithing template ingredients
     */

    /** The texts of the netherite one are the game's. */
    private static DeferredItem<Item> registerUpgradeTemplate(String metal) {
        boolean vanilla = metal.equals("netherite");
        String texts = "item." + (vanilla ? "minecraft" : Abracadabra.MODID) + ".smithing_template." + metal + "_upgrade";
        return ITEMS.registerItem(metal + "_upgrade_smithing_template", properties -> new PermanentTemplateItem(texts, !vanilla, properties.stacksTo(1)));
    }

    public static final DeferredItem<Item> ALLTHEMODIUM_UPGRADE_SMITHING_TEMPLATE =
            registerUpgradeTemplate("allthemodium");

    public static final DeferredItem<Item> NETHERITE_UPGRADE_SMITHING_TEMPLATE =
            registerUpgradeTemplate("netherite");

    public static final DeferredItem<Item> UNOBTAINIUM_UPGRADE_SMITHING_TEMPLATE =
            registerUpgradeTemplate("unobtainium");

    public static final DeferredItem<Item> VIBRANIUM_UPGRADE_SMITHING_TEMPLATE =
            registerUpgradeTemplate("vibranium");

    /*
     * Ore hammer registration
     */

    /** A hammer with the durability and speed of a vanilla tool material. */
    private static DeferredItem<Item> registerHammer(String name, ToolMaterial material) {
        return registerHammer(name, material.durability(), material.speed(), material == ToolMaterial.NETHERITE);
    }

    /** {@code durability} 0 makes a hammer that never breaks. */
    private static DeferredItem<Item> registerHammer(
            String name,
            int durability,
            float miningSpeed,
            boolean fireResistant
    ) {

        final boolean advanced = durability == 0;

        return ITEMS.registerItem(name, properties -> {

            if (advanced) {
                properties = properties
                        .stacksTo(1)
                        .enchantable(15)
                        .fireResistant();
            } else {
                properties = properties
                        .durability(durability)
                        .enchantable(15);

                if (fireResistant) {
                    properties = properties.fireResistant();
                }
            }

            properties = properties.delayedComponent(
                    DataComponents.TOOL,
                    registries -> {

                        List<Tool.Rule> rules = new ArrayList<>();

                        rules.add(Tool.Rule.minesAndDrops(
                                registries.getOrThrow(
                                        BlockTags.MINEABLE_WITH_PICKAXE
                                ),
                                miningSpeed
                        ));

                        rules.add(Tool.Rule.minesAndDrops(
                                registries.getOrThrow(
                                        BlockTags.MINEABLE_WITH_AXE
                                ),
                                miningSpeed
                        ));

                        rules.add(Tool.Rule.minesAndDrops(
                                registries.getOrThrow(
                                        BlockTags.MINEABLE_WITH_SHOVEL
                                ),
                                miningSpeed
                        ));

                        if (advanced) {
                            rules.add(Tool.Rule.overrideSpeed(
                                    registries.getOrThrow(
                                            BlockTags.INCORRECT_FOR_DIAMOND_TOOL
                                    ),
                                    0.0F
                            ));
                        }

                        return new Tool(
                                rules,
                                1.0F,
                                1,
                                true
                        );
                    }
            );

            return new ReusableHammerItem(
                    properties,
                    !advanced
            );
        });
    }

    /*
     * Standard ore hammers. The metals and gems without a vanilla tool sit between iron and diamond.
     */

    public static final DeferredItem<Item> NETHERITE_ORE_HAMMER =
            registerHammer("netherite_ore_hammer", ToolMaterial.NETHERITE);

    public static final DeferredItem<Item> DIAMOND_ORE_HAMMER =
            registerHammer("diamond_ore_hammer", ToolMaterial.DIAMOND);

    public static final DeferredItem<Item> EMERALD_ORE_HAMMER =
            registerHammer("emerald_ore_hammer", 1200, 7.5F, false);

    public static final DeferredItem<Item> GOLD_ORE_HAMMER =
            registerHammer("gold_ore_hammer", ToolMaterial.GOLD);

    public static final DeferredItem<Item> IRON_ORE_HAMMER =
            registerHammer("iron_ore_hammer", ToolMaterial.IRON);

    public static final DeferredItem<Item> COPPER_ORE_HAMMER =
            registerHammer("copper_ore_hammer", ToolMaterial.COPPER);

    public static final DeferredItem<Item> BRONZE_ORE_HAMMER =
            registerHammer("bronze_ore_hammer", 375, 6.5F, false);

    public static final DeferredItem<Item> INVAR_ORE_HAMMER =
            registerHammer("invar_ore_hammer", 450, 7.0F, false);

    public static final DeferredItem<Item> PLATINUM_ORE_HAMMER =
            registerHammer("platinum_ore_hammer", 800, 7.25F, false);

    /*
     * Advanced ore hammers: unbreakable, and as fast as the pickaxe of the same metal.
     */

    public static final DeferredItem<Item> ALLTHEMODIUM_ORE_HAMMER =
            registerHammer("allthemodium_ore_hammer", 0, 15.0F, true);

    public static final DeferredItem<Item> VIBRANIUM_ORE_HAMMER =
            registerHammer("vibranium_ore_hammer", 0, 20.0F, true);

    public static final DeferredItem<Item> UNOBTAINIUM_ORE_HAMMER =
            registerHammer("unobtainium_ore_hammer", 0, 25.0F, true);

    /*
     * Alloy ingots and dusts. The matching storage blocks are registered in ModBlocks.
     */

    private static void registerAlloyItems(String alloy) {
        for (String part : List.of("ingot", "dust")) {
            String name = alloy + "_" + part;
            MATERIAL_ITEMS.put(name, ITEMS.registerItem(name, Item::new));
        }
    }

    /*
     * Foods
     */

    private static DeferredItem<Item> registerFood(
            String name,
            FoodProperties food,
            Consumable effects
    ) {
        return ITEMS.registerItem(
                name,
                properties -> new Item(properties.food(food, effects))
        );
    }

    public static final DeferredItem<Item> ALLTHEMODIUM_APPLE =
            registerFood("allthemodium_apple",
                    ModFoods.ALLTHEMODIUM_APPLE, ModFoods.ALLTHEMODIUM_APPLE_EFFECTS);

    public static final DeferredItem<Item> ALLTHEMODIUM_CARROT =
            registerFood("allthemodium_carrot",
                    ModFoods.ALLTHEMODIUM_CARROT, ModFoods.ALLTHEMODIUM_CARROT_EFFECTS);

    /** Soul berries are eaten like food and planted on ceilings like glow berries. */
    public static final DeferredItem<Item> SOUL_BERRIES = ITEMS.registerItem(
            "soul_berries",
            properties -> new BlockItem(ModBlocks.ANCIENT_CAVE_VINES.get(),
                    properties.food(ModFoods.SOUL_BERRIES, ModFoods.SOUL_BERRIES_EFFECTS)));

    /*
     * Mob drops
     */

    public static final DeferredItem<Item> PIGLICH_HEART =
            ITEMS.registerItem("piglich_heart", Item::new);

    public static final DeferredItem<Item> PIGLICH_SPAWN_EGG = ITEMS.registerItem(
            "piglich_spawn_egg",
            properties -> new SpawnEggItem(properties.spawns(ModEntities.PIGLICH.get())));

    /*
     * Register all material items.
     */

    static {
        registerMaterialItems();
        registerAlloyItems("unobtainium_allthemodium_alloy");
        registerAlloyItems("vibranium_allthemodium_alloy");
        registerAlloyItems("unobtainium_vibranium_alloy");
    }
}
