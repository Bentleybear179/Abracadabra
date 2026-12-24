package net.bentleybear.abracadabra.data.worldgen;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModWoodFamilies;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.core.Holder;
import net.minecraft.data.worldgen.BlockStateProviders;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.SpruceFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.WeightedStateProvider;
import net.minecraft.world.level.levelgen.feature.trunkplacers.StraightTrunkPlacer;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.List;

/** Original tree configurations: broad ancient canopies and tall, compact soul trees. */
public final class ModWoodWorldgen {
    private ModWoodWorldgen() {}

    public static ResourceKey<Feature> configuredKey(String family) {
        return ResourceKey.create(Registries.FEATURE,
                Identifier.fromNamespaceAndPath(Abracadabra.MODID, "trees/" + family));
    }

    public static ResourceKey<PlacedFeature> placedKey(String family) {
        return ResourceKey.create(Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(Abracadabra.MODID, "trees/" + family));
    }

    public static void bootstrapConfigured(BootstrapContext<Feature> context) {
        Holder<BlockStateProvider> soil = context.lookup(Registries.BLOCK_STATE_PROVIDER).getOrThrow(BlockStateProviders.SOIL_BENEATH_TREE);
        for (String family : ModWoodFamilies.FAMILIES) {
            boolean soul = ModWoodFamilies.nether(family);
            var trunk = WeightedList.<BlockState>builder();
            if (ModWoodFamilies.singleLog(family)) {
                trunk.add(block(context, family + "_log").defaultBlockState(), 1);
            } else {
                trunk.add(block(context, family + "_log_0").defaultBlockState(), 6)
                        .add(block(context, family + "_log_1").defaultBlockState(), 2)
                        .add(block(context, family + "_log_2").defaultBlockState(), 1);
            }
            var foliage = WeightedList.<BlockState>builder()
                    .add(block(context, family + "_leaves").defaultBlockState(), 8)
                    .add(block(context, family + "_leaves_bottom").defaultBlockState(), 2);
            var foliagePlacer = soul
                    ? new SpruceFoliagePlacer(ConstantInt.of(2), ConstantInt.of(1), ConstantInt.of(4))
                    : new BlobFoliagePlacer(ConstantInt.of(3), ConstantInt.of(1), 4);

            var tree = new TreeFeature.Builder(
                    new WeightedStateProvider(trunk),
                    new StraightTrunkPlacer(soul ? 10 : 6, soul ? 3 : 2, 1),
                    new WeightedStateProvider(foliage),
                    foliagePlacer,
                    new TwoLayersFeatureSize(2, 0, soul ? 2 : 3),
                    soil
            ).ignoreVines().build();
            context.register(configuredKey(family), tree);
        }
    }

    public static void bootstrapPlaced(BootstrapContext<PlacedFeature> context) {
        var features = context.lookup(Registries.FEATURE);
        for (String family : ModWoodFamilies.FAMILIES) {
            var sapling = block(context, family + "_sapling");
            PlacementUtils.register(context, placedKey(family), features.getOrThrow(configuredKey(family)),
                    List.of(CountPlacement.of(10),
                            InSquarePlacement.spread(),
                            HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES),
                            BlockPredicateFilter.forPredicate(BlockPredicate.wouldSurvive(sapling)),
                            BiomeFilter.biome()));
        }
    }

    private static Block block(BootstrapContext<?> context, String name) {
        return context.lookup(Registries.BLOCK).getOrThrow(ResourceKey.create(Registries.BLOCK,
                Identifier.fromNamespaceAndPath(Abracadabra.MODID, name))).value();
    }
}
