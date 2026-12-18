
package net.bentleybear.abracadabra.data.worldgen;

import net.minecraft.data.worldgen.BootstrapContext;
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

        // MINING DIMENSION BIOME
        context.register(
                ModBiomeModifierProvider.MINING_BIOME,
                createBiome()
        );

        // OTHER DIMENSION BIOME
        context.register(
                ModBiomeModifierProvider.OTHER_BIOME,
                createBiome()
        );
    }

    // --------------------------------------------------
    // BIOME CREATION
    // --------------------------------------------------

    private static Biome createBiome() {

        return new Biome.BiomeBuilder()

                .hasPrecipitation(false)

                .temperature(0.8F)

                .downfall(0.0F)

                .specialEffects(
                        new BiomeSpecialEffects.Builder()
                                .waterColor(0x3F76E4)
                                .build()
                )

                // Features are added through biome modifiers.
                // No carvers are configured here.
                .generationSettings(
                        BiomeGenerationSettings.EMPTY
                )

                .mobSpawnSettings(
                        MobSpawnSettings.EMPTY
                )

                .build();
    }
}
