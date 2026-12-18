
package net.bentleybear.abracadabra.data.worldgen;

import java.util.ArrayList;
import java.util.List;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;

import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public final class ModBiomeModifierProvider {

    private ModBiomeModifierProvider() {}

    // --------------------------------------------------
    // BIOME KEYS
    // --------------------------------------------------

    public static final ResourceKey<Biome> MINING_BIOME =
            biomeKey("mining");

    public static final ResourceKey<Biome> OTHER_BIOME =
            biomeKey("other");

    private static ResourceKey<Biome> biomeKey(String name) {
        return ResourceKey.create(
                Registries.BIOME,
                Identifier.fromNamespaceAndPath(
                        Abracadabra.MODID,
                        name
                )
        );
    }

    // --------------------------------------------------
    // BIOME MODIFIER KEYS
    // --------------------------------------------------

    private static ResourceKey<BiomeModifier> modifierKey(
            String name
    ) {
        return ResourceKey.create(
                NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                Identifier.fromNamespaceAndPath(
                        Abracadabra.MODID,
                        name
                )
        );
    }

    // --------------------------------------------------
    // BOOTSTRAP
    // --------------------------------------------------

    public static void bootstrap(
            BootstrapContext<BiomeModifier> context
    ) {

        HolderGetter<Biome> biomes =
                context.lookup(Registries.BIOME);

        HolderGetter<PlacedFeature> placedFeatures =
                context.lookup(Registries.PLACED_FEATURE);

        // ==================================================
        // MINING DIMENSION
        // ==================================================

        List<Holder<PlacedFeature>> miningFeatures =
                new ArrayList<>();

        for (ResourceKey<PlacedFeature> featureKey :
                ModMiningPlacedFeatureProvider.miningFeatureKeys()) {

            miningFeatures.add(
                    placedFeatures.getOrThrow(featureKey)
            );
        }

        context.register(
                modifierKey("add_mining_dimension_ores"),
                new BiomeModifiers.AddFeaturesBiomeModifier(
                        HolderSet.direct(
                                biomes.getOrThrow(MINING_BIOME)
                        ),
                        HolderSet.direct(miningFeatures),
                        GenerationStep.Decoration.UNDERGROUND_ORES
                )
        );

        // ==================================================
        // OTHER DIMENSION
        // ==================================================

        List<Holder<PlacedFeature>> otherFeatures =
                new ArrayList<>();

        for (ResourceKey<PlacedFeature> featureKey :
                ModOtherPlacedFeatureProvider.featureKeys()) {

            otherFeatures.add(
                    placedFeatures.getOrThrow(featureKey)
            );
        }

        context.register(
                modifierKey("add_other_dimension_ores"),
                new BiomeModifiers.AddFeaturesBiomeModifier(
                        HolderSet.direct(
                                biomes.getOrThrow(OTHER_BIOME)
                        ),
                        HolderSet.direct(otherFeatures),
                        GenerationStep.Decoration.UNDERGROUND_ORES
                )
        );

        // Original woodlands grow only in the Other, not in the vanilla biomes.
        context.register(modifierKey("add_other_trees"),
                new BiomeModifiers.AddFeaturesBiomeModifier(
                        HolderSet.direct(biomes.getOrThrow(OTHER_BIOME)),
                        HolderSet.direct(
                                placedFeatures.getOrThrow(ModWoodWorldgen.placedKey("ancient")),
                                placedFeatures.getOrThrow(ModWoodWorldgen.placedKey("soul"))),
                        GenerationStep.Decoration.VEGETAL_DECORATION));

        // ==================================================
        // ALLTHEMODIUM - OVERWORLD
        // ==================================================

        registerSingleFeature(
                context,
                modifierKey("add_allthemodium_ore"),
                biomes.getOrThrow(Tags.Biomes.IS_OVERWORLD),
                placedFeatures.getOrThrow(
                        ModMiningPlacedFeatureProvider.ALLTHEMODIUM
                )
        );

        // ==================================================
        // VIBRANIUM - NETHER
        // ==================================================

        registerSingleFeature(
                context,
                modifierKey("add_vibranium_ore"),
                biomes.getOrThrow(Tags.Biomes.IS_NETHER),
                placedFeatures.getOrThrow(
                        ModMiningPlacedFeatureProvider.VIBRANIUM
                )
        );

        // ==================================================
        // UNOBTAINIUM - END
        // ==================================================

        registerSingleFeature(
                context,
                modifierKey("add_unobtainium_ore"),
                biomes.getOrThrow(Tags.Biomes.IS_END),
                placedFeatures.getOrThrow(
                        ModMiningPlacedFeatureProvider.UNOBTAINIUM
                )
        );

        // ==================================================
        // ABRACADABRA MATERIALS
        // ==================================================

        for (MaterialDefinition material : Materials.ALL) {

            if (material.vanilla()
                    || material.worldgen() == null) {
                continue;
            }

            // OVERWORLD

            if (ModWorldgenKeys.hasOrePart(
                    material,
                    MaterialDefinition.Part.STONE_ORE
            ) || ModWorldgenKeys.hasOrePart(
                    material,
                    MaterialDefinition.Part.DEEPSLATE_ORE
            )) {

                registerSingleFeature(
                        context,
                        ModWorldgenKeys.overworldModifier(material),
                        biomes.getOrThrow(Tags.Biomes.IS_OVERWORLD),
                        placedFeatures.getOrThrow(
                                ModWorldgenKeys.overworldOre(material)
                        )
                );
            }

            // NETHER

            if (ModWorldgenKeys.hasOrePart(
                    material,
                    MaterialDefinition.Part.NETHER_ORE
            )) {

                registerSingleFeature(
                        context,
                        ModWorldgenKeys.netherModifier(material),
                        biomes.getOrThrow(Tags.Biomes.IS_NETHER),
                        placedFeatures.getOrThrow(
                                ModWorldgenKeys.netherOre(material)
                        )
                );
            }

            // END

            if (ModWorldgenKeys.hasOrePart(
                    material,
                    MaterialDefinition.Part.END_ORE
            )) {

                registerSingleFeature(
                        context,
                        ModWorldgenKeys.endModifier(material),
                        biomes.getOrThrow(Tags.Biomes.IS_END),
                        placedFeatures.getOrThrow(
                                ModWorldgenKeys.endOre(material)
                        )
                );
            }
        }
    }

    // --------------------------------------------------
    // SINGLE FEATURE REGISTRATION
    // --------------------------------------------------

    private static void registerSingleFeature(
            BootstrapContext<BiomeModifier> context,
            ResourceKey<BiomeModifier> modifierKey,
            HolderSet<Biome> biomes,
            Holder<PlacedFeature> placedFeature
    ) {

        context.register(
                modifierKey,
                new BiomeModifiers.AddFeaturesBiomeModifier(
                        biomes,
                        HolderSet.direct(placedFeature),
                        GenerationStep.Decoration.UNDERGROUND_ORES
                )
        );
    }
}
