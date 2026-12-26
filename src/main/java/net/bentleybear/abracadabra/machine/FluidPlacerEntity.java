package net.bentleybear.abracadabra.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.transfer.fluid.FluidUtil;

/** Pours its tank out, a bucket at a time. */
class FluidPlacerEntity extends MachineBlockEntity {

    FluidPlacerEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected boolean work(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.canBeReplaced() && !state.getFluidState().isSource()
                && level.mayInteract(player(level), pos)
                && !FluidUtil.tryPlaceFluid(tank, player(level), level, pos, true, null).isEmpty();
    }
}
