package net.bentleybear.abracadabra.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/**
 * A molten fluid that never forms new sources (like lava in the Overworld). In 26.4 one
 * fluid covers both source and flowing states; {@link ModFluids.Definition} supplies the
 * per-fluid parts.
 */
public class ModFluid extends BaseFlowingFluid {

    private final int tickDelay;

    public ModFluid(Properties properties, ModFluids.Definition[] definition, int tickDelay) {
        super(properties, () -> (LiquidBlock) definition[0].block().get());
        this.tickDelay = tickDelay;
    }

    /** Whatever the fluid flows into is dropped as an item, like water does. */
    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        Block.dropResources(state, level, pos, blockEntity);
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return tickDelay;
    }

    /** Other fluids can't flow into it. */
    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
        return false;
    }
}
