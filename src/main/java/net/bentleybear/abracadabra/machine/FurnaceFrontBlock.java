package net.bentleybear.abracadabra.machine;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A Foundry or a Forger, which has a window and a fire that burns while it works. */
class FurnaceFrontBlock extends MachineBlock {

    static final BooleanProperty LIT = BlockStateProperties.LIT;

    FurnaceFrontBlock(MachineType type, Properties properties) {
        super(type, properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }
}
