
package net.bentleybear.abracadabra.data.worldgen;

import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;

public final class ModOtherBiomeProvider {

    private ModOtherBiomeProvider() {}

    // --------------------------------------------------
    // BOOTSTRAP
    // --------------------------------------------------

    public static void bootstrap(
            BootstrapContext<Biome> context
    ) {

        // Add mining features directly (flat chunk generation reads this list).
        var placedFeatures = context.lookup(Registries.PLACED_FEATURE);
        var miningGeneration = new BiomeGenerationSettings.PlainBuilder();
        for (var feature : ModMiningPlacedFeatureProvider.miningFeatureKeys()) {
            miningGeneration.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES,
                    placedFeatures.getOrThrow(feature));
        }
        context.register(
                ModBiomeModifierProvider.MINING_BIOME,
                createBiome(miningGeneration.build())
        );

        // OTHER DIMENSION BIOME
        context.register(
                ModBiomeModifierProvider.OTHER_BIOME,
                createBiome(BiomeGenerationSettings.EMPTY)
        );
    }

    // --------------------------------------------------
    // BIOME CREATION
    // --------------------------------------------------

    private static Biome createBiome(BiomeGenerationSettings generation) {

        return new Biome.BiomeBuilder()

                .hasPrecipitation(false)

                .temperature(0.8F)

                .downfall(0.0F)

                .specialEffects(
                        new BiomeSpecialEffects.Builder()
                                .waterColor(0x3F76E4)
                                .build()
                )

                // Mining uses direct features; Other still uses biome modifiers.
                .generationSettings(generation)

                .mobSpawnSettings(
                        MobSpawnSettings.EMPTY
                )

                .build();
    }
}
