
package net.bentleybear.abracadabra.data;

import net.bentleybear.abracadabra.data.worldgen.ModBiomeModifierProvider;
import net.bentleybear.abracadabra.data.worldgen.ModConfiguredFeatureProvider;
import net.bentleybear.abracadabra.data.worldgen.ModPlacedFeatureProvider;
import net.bentleybear.abracadabra.data.worldgen.ModOtherBiomeProvider;

import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;

import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModDataGenerators {

    private ModDataGenerators() {}

    public static final RegistrySetBuilder BUILDER =
            new RegistrySetBuilder()

                    .add(
                            Registries.BIOME,
                            ModOtherBiomeProvider::bootstrap
                    )

                    .add(
                            Registries.CONFIGURED_FEATURE,
                            ModConfiguredFeatureProvider::bootstrap
                    )

                    .add(
                            Registries.PLACED_FEATURE,
                            ModPlacedFeatureProvider::bootstrap
                    )

                    .add(
                            NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                            ModBiomeModifierProvider::bootstrap
                    );
}
