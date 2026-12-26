package net.bentleybear.abracadabra.block;

import net.bentleybear.abracadabra.registry.ModCrystals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BuddingAmethystBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/** Grows time crystal buds on its sides, at the pace of budding amethyst. */
public class BuddingTimeCrystalBlock extends BuddingAmethystBlock {

    public BuddingTimeCrystalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(GROWTH_CHANCE) != 0) return;
        Direction side = Direction.getRandom(random);
        BlockPos at = pos.relative(side);
        BlockState old = level.getBlockState(at);
        Block grown = grown(old, side);
        if (grown == null) return;
        level.setBlockAndUpdate(at, grown.defaultBlockState()
                .setValue(AmethystClusterBlock.FACING, side)
                .setValue(AmethystClusterBlock.WATERLOGGED, old.getFluidState().isSourceOfType(Fluids.WATER)));
    }

    /** What a block next to it grows into, or null. */
    private static Block grown(BlockState old, Direction side) {
        if (canClusterGrowAtState(old)) return ModCrystals.GROWTH.getFirst().get();
        for (int i = 0; i < ModCrystals.GROWTH.size() - 1; i++) {
            if (old.is(ModCrystals.GROWTH.get(i).get()) && old.getValue(AmethystClusterBlock.FACING) == side) return ModCrystals.GROWTH.get(i + 1).get();
        }
        return null;
    }
}
