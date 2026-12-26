package net.bentleybear.abracadabra.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.transfer.fluid.FluidUtil;

/** Picks up fluid source blocks into its tank. */
class FluidCollectorEntity extends MachineBlockEntity {

    FluidCollectorEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected boolean work(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof LiquidBlock && state.getFluidState().isSource() && allows(state.getFluidState().getType())
                && level.mayInteract(player(level), pos)
                && !FluidUtil.tryPickupFluid(tank, player(level), level, pos, null).isEmpty();
    }
}
