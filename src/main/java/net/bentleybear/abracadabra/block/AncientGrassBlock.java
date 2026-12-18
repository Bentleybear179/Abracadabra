
package net.bentleybear.abracadabra.block;

import java.util.Optional;

import com.mojang.serialization.MapCodec;

import net.bentleybear.abracadabra.data.worldgen.ModWorldgenKeys;
import net.bentleybear.abracadabra.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
public class AncientGrassBlock extends GrassBlock {

    private static final MapCodec<GrassBlock> CODEC =
            BlockBehaviour.simpleCodec(AncientGrassBlock::new);

    private static final int BONEMEAL_TRIES = 128;
    private static final int SPREAD_TRIES = 4;
    private static final int SPREAD_MIN_LIGHT = 9;

    public AncientGrassBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<GrassBlock> codec() {
        return CODEC;
    }

    @Override
    protected void randomTick(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            RandomSource random
    ) {

        // Convert to Ancient Dirt if covered.
        if (!level.getBlockState(pos.above()).isAir()) {

            var ancientDirt = ModBlocks.getMaterialBlock("ancient_dirt");

            if (ancientDirt != null) {
                level.setBlock(
                        pos,
                        ancientDirt.get().defaultBlockState(),
                        Block.UPDATE_NEIGHBORS
                );
            }

            return;
        }

        // Require sufficient light and loaded surrounding chunks.
        if (!level.isAreaLoaded(pos, 3)
                || level.getMaxLocalRawBrightness(pos.above()) < SPREAD_MIN_LIGHT) {
            return;
        }

        // Spread to nearby Ancient Dirt.
        var ancientDirt = ModBlocks.getMaterialBlock("ancient_dirt");

        if (ancientDirt == null) {
            return;
        }

        for (int attempt = 0; attempt < SPREAD_TRIES; attempt++) {

            BlockPos testPos = pos.offset(
                    random.nextInt(3) - 1,
                    random.nextInt(5) - 3,
                    random.nextInt(3) - 1
            );

            if (level.getBlockState(testPos).is(ancientDirt.get())
                    && level.getBlockState(testPos.above()).isAir()) {

                level.setBlockAndUpdate(
                        testPos,
                        this.defaultBlockState()
                );
            }
        }
    }

    @Override
    public void performBonemeal(
            ServerLevel level,
            RandomSource random,
            BlockPos pos,
            BlockState state
    ) {

        Optional<Holder.Reference<PlacedFeature>> feature =
                level.registryAccess()
                        .lookupOrThrow(Registries.PLACED_FEATURE)
                        .get(ModWorldgenKeys.ancientGrassBonemeal());

        if (feature.isEmpty()) {
            return;
        }

        tries:
        for (int attempt = 0; attempt < BONEMEAL_TRIES; attempt++) {

            BlockPos testPos = pos.above();

            for (int step = 0; step < attempt / 16; step++) {

                testPos = testPos.offset(
                        random.nextInt(3) - 1,
                        (random.nextInt(3) - 1) * random.nextInt(3) / 2,
                        random.nextInt(3) - 1
                );

                if (!level.getBlockState(testPos.below()).is(this)
                        || level.getBlockState(testPos)
                        .isCollisionShapeFullBlock(level, testPos)) {
                    continue tries;
                }
            }

            if (level.getBlockState(testPos).isAir()
                    && !level.isOutsideBuildHeight(testPos)) {

                feature.get().value().place(
                        level,
                        level.getChunkSource().getGenerator(),
                        random,
                        testPos
                );
            }
        }
    }
}
