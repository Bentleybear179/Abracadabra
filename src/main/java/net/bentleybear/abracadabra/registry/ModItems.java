
package net.bentleybear.abracadabra.registry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.item.ReusableCraftingItem;
import net.bentleybear.abracadabra.item.ReusableHammerItem;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Tool;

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

    private static void registerMaterialItems() {

        for (MaterialDefinition material : Materials.ALL) {

            for (MaterialDefinition.Part part : material.parts()) {

                // Vanilla materials only register their dust items.
                if (material.vanilla()
                        && part != MaterialDefinition.Part.DUST) {
                    continue;
                }

                String itemName = getMaterialItemName(
                        material.id(),
                        part
                );

                if (itemName == null) {
                    continue;
                }

                DeferredItem<Item> item = ITEMS.registerItem(
                        itemName,
                        Item::new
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
     * Special material items
     *
     * These materials are not registered through Materials.ALL.
     */

    private static void registerSpecialMaterialItems() {

        registerSpecialRawItem("raw_allthemodium");
        registerSpecialRawItem("raw_vibranium");
        registerSpecialRawItem("raw_unobtainium");
    }

    private static void registerSpecialRawItem(String name) {

        DeferredItem<Item> item = ITEMS.registerItem(
                name,
                Item::new
        );

        MATERIAL_ITEMS.put(name, item);
    }

    /*
     * Custom dust items
     */

    private static DeferredItem<Item> registerDust(String name) {
        return ITEMS.registerItem(
                name,
                properties -> new Item(properties.stacksTo(64))
        );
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

    private static DeferredItem<Item> registerUpgradeTemplate(String name) {
        return ITEMS.registerItem(
                name,
                properties -> new ReusableCraftingItem(
                        properties.stacksTo(1)
                )
        );
    }

    public static final DeferredItem<Item> ALLTHEMODIUM_UPGRADE_SMITHING_TEMPLATE =
            registerUpgradeTemplate("allthemodium_upgrade_smithing_template");

    public static final DeferredItem<Item> NETHERITE_UPGRADE_SMITHING_TEMPLATE =
            registerUpgradeTemplate("netherite_upgrade_smithing_template");

    public static final DeferredItem<Item> UNOBTAINIUM_UPGRADE_SMITHING_TEMPLATE =
            registerUpgradeTemplate("unobtainium_upgrade_smithing_template");

    public static final DeferredItem<Item> VIBRANIUM_UPGRADE_SMITHING_TEMPLATE =
            registerUpgradeTemplate("vibranium_upgrade_smithing_template");

    /*
     * Ore hammer registration
     */

    private static DeferredItem<Item> registerHammer(
            String name,
            boolean advanced,
            boolean fireResistant
    ) {

        return ITEMS.registerItem(name, properties -> {

            if (advanced) {
                properties = properties
                        .stacksTo(1)
                        .enchantable(15)
                        .fireResistant();
            } else {
                properties = properties
                        .durability(2031)
                        .enchantable(15);

                if (fireResistant) {
                    properties = properties.fireResistant();
                }
            }

            final float miningSpeed = advanced ? 15.0F : 9.0F;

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
     * Standard ore hammers
     */

    public static final DeferredItem<Item> NETHERITE_ORE_HAMMER =
            registerHammer("netherite_ore_hammer", false, true);

    public static final DeferredItem<Item> DIAMOND_ORE_HAMMER =
            registerHammer("diamond_ore_hammer", false, false);

    public static final DeferredItem<Item> EMERALD_ORE_HAMMER =
            registerHammer("emerald_ore_hammer", false, false);

    public static final DeferredItem<Item> GOLD_ORE_HAMMER =
            registerHammer("gold_ore_hammer", false, false);

    public static final DeferredItem<Item> IRON_ORE_HAMMER =
            registerHammer("iron_ore_hammer", false, false);

    public static final DeferredItem<Item> COPPER_ORE_HAMMER =
            registerHammer("copper_ore_hammer", false, false);

    /*
     * Advanced ore hammers
     */

    public static final DeferredItem<Item> ALLTHEMODIUM_ORE_HAMMER =
            registerHammer("allthemodium_ore_hammer", true, true);

    public static final DeferredItem<Item> VIBRANIUM_ORE_HAMMER =
            registerHammer("vibranium_ore_hammer", true, true);

    public static final DeferredItem<Item> UNOBTAINIUM_ORE_HAMMER =
            registerHammer("unobtainium_ore_hammer", true, true);

    /*
     * Register all material items.
     */

    static {
        registerMaterialItems();
        registerSpecialMaterialItems();
    }
}
