
package net.bentleybear.abracadabra.data.worldgen;

import java.util.ArrayList;
import java.util.List;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;

import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.heightproviders.BiasedToBottomHeight;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.EnvironmentScanPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.OffsetPlacement;
import net.minecraft.world.level.levelgen.placement.RarityFilter;

public final class ModMiningPlacedFeatureProvider {

    private ModMiningPlacedFeatureProvider() {}

    // --------------------------------------------------
    // HEIGHT RANGES
    // --------------------------------------------------

    private static final int OVERWORLD_MIN = 65;
    private static final int OVERWORLD_MAX = 247;
    private static final int OVERWORLD_INNER = 112;

    private static final int NETHER_MIN = 1;
    private static final int NETHER_MAX = 64;
    private static final int NETHER_INNER = 24;

    private static final int MATERIAL_MIN = -63;
    private static final int MATERIAL_MAX = 247;
    private static final int MATERIAL_INNER = 216;

    // --------------------------------------------------
    // MINING DIMENSION FEATURE KEYS
    // --------------------------------------------------

    public static final ResourceKey<PlacedFeature> ORE_COAL_LOWER =
            key("ore_coal_lower");

    public static final ResourceKey<PlacedFeature> ORE_COAL_UPPER =
            key("ore_coal_upper");

    public static final ResourceKey<PlacedFeature> ORE_COPPER =
            key("ore_copper");

    public static final ResourceKey<PlacedFeature> ORE_COPPER_LARGE =
            key("ore_copper_large");

    public static final ResourceKey<PlacedFeature> ORE_IRON_SMALL =
            key("ore_iron_small");

    public static final ResourceKey<PlacedFeature> ORE_IRON_MIDDLE =
            key("ore_iron_middle");

    public static final ResourceKey<PlacedFeature> ORE_IRON_UPPER =
            key("ore_iron_upper");

    public static final ResourceKey<PlacedFeature> ORE_GOLD =
            key("ore_gold");

    public static final ResourceKey<PlacedFeature> ORE_GOLD_EXTRA =
            key("ore_gold_extra");

    public static final ResourceKey<PlacedFeature> ORE_GOLD_LOWER =
            key("ore_gold_lower");

    public static final ResourceKey<PlacedFeature> ORE_GOLD_DELTAS =
            key("ore_gold_deltas");

    public static final ResourceKey<PlacedFeature> ORE_GOLD_NETHER =
            key("ore_gold_nether");

    public static final ResourceKey<PlacedFeature> ORE_REDSTONE =
            key("ore_redstone");

    public static final ResourceKey<PlacedFeature> ORE_REDSTONE_LOWER =
            key("ore_redstone_lower");

    public static final ResourceKey<PlacedFeature> ORE_LAPIS =
            key("ore_lapis");

    public static final ResourceKey<PlacedFeature> ORE_LAPIS_BURIED =
            key("ore_lapis_buried");

    public static final ResourceKey<PlacedFeature> ORE_DIAMOND =
            key("ore_diamond");

    public static final ResourceKey<PlacedFeature> ORE_DIAMOND_BURIED =
            key("ore_diamond_buried");

    public static final ResourceKey<PlacedFeature> ORE_DIAMOND_MEDIUM =
            key("ore_diamond_medium");

    public static final ResourceKey<PlacedFeature> ORE_DIAMOND_LARGE =
            key("ore_diamond_large");

    public static final ResourceKey<PlacedFeature> ORE_EMERALD =
            key("ore_emerald");

    public static final ResourceKey<PlacedFeature> ORE_QUARTZ_DELTAS =
            key("ore_quartz_deltas");

    public static final ResourceKey<PlacedFeature> ORE_QUARTZ_NETHER =
            key("ore_quartz_nether");

    public static final ResourceKey<PlacedFeature> ORE_GLOWSTONE =
            key("glowstone");

    public static final ResourceKey<PlacedFeature> ORE_DEBRIS_SMALL =
            key("ore_debris_small");

    public static final ResourceKey<PlacedFeature> ORE_ANCIENT_DEBRIS_LARGE =
            key("ore_ancient_debris_large");

    public static final ResourceKey<PlacedFeature> ALLTHEMODIUM_MINING =
            key("allthemodium_mining");

    public static final ResourceKey<PlacedFeature> VIBRANIUM_MINING =
            key("vibranium_mining");

    public static final ResourceKey<PlacedFeature> UNOBTAINIUM_MINING =
            key("unobtainium_mining");

    // --------------------------------------------------
    // SPECIAL DIMENSION FEATURE KEYS
    // --------------------------------------------------

    public static final ResourceKey<PlacedFeature> ALLTHEMODIUM =
            rootKey("allthemodium");

    public static final ResourceKey<PlacedFeature> VIBRANIUM =
            rootKey("vibranium");

    public static final ResourceKey<PlacedFeature> UNOBTAINIUM =
            rootKey("unobtainium");

    // --------------------------------------------------
    // BOOTSTRAP
    // --------------------------------------------------

    public static void bootstrap(
            BootstrapContext<PlacedFeature> context
    ) {

        HolderGetter<Feature> features =
                context.lookup(Registries.FEATURE);

        // COAL

        registerMining(context, features,
                ORE_COAL_LOWER, "ore_coal",
                ore(20, stoneRange()));

        registerMining(context, features,
                ORE_COAL_UPPER, "ore_coal",
                ore(30, stoneRange()));

        // COPPER

        registerMining(context, features,
                ORE_COPPER, "ore_copper_small",
                ore(16, stoneRange()));

        registerMining(context, features,
                ORE_COPPER_LARGE, "ore_copper_large",
                ore(16, stoneRange()));

        // IRON

        registerMining(context, features,
                ORE_IRON_SMALL, "ore_iron_small",
                ore(10, stoneRange()));

        registerMining(context, features,
                ORE_IRON_MIDDLE, "ore_iron",
                ore(10, stoneRange()));

        registerMining(context, features,
                ORE_IRON_UPPER, "ore_iron",
                ore(90, stoneRange()));

        // GOLD

        registerMining(context, features,
                ORE_GOLD, "ore_gold_buried",
                ore(4, stoneRange()));

        registerMining(context, features,
                ORE_GOLD_EXTRA, "ore_gold",
                ore(50, stoneRange()));

        registerMining(context, features,
                ORE_GOLD_LOWER, "ore_gold_buried",
                ore(
                        CountPlacement.of(UniformInt.of(0, 1)),
                        stoneRange()
                ));

        registerMining(context, features,
                ORE_GOLD_DELTAS, "ore_nether_gold",
                ore(20, netherRange()));

        registerMining(context, features,
                ORE_GOLD_NETHER, "ore_nether_gold",
                ore(10, netherRange()));

        // REDSTONE

        registerMining(context, features,
                ORE_REDSTONE, "ore_redstone",
                ore(4, stoneRange()));

        registerMining(context, features,
                ORE_REDSTONE_LOWER, "ore_redstone",
                ore(8, stoneRange()));

        // LAPIS

        registerMining(context, features,
                ORE_LAPIS, "ore_lapis",
                ore(2, stoneRange()));

        registerMining(context, features,
                ORE_LAPIS_BURIED, "ore_lapis_buried",
                ore(4, stoneRange()));

        // DIAMOND

        registerMining(context, features,
                ORE_DIAMOND, "ore_diamond_small",
                ore(7, stoneRange()));

        registerMining(context, features,
                ORE_DIAMOND_BURIED, "ore_diamond_buried",
                ore(4, stoneRange()));

        registerMining(context, features,
                ORE_DIAMOND_MEDIUM, "ore_diamond_medium",
                ore(2, stoneRange()));

        registerMining(context, features,
                ORE_DIAMOND_LARGE, "ore_diamond_large",
                rarityOre(9, stoneRange()));

        // EMERALD

        registerMining(context, features,
                ORE_EMERALD, "ore_emerald",
                ore(100, stoneRange()));

        // QUARTZ

        registerMining(context, features,
                ORE_QUARTZ_DELTAS, "ore_quartz",
                ore(32, netherRange()));

        registerMining(context, features,
                ORE_QUARTZ_NETHER, "ore_quartz",
                ore(16, netherRange()));

        // GLOWSTONE

        registerMining(context, features,
                ORE_GLOWSTONE, "glowstone",
                ore(8, netherRange()));

        // ANCIENT DEBRIS

        // Twice the small veins of the Nether, so it is a little more common here.
        registerMining(context, features,
                ORE_DEBRIS_SMALL,
                "ore_ancient_debris_small",
                ore(2, netherRange()));

        registerMining(context, features,
                ORE_ANCIENT_DEBRIS_LARGE,
                "ore_ancient_debris_large",
                List.of(
                        InSquarePlacement.spread(),
                        netherRange(),
                        BiomeFilter.biome()
                ));

        // ABRACADABRA MATERIALS

        for (MaterialDefinition material : Materials.ALL) {

            if (material.vanilla()
                    || material.worldgen() == null
                    || !ModWorldgenKeys.hasStandardOreTargets(material)) {
                continue;
            }

            registerMaterial(context, features, material);
        }

        // ALLTHEMODIUM - MINING DIMENSION

        registerMining(context, features,
                ALLTHEMODIUM_MINING, "allthemodium",
                ore(1, stoneRange()));

        // VIBRANIUM AND UNOBTAINIUM - MINING DIMENSION (netherrack and end stone layers)

        registerMining(context, features,
                VIBRANIUM_MINING, "vibranium",
                ore(1, netherRange()));

        registerMining(context, features,
                UNOBTAINIUM_MINING, "unobtainium",
                ore(1, endRange()));

        // ALLTHEMODIUM - OVERWORLD PLACEMENT

        register(
                context,
                features,
                ALLTHEMODIUM,
                ModConfiguredFeatureProvider.key("allthemodium"),
                List.of(
                        CountPlacement.of(10),
                        InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(
                                VerticalAnchor.aboveBottom(0),
                                VerticalAnchor.absolute(10)
                        ),
                        scan(Direction.UP, Direction.DOWN),
                        OffsetPlacement.vertical(ConstantInt.of(-1)),
                        BiomeFilter.biome()
                )
        );

        // VIBRANIUM - NETHER

        register(
                context,
                features,
                VIBRANIUM,
                ModConfiguredFeatureProvider.key("vibranium"),
                List.of(
                        CountPlacement.of(10),
                        InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(
                                VerticalAnchor.aboveBottom(64),
                                VerticalAnchor.absolute(127)
                        ),
                        scan(Direction.UP, Direction.DOWN),
                        OffsetPlacement.vertical(ConstantInt.of(-1)),
                        BiomeFilter.biome()
                )
        );

        // UNOBTAINIUM - END

        register(
                context,
                features,
                UNOBTAINIUM,
                ModConfiguredFeatureProvider.key("unobtainium"),
                List.of(
                        CountPlacement.of(3),
                        InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(
                                VerticalAnchor.aboveBottom(0),
                                VerticalAnchor.absolute(128)
                        ),
                        scan(Direction.DOWN, Direction.UP),
                        OffsetPlacement.vertical(ConstantInt.of(-1)),
                        BiomeFilter.biome()
                )
        );
    }

    // --------------------------------------------------
    // PUBLIC MINING FEATURE KEYS
    // --------------------------------------------------

    public static ResourceKey<PlacedFeature> key(String name) {

        return ResourceKey.create(
                Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(
                        Abracadabra.MODID,
                        "mining/" + name
                )
        );
    }

    private static ResourceKey<PlacedFeature> rootKey(String name) {

        return ResourceKey.create(
                Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(
                        Abracadabra.MODID,
                        name
                )
        );
    }

    // --------------------------------------------------
    // MINING BIOME FEATURE LIST
    // --------------------------------------------------

    public static List<ResourceKey<PlacedFeature>> miningFeatureKeys() {

        List<ResourceKey<PlacedFeature>> keys = new ArrayList<>(
                List.of(
                        ORE_COAL_LOWER,
                        ORE_COAL_UPPER,
                        ORE_COPPER,
                        ORE_COPPER_LARGE,
                        ORE_IRON_SMALL,
                        ORE_IRON_MIDDLE,
                        ORE_IRON_UPPER,
                        ORE_GOLD,
                        ORE_GOLD_EXTRA,
                        ORE_GOLD_LOWER,
                        ORE_GOLD_DELTAS,
                        ORE_GOLD_NETHER,
                        ORE_REDSTONE,
                        ORE_REDSTONE_LOWER,
                        ORE_LAPIS,
                        ORE_LAPIS_BURIED,
                        ORE_DIAMOND,
                        ORE_DIAMOND_BURIED,
                        ORE_DIAMOND_MEDIUM,
                        ORE_DIAMOND_LARGE,
                        ORE_EMERALD,
                        ORE_QUARTZ_DELTAS,
                        ORE_QUARTZ_NETHER,
                        ORE_GLOWSTONE,
                        ORE_DEBRIS_SMALL,
                        ORE_ANCIENT_DEBRIS_LARGE,
                        ALLTHEMODIUM_MINING,
                        VIBRANIUM_MINING,
                        UNOBTAINIUM_MINING
                )
        );

        for (MaterialDefinition material : Materials.ALL) {

            if (!material.vanilla()
                    && material.worldgen() != null
                    && ModWorldgenKeys.hasStandardOreTargets(material)) {

                keys.add(key("ore_" + material.id()));
            }
        }

        return keys;
    }

    // --------------------------------------------------
    // MATERIAL PLACEMENT
    // --------------------------------------------------

    private static void registerMaterial(
            BootstrapContext<PlacedFeature> context,
            HolderGetter<Feature> features,
            MaterialDefinition material
    ) {

        register(
                context,
                features,
                key("ore_" + material.id()),
                ModConfiguredFeatureProvider.key("ore_" + material.id()),
                ore(materialCount(material.id()), materialRange())
        );
    }

    private static int materialCount(String material) {

        return switch (material) {
            case "aluminum", "tin" -> 4;

            case "iridium" -> 4;

            case "lead", "nickel", "osmium", "silver" -> 3;

            case "platinum" -> 1;

            case "uranium" -> 2;

            case "zinc" -> 3;

            case "cinnabar", "fluorite", "peridot",
                 "ruby", "sapphire", "salt" -> 3;

            case "sulfur" -> 1;

            default -> 3;
        };
    }

    // --------------------------------------------------
    // MINING REGISTRATION
    // --------------------------------------------------

    private static void registerMining(
            BootstrapContext<PlacedFeature> context,
            HolderGetter<Feature> features,
            ResourceKey<PlacedFeature> placedKey,
            String configuredName,
            List<PlacementModifier> modifiers
    ) {

        register(
                context,
                features,
                placedKey,
                ModConfiguredFeatureProvider.key(configuredName),
                modifiers
        );
    }

    // --------------------------------------------------
    // COMMON REGISTRATION
    // --------------------------------------------------

    private static void register(
            BootstrapContext<PlacedFeature> context,
            HolderGetter<Feature> features,
            ResourceKey<PlacedFeature> placedKey,
            ResourceKey<Feature> configuredKey,
            List<PlacementModifier> modifiers
    ) {

        Holder<Feature> configured =
                features.getOrThrow(configuredKey);

        context.register(
                placedKey,
                new PlacedFeature(configured, modifiers)
        );
    }

    // --------------------------------------------------
    // ORE PLACEMENT HELPERS
    // --------------------------------------------------

    private static List<PlacementModifier> ore(
            int count,
            PlacementModifier heightRange
    ) {

        return ore(CountPlacement.of(count), heightRange);
    }

    private static List<PlacementModifier> ore(
            PlacementModifier count,
            PlacementModifier heightRange
    ) {

        return List.of(
                count,
                InSquarePlacement.spread(),
                heightRange,
                BiomeFilter.biome()
        );
    }

    private static List<PlacementModifier> rarityOre(
            int chance,
            PlacementModifier heightRange
    ) {

        return List.of(
                RarityFilter.onAverageOnceEvery(chance),
                InSquarePlacement.spread(),
                heightRange,
                BiomeFilter.biome()
        );
    }

    // --------------------------------------------------
    // HEIGHT RANGES
    // --------------------------------------------------

    private static PlacementModifier stoneRange() {

        return HeightRangePlacement.of(
                BiasedToBottomHeight.of(
                        VerticalAnchor.absolute(OVERWORLD_MIN),
                        VerticalAnchor.absolute(OVERWORLD_MAX),
                        OVERWORLD_INNER
                )
        );
    }

    /** The end stone layer, y -63 to 0. */
    private static PlacementModifier endRange() {

        return HeightRangePlacement.uniform(
                VerticalAnchor.absolute(-63),
                VerticalAnchor.absolute(0)
        );
    }

    private static PlacementModifier netherRange() {

        return HeightRangePlacement.of(
                BiasedToBottomHeight.of(
                        VerticalAnchor.absolute(NETHER_MIN),
                        VerticalAnchor.absolute(NETHER_MAX),
                        NETHER_INNER
                )
        );
    }

    private static PlacementModifier materialRange() {

        return HeightRangePlacement.of(
                BiasedToBottomHeight.of(
                        VerticalAnchor.absolute(MATERIAL_MIN),
                        VerticalAnchor.absolute(MATERIAL_MAX),
                        MATERIAL_INNER
                )
        );
    }

    // --------------------------------------------------
    // ENVIRONMENT SCANNING
    // --------------------------------------------------

    private static EnvironmentScanPlacement scan(
            Direction directionOfSearch,
            Direction sturdyFace
    ) {

        return EnvironmentScanPlacement.scanningFor(
                directionOfSearch,
                BlockPredicate.hasSturdyFace(sturdyFace),
                BlockPredicate.matchesBlocks(Blocks.AIR),
                12
        );
    }
}
