
package net.bentleybear.abracadabra.data.worldgen;

import java.util.List;
import java.util.ArrayList;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.heightproviders.BiasedToBottomHeight;

public final class ModOtherPlacedFeatureProvider {

    private ModOtherPlacedFeatureProvider() {}

    // --------------------------------------------------
    // HEIGHT RANGE
    // --------------------------------------------------

    private static final int MIN_Y = -63;
    private static final int MAX_Y = 8;
    private static final int INNER = 48;

    // --------------------------------------------------
    // OTHER DIMENSION FEATURE KEYS
    // --------------------------------------------------

    public static final ResourceKey<PlacedFeature> OTHER_ORE_COAL =
            key("ore_coal");

    public static final ResourceKey<PlacedFeature> OTHER_ORE_COPPER =
            key("ore_copper");

    public static final ResourceKey<PlacedFeature> OTHER_ORE_IRON =
            key("ore_iron");

    public static final ResourceKey<PlacedFeature> OTHER_ORE_GOLD =
            key("ore_gold");

    public static final ResourceKey<PlacedFeature> OTHER_ORE_REDSTONE =
            key("ore_redstone");

    public static final ResourceKey<PlacedFeature> OTHER_ORE_LAPIS =
            key("ore_lapis");

    public static final ResourceKey<PlacedFeature> OTHER_ORE_DIAMOND =
            key("ore_diamond");

    public static final ResourceKey<PlacedFeature> OTHER_ORE_EMERALD =
            key("ore_emerald");

    public static final ResourceKey<PlacedFeature> OTHER_ALLTHEMODIUM =
            key("other_allthemodium");

    public static final ResourceKey<PlacedFeature> OTHER_VIBRANIUM =
            key("other_vibranium");

    // --------------------------------------------------
    // BOOTSTRAP
    // --------------------------------------------------

    public static void bootstrap(
            BootstrapContext<PlacedFeature> context
    ) {

        HolderGetter<ConfiguredFeature<?, ?>> features =
                context.lookup(Registries.CONFIGURED_FEATURE);

        // VANILLA ORES

        registerOtherOre(context, features,
                OTHER_ORE_COAL, "ore_coal", 20);

        registerOtherOre(context, features,
                OTHER_ORE_COPPER, "ore_copper", 16);

        registerOtherOre(context, features,
                OTHER_ORE_IRON, "ore_iron", 20);

        registerOtherOre(context, features,
                OTHER_ORE_GOLD, "ore_gold", 10);

        registerOtherOre(context, features,
                OTHER_ORE_REDSTONE, "ore_redstone", 12);

        registerOtherOre(context, features,
                OTHER_ORE_LAPIS, "ore_lapis", 6);

        registerOtherOre(context, features,
                OTHER_ORE_DIAMOND, "ore_diamond", 7);

        registerOtherOre(context, features,
                OTHER_ORE_EMERALD, "ore_emerald", 4);

        // OTHER ALLTHEMODIUM

        register(
                context,
                features,
                OTHER_ALLTHEMODIUM,
                ModConfiguredFeatureProvider.otherKey("other_allthemodium"),
                ore(10, otherRange())
        );

        // OTHER VIBRANIUM

        register(
                context,
                features,
                OTHER_VIBRANIUM,
                ModConfiguredFeatureProvider.otherKey("other_vibranium"),
                ore(10, otherRange())
        );

        for (MaterialDefinition material : Materials.ALL) {
            if (ModWorldgenKeys.hasOrePart(material, MaterialDefinition.Part.OTHER_ORE)) {
                String name = "ore_" + material.id();
                registerOtherOre(context, features, key(name), name, material.worldgen().veinsPerChunk());
            }
        }
    }

    // --------------------------------------------------
    // PUBLIC KEY
    // --------------------------------------------------

    public static ResourceKey<PlacedFeature> key(String name) {

        return ResourceKey.create(
                Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(
                        Abracadabra.MODID,
                        "other/" + name
                )
        );
    }

    // --------------------------------------------------
    // OTHER BIOME FEATURE LIST
    // --------------------------------------------------

    public static List<ResourceKey<PlacedFeature>> featureKeys() {

        List<ResourceKey<PlacedFeature>> keys = new ArrayList<>(List.of(
                OTHER_ORE_COAL,
                OTHER_ORE_COPPER,
                OTHER_ORE_IRON,
                OTHER_ORE_GOLD,
                OTHER_ORE_REDSTONE,
                OTHER_ORE_LAPIS,
                OTHER_ORE_DIAMOND,
                OTHER_ORE_EMERALD,
                OTHER_ALLTHEMODIUM,
                OTHER_VIBRANIUM
        ));
        for (MaterialDefinition material : Materials.ALL) {
            if (ModWorldgenKeys.hasOrePart(material, MaterialDefinition.Part.OTHER_ORE)) {
                keys.add(key("ore_" + material.id()));
            }
        }
        return keys;
    }

    // --------------------------------------------------
    // ORE REGISTRATION
    // --------------------------------------------------

    private static void registerOtherOre(
            BootstrapContext<PlacedFeature> context,
            HolderGetter<ConfiguredFeature<?, ?>> features,
            ResourceKey<PlacedFeature> placedKey,
            String configuredName,
            int count
    ) {

        register(
                context,
                features,
                placedKey,
                ModConfiguredFeatureProvider.otherKey(configuredName),
                ore(count, otherRange())
        );
    }

    // --------------------------------------------------
    // GENERAL REGISTRATION
    // --------------------------------------------------

    private static void register(
            BootstrapContext<PlacedFeature> context,
            HolderGetter<ConfiguredFeature<?, ?>> features,
            ResourceKey<PlacedFeature> placedKey,
            ResourceKey<ConfiguredFeature<?, ?>> configuredKey,
            List<PlacementModifier> modifiers
    ) {

        Holder<ConfiguredFeature<?, ?>> configured =
                features.getOrThrow(configuredKey);

        context.register(
                placedKey,
                new PlacedFeature(configured, modifiers)
        );
    }

    // --------------------------------------------------
    // ORE PLACEMENT
    // --------------------------------------------------

    private static List<PlacementModifier> ore(
            int count,
            PlacementModifier heightRange
    ) {

        return List.of(
                CountPlacement.of(count),
                InSquarePlacement.spread(),
                heightRange,
                BiomeFilter.biome()
        );
    }

    // --------------------------------------------------
    // HEIGHT RANGE
    // --------------------------------------------------

    private static PlacementModifier otherRange() {

        return HeightRangePlacement.of(
                BiasedToBottomHeight.of(
                        VerticalAnchor.absolute(MIN_Y),
                        VerticalAnchor.absolute(MAX_Y),
                        INNER
                )
        );
    }
}
