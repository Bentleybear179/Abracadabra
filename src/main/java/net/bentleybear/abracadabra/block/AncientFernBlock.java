
package net.bentleybear.abracadabra.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class AncientFernBlock extends VegetationBlock {

    private static final MapCodec<AncientFernBlock> CODEC =
            BlockBehaviour.simpleCodec(AncientFernBlock::new);

    private static final VoxelShape SHAPE =
            Block.column(12.0D, 0.0D, 13.0D);

    public AncientFernBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<AncientFernBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(ModBlocks.getMaterialBlock("ancient_dirt").get())
                || state.is(ModBlocks.getMaterialBlock("ancient_grass").get())
                || super.mayPlaceOn(state, level, pos);
    }

    @Override
    protected VoxelShape getShape(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CollisionContext context
    ) {
        return SHAPE;
    }
}
