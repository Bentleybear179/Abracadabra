package net.bentleybear.abracadabra.block;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Leaves with a fringe that hangs down while there is air below them. */
public class FringedLeavesBlock extends UntintedParticleLeavesBlock {

    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;

    public FringedLeavesBlock(float particleChance, ParticleOptions particle, Optional<AmbientLeavesBlockSoundPlayer> sounds, Properties properties) {
        super(particleChance, particle, sounds, properties);
        registerDefaultState(defaultBlockState().setValue(HANGING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HANGING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context).setValue(HANGING, context.getLevel().getBlockState(context.getClickedPos().below()).isAir());
    }

    /** Trees call this for all of their edges when they grow, so theirs are right too. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighborPos,
            BlockState neighbor, RandomSource random) {
        BlockState updated = super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
        return side == Direction.DOWN ? updated.setValue(HANGING, neighbor.isAir()) : updated;
    }
}
