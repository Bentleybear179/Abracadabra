
package net.bentleybear.abracadabra.data.worldgen;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.registry.ModBlocks;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModWorldgenKeys {

    private ModWorldgenKeys() {}

    // --------------------------------------------------
    // CONFIGURED ORE
    // --------------------------------------------------

    public static ResourceKey<ConfiguredFeature<?, ?>> configuredOre(
            MaterialDefinition material
    ) {

        return ModConfiguredFeatureProvider.key(
                "ore_" + material.id()
        );
    }

    // --------------------------------------------------
    // PLACED ORE FEATURES
    // --------------------------------------------------

    public static ResourceKey<PlacedFeature> overworldOre(
            MaterialDefinition material
    ) {

        return placedOre(material, "overworld");
    }

    public static ResourceKey<PlacedFeature> netherOre(
            MaterialDefinition material
    ) {

        return placedOre(material, "nether");
    }

    public static ResourceKey<PlacedFeature> endOre(
            MaterialDefinition material
    ) {

        return placedOre(material, "end");
    }

    private static ResourceKey<PlacedFeature> placedOre(
            MaterialDefinition material,
            String dimension
    ) {

        return ResourceKey.create(
                Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(
                        Abracadabra.MODID,
                        "ores/" + material.id() + "/" + dimension
                )
        );
    }

    // --------------------------------------------------
    // BIOME MODIFIERS
    // --------------------------------------------------

    public static ResourceKey<BiomeModifier> overworldModifier(
            MaterialDefinition material
    ) {

        return biomeModifier(material, "overworld");
    }

    public static ResourceKey<BiomeModifier> netherModifier(
            MaterialDefinition material
    ) {

        return biomeModifier(material, "nether");
    }

    public static ResourceKey<BiomeModifier> endModifier(
            MaterialDefinition material
    ) {

        return biomeModifier(material, "end");
    }

    private static ResourceKey<BiomeModifier> biomeModifier(
            MaterialDefinition material,
            String dimension
    ) {

        return ResourceKey.create(
                NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                Identifier.fromNamespaceAndPath(
                        Abracadabra.MODID,
                        "ores/" + material.id() + "/" + dimension
                )
        );
    }

    // --------------------------------------------------
    // ORE BLOCK NAMES
    // --------------------------------------------------

    public static String oreBlockName(
            MaterialDefinition material,
            MaterialDefinition.Part part
    ) {

        String id = material.id();

        return switch (part) {

            case STONE_ORE -> id + "_ore";

            case DEEPSLATE_ORE -> "deepslate_" + id + "_ore";

            case NETHER_ORE -> "nether_" + id + "_ore";

            case END_ORE -> "end_" + id + "_ore";

            case OTHER_ORE -> "other_" + id + "_ore";

            default -> throw new IllegalArgumentException(
                    "Not an ore part: " + part
            );
        };
    }

    // --------------------------------------------------
    // ORE EXISTENCE CHECKS
    // --------------------------------------------------

    public static boolean hasOrePart(
            MaterialDefinition material,
            MaterialDefinition.Part part
    ) {

        if (material.vanilla()
                || material.worldgen() == null
                || !material.parts().contains(part)) {

            return false;
        }

        String blockName = oreBlockName(material, part);

        return ModBlocks.getMaterialBlock(blockName) != null;
    }

    // --------------------------------------------------
    // STANDARD ORE TARGET CHECK
    // --------------------------------------------------

    public static boolean hasStandardOreTargets(
            MaterialDefinition material
    ) {

        return hasOrePart(
                material,
                MaterialDefinition.Part.STONE_ORE
        ) || hasOrePart(
                material,
                MaterialDefinition.Part.DEEPSLATE_ORE
        ) || hasOrePart(
                material,
                MaterialDefinition.Part.NETHER_ORE
        ) || hasOrePart(
                material,
                MaterialDefinition.Part.END_ORE
        );
    }

// --------------------------------------------------
// ANCIENT GRASS BONEMEAL FEATURE
// --------------------------------------------------

    public static ResourceKey<PlacedFeature> ancientGrassBonemeal() {

        return ResourceKey.create(
                Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(
                        Abracadabra.MODID,
                        "ancient_grass_bonemeal"
                )
        );
    }
}
