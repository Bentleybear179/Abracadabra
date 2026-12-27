
package net.bentleybear.abracadabra.data.worldgen;

import java.util.List;

import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

public final class ModPlacedFeatureProvider {

    private ModPlacedFeatureProvider() {}

    public static void bootstrap(
            BootstrapContext<PlacedFeature> context
    ) {
        ModWoodWorldgen.bootstrapPlaced(context);


        // Mining dimension features
        ModMiningPlacedFeatureProvider.bootstrap(context);

        // Other dimension features
        ModOtherPlacedFeatureProvider.bootstrap(context);

        HolderGetter<Feature> features =
                context.lookup(Registries.FEATURE);

        for (MaterialDefinition material : Materials.ALL) {
            if (material.vanilla() || material.worldgen() == null) {
                continue;
            }

            MaterialDefinition.WorldgenSettings worldgen = material.worldgen();

            if (ModWorldgenKeys.hasOrePart(
                    material,
                    MaterialDefinition.Part.STONE_ORE
            ) || ModWorldgenKeys.hasOrePart(
                    material,
                    MaterialDefinition.Part.DEEPSLATE_ORE
            )) {
                registerDimensionFeature(
                        context,
                        features,
                        ModWorldgenKeys.overworldOre(material),
                        ModWorldgenKeys.overworldConfiguredOre(material),
                        worldgen
                );
            }

            if (ModWorldgenKeys.hasOrePart(
                    material,
                    MaterialDefinition.Part.NETHER_ORE
            )) {
                registerDimensionFeature(
                        context,
                        features,
                        ModWorldgenKeys.netherOre(material),
                        ModWorldgenKeys.configuredOre(material),
                        worldgen
                );
            }

            if (ModWorldgenKeys.hasOrePart(
                    material,
                    MaterialDefinition.Part.END_ORE
            )) {
                registerDimensionFeature(
                        context,
                        features,
                        ModWorldgenKeys.endOre(material),
                        ModWorldgenKeys.configuredOre(material),
                        worldgen
                );
            }
        }
    }

    // --------------------------------------------------
    // MATERIAL PLACED FEATURE REGISTRATION
    // --------------------------------------------------

    private static void registerDimensionFeature(
            BootstrapContext<PlacedFeature> context,
            HolderGetter<Feature> features,
            ResourceKey<PlacedFeature> placedKey,
            ResourceKey<Feature> feature,
            MaterialDefinition.WorldgenSettings worldgen
    ) {

        PlacementUtils.register(
                context,
                placedKey,
                features.getOrThrow(feature),
                List.of(
                        CountPlacement.of(worldgen.veinsPerChunk()),
                        InSquarePlacement.spread(),
                        HeightRangePlacement.triangle(
                                VerticalAnchor.absolute(worldgen.minY()),
                                VerticalAnchor.absolute(worldgen.maxY())
                        ),
                        BiomeFilter.biome()
                )
        );
    }
}
