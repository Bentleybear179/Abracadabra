
package net.bentleybear.abracadabra.block;

import com.mojang.serialization.MapCodec;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class OtherHerbBlock extends VegetationBlock {

    private static final MapCodec<OtherHerbBlock> CODEC =
            BlockBehaviour.simpleCodec(OtherHerbBlock::new);

    private static final VoxelShape SHAPE =
            Block.column(12.0D, 0.0D, 13.0D);

    private static final TagKey<net.minecraft.world.level.block.Block>
            SUPPORTS_OTHER_VEGETATION = TagKey.create(
            Registries.BLOCK,
            Identifier.fromNamespaceAndPath(
                    Abracadabra.MODID,
                    "supports_other_vegetation"
            )
    );

    public OtherHerbBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<OtherHerbBlock> codec() {
        return CODEC;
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

    @Override
    protected boolean mayPlaceOn(
            BlockState state,
            BlockGetter level,
            BlockPos pos
    ) {
        var ancientDirt = ModBlocks.getMaterialBlock("ancient_dirt");
        var ancientGrass = ModBlocks.getMaterialBlock("ancient_grass");

        return (ancientDirt != null && state.is(ancientDirt.get()))
                || (ancientGrass != null && state.is(ancientGrass.get()))
                || state.is(SUPPORTS_OTHER_VEGETATION)
                || state.is(BlockTags.NYLIUM)
                || state.is(Blocks.SOUL_SOIL)
                || super.mayPlaceOn(state, level, pos);
    }
}
