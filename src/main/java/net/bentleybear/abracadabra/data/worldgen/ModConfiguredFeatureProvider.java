
package net.bentleybear.abracadabra.data.worldgen;

import java.util.ArrayList;
import java.util.List;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;

import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;

public final class ModConfiguredFeatureProvider {

    private ModConfiguredFeatureProvider() {}

    public static void bootstrap(
            BootstrapContext<ConfiguredFeature<?, ?>> context
    ) {
        ModWoodWorldgen.bootstrapConfigured(context);


        // VANILLA OVERWORLD ORES

        registerOverworldOre(context, "ore_coal",
                Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE, 17, 0.0F);

        registerOverworldOre(context, "ore_copper_small",
                Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE, 10, 0.0F);

        registerOverworldOre(context, "ore_copper_large",
                Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE, 20, 0.0F);

        registerOverworldOre(context, "ore_iron_small",
                Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, 4, 0.0F);

        registerOverworldOre(context, "ore_iron",
                Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, 9, 0.0F);

        registerOverworldOre(context, "ore_gold",
                Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, 9, 0.0F);

        registerOverworldOre(context, "ore_gold_buried",
                Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, 9, 0.5F);

        registerOverworldOre(context, "ore_redstone",
                Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, 8, 0.0F);

        registerOverworldOre(context, "ore_lapis",
                Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE, 7, 0.0F);

        registerOverworldOre(context, "ore_lapis_buried",
                Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE, 7, 1.0F);

        registerOverworldOre(context, "ore_diamond_small",
                Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, 4, 0.5F);

        registerOverworldOre(context, "ore_diamond_buried",
                Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, 8, 1.0F);

        registerOverworldOre(context, "ore_diamond_medium",
                Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, 8, 0.5F);

        registerOverworldOre(context, "ore_diamond_large",
                Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, 12, 0.7F);

        registerOverworldOre(context, "ore_emerald",
                Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE, 3, 0.0F);

        // VANILLA NETHER ORES

        registerNetherOre(context, "ore_nether_gold",
                Blocks.NETHER_GOLD_ORE, 10, 0.0F);

        registerNetherOre(context, "ore_quartz",
                Blocks.NETHER_QUARTZ_ORE, 14, 0.0F);

        registerNetherOre(context, "glowstone",
                Blocks.GLOWSTONE, 8, 0.0F);

        // ANCIENT DEBRIS

        registerAncientDebris(context, "ore_ancient_debris_small", 2);
        registerAncientDebris(context, "ore_ancient_debris_large", 3);

        // ABRACADABRA MATERIALS

        for (MaterialDefinition material : Materials.ALL) {

            if (material.vanilla() || material.worldgen() == null) {
                continue;
            }

            registerMaterialOre(context, material);
        }

        // ALLTHEMODIUM

        registerOverworldOre(
                context,
                "allthemodium",
                getBlock(context, "allthemodium_ore"),
                getBlock(context, "deepslate_allthemodium_ore"),
                4,
                0.0F
        );

        // VIBRANIUM

        registerNetherOre(
                context,
                "vibranium",
                getBlock(context, "vibranium_ore"),
                4,
                0.0F
        );

        // UNOBTAINIUM

        registerSingleBlockOre(
                context,
                key("unobtainium"),
                Blocks.END_STONE,
                getBlock(context, "unobtainium_ore"),
                4,
                0.0F
        );

        // OTHER DIMENSION VANILLA ORES

        Block ancientStone = getBlock(context, "ancient_stone");

        registerOtherVanillaOre(context, "ore_coal",
                ancientStone, Blocks.COAL_ORE, 17);

        registerOtherVanillaOre(context, "ore_copper",
                ancientStone, Blocks.COPPER_ORE, 20);

        registerOtherVanillaOre(context, "ore_iron",
                ancientStone, Blocks.IRON_ORE, 9);

        registerOtherVanillaOre(context, "ore_gold",
                ancientStone, Blocks.GOLD_ORE, 9);

        registerOtherVanillaOre(context, "ore_redstone",
                ancientStone, Blocks.REDSTONE_ORE, 8);

        registerOtherVanillaOre(context, "ore_lapis",
                ancientStone, Blocks.LAPIS_ORE, 7);

        registerOtherVanillaOre(context, "ore_diamond",
                ancientStone, Blocks.DIAMOND_ORE, 8);

        registerOtherVanillaOre(context, "ore_emerald",
                ancientStone, Blocks.EMERALD_ORE, 3);

        // Register every ordinary Other ore against this dimension's ancient stone.
        for (MaterialDefinition material : Materials.ALL) {
            if (ModWorldgenKeys.hasOrePart(material, MaterialDefinition.Part.OTHER_ORE)) {
                registerOtherDimensionOre(context, "ore_" + material.id(), ancientStone,
                        getBlock(context, "other_" + material.id() + "_ore"), material.worldgen().veinSize());
            }
        }

        // OTHER DIMENSION SPECIAL ORES

        registerOtherDimensionOre(
                context,
                "other_allthemodium",
                ancientStone,
                getBlock(context, "other_allthemodium_ore"),
                4
        );

        registerOtherDimensionOre(
                context,
                "other_vibranium",
                ancientStone,
                getBlock(context, "other_vibranium_ore"),
                4
        );
    }

    // --------------------------------------------------
    // CONFIGURED FEATURE KEYS
    // --------------------------------------------------

    public static ResourceKey<ConfiguredFeature<?, ?>> key(String name) {
        return ResourceKey.create(
                Registries.CONFIGURED_FEATURE,
                Identifier.fromNamespaceAndPath(
                        Abracadabra.MODID,
                        "mining/" + name
                )
        );
    }

    public static ResourceKey<ConfiguredFeature<?, ?>> otherKey(String name) {
        return ResourceKey.create(
                Registries.CONFIGURED_FEATURE,
                Identifier.fromNamespaceAndPath(
                        Abracadabra.MODID,
                        "other/" + name
                )
        );
    }

    // --------------------------------------------------
    // OVERWORLD ORES
    // --------------------------------------------------

    private static void registerOverworldOre(
            BootstrapContext<ConfiguredFeature<?, ?>> context,
            String name,
            Block stoneOre,
            Block deepslateOre,
            int size,
            float discardChance
    ) {

        List<OreConfiguration.TargetBlockState> targets = List.of(

                OreConfiguration.target(
                        new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES),
                        stoneOre.defaultBlockState()
                ),

                OreConfiguration.target(
                        new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES),
                        deepslateOre.defaultBlockState()
                )
        );

        registerOre(context, key(name), targets, size, discardChance);
    }

    // --------------------------------------------------
    // NETHER ORES
    // --------------------------------------------------

    private static void registerNetherOre(
            BootstrapContext<ConfiguredFeature<?, ?>> context,
            String name,
            Block ore,
            int size,
            float discardChance
    ) {

        registerSingleBlockOre(
                context,
                key(name),
                Blocks.NETHERRACK,
                ore,
                size,
                discardChance
        );
    }

    // --------------------------------------------------
    // OTHER DIMENSION VANILLA ORES
    // --------------------------------------------------

    private static void registerOtherVanillaOre(
            BootstrapContext<ConfiguredFeature<?, ?>> context,
            String name,
            Block replacement,
            Block ore,
            int size
    ) {

        registerSingleBlockOre(
                context,
                otherKey(name),
                replacement,
                ore,
                size,
                0.0F
        );
    }

    // --------------------------------------------------
    // SINGLE BLOCK ORE
    // --------------------------------------------------

    private static void registerSingleBlockOre(
            BootstrapContext<ConfiguredFeature<?, ?>> context,
            ResourceKey<ConfiguredFeature<?, ?>> featureKey,
            Block replacement,
            Block ore,
            int size,
            float discardChance
    ) {

        List<OreConfiguration.TargetBlockState> targets = List.of(
                OreConfiguration.target(
                        new BlockMatchTest(replacement),
                        ore.defaultBlockState()
                )
        );

        registerOre(context, featureKey, targets, size, discardChance);
    }

    // --------------------------------------------------
    // ANCIENT DEBRIS
    // --------------------------------------------------

    private static void registerAncientDebris(
            BootstrapContext<ConfiguredFeature<?, ?>> context,
            String name,
            int size
    ) {

        List<OreConfiguration.TargetBlockState> targets = List.of(
                OreConfiguration.target(
                        new TagMatchTest(BlockTags.BASE_STONE_NETHER),
                        Blocks.ANCIENT_DEBRIS.defaultBlockState()
                )
        );

        FeatureUtils.register(
                context,
                key(name),
                Feature.SCATTERED_ORE,
                new OreConfiguration(targets, size, 1.0F)
        );
    }

    // --------------------------------------------------
    // ABRACADABRA MATERIAL ORES
    // --------------------------------------------------

    private static void registerMaterialOre(
            BootstrapContext<ConfiguredFeature<?, ?>> context,
            MaterialDefinition material
    ) {

        List<OreConfiguration.TargetBlockState> targets = new ArrayList<>();

        if (ModWorldgenKeys.hasOrePart(
                material,
                MaterialDefinition.Part.STONE_ORE
        )) {
            targets.add(OreConfiguration.target(
                    new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES),
                    getBlock(
                            context,
                            ModWorldgenKeys.oreBlockName(
                                    material,
                                    MaterialDefinition.Part.STONE_ORE
                            )
                    ).defaultBlockState()
            ));
        }

        if (ModWorldgenKeys.hasOrePart(
                material,
                MaterialDefinition.Part.DEEPSLATE_ORE
        )) {
            targets.add(OreConfiguration.target(
                    new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES),
                    getBlock(
                            context,
                            ModWorldgenKeys.oreBlockName(
                                    material,
                                    MaterialDefinition.Part.DEEPSLATE_ORE
                            )
                    ).defaultBlockState()
            ));
        }

        if (ModWorldgenKeys.hasOrePart(
                material,
                MaterialDefinition.Part.NETHER_ORE
        )) {
            targets.add(OreConfiguration.target(
                    new BlockMatchTest(Blocks.NETHERRACK),
                    getBlock(
                            context,
                            ModWorldgenKeys.oreBlockName(
                                    material,
                                    MaterialDefinition.Part.NETHER_ORE
                            )
                    ).defaultBlockState()
            ));
        }

        if (ModWorldgenKeys.hasOrePart(
                material,
                MaterialDefinition.Part.END_ORE
        )) {
            targets.add(OreConfiguration.target(
                    new BlockMatchTest(Blocks.END_STONE),
                    getBlock(
                            context,
                            ModWorldgenKeys.oreBlockName(
                                    material,
                                    MaterialDefinition.Part.END_ORE
                            )
                    ).defaultBlockState()
            ));
        }

        if (targets.isEmpty()) {
            return;
        }

        FeatureUtils.register(
                context,
                key("ore_" + material.id()),
                Feature.ORE,
                new OreConfiguration(
                        targets,
                        materialVeinSize(material.id()),
                        0.0F
                )
        );
    }

    private static int materialVeinSize(String material) {

        return switch (material) {
            case "iridium" -> 10;

            case "peridot", "ruby", "sapphire" -> 7;

            case "cinnabar", "fluorite", "salt" -> 27;

            case "sulfur" -> 17;

            default -> 24;
        };
    }

    // --------------------------------------------------
    // OTHER DIMENSION SPECIAL ORES
    // --------------------------------------------------

    private static void registerOtherDimensionOre(
            BootstrapContext<ConfiguredFeature<?, ?>> context,
            String name,
            Block replacement,
            Block ore,
            int size
    ) {

        registerSingleBlockOre(
                context,
                otherKey(name),
                replacement,
                ore,
                size,
                0.0F
        );
    }

    // --------------------------------------------------
    // COMMON ORE REGISTRATION
    // --------------------------------------------------

    private static void registerOre(
            BootstrapContext<ConfiguredFeature<?, ?>> context,
            ResourceKey<ConfiguredFeature<?, ?>> featureKey,
            List<OreConfiguration.TargetBlockState> targets,
            int size,
            float discardChance
    ) {

        FeatureUtils.register(
                context,
                featureKey,
                Feature.ORE,
                new OreConfiguration(targets, size, discardChance)
        );
    }

    // --------------------------------------------------
    // BLOCK LOOKUP
    // --------------------------------------------------

    private static Block getBlock(
            BootstrapContext<ConfiguredFeature<?, ?>> context,
            String name
    ) {

        return context.lookup(Registries.BLOCK)
                .getOrThrow(
                        ResourceKey.create(
                                Registries.BLOCK,
                                Identifier.fromNamespaceAndPath(
                                        Abracadabra.MODID,
                                        name
                                )
                        )
                )
                .value();
    }
}
