package net.bentleybear.abracadabra.block;

import com.mojang.serialization.MapCodec;

import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Stem segment of an ancient cave vine. */
public class AncientCaveVinesBodyBlock extends GrowingPlantBodyBlock {

    public static final MapCodec<AncientCaveVinesBodyBlock> CODEC = simpleCodec(AncientCaveVinesBodyBlock::new);

    public AncientCaveVinesBodyBlock(BlockBehaviour.Properties properties) {
        super(properties
                        .noCollision()
                        .noOcclusion()
                        .lightLevel(AncientCaveVines.emission(14))
                        .instabreak()
                        .sound(SoundType.CAVE_VINES),
                Direction.DOWN, AncientCaveVines.SHAPE, false);
        this.registerDefaultState(this.stateDefinition.any().setValue(AncientCaveVines.BERRIES, false));
    }

    @Override
    protected MapCodec<? extends GrowingPlantBodyBlock> codec() {
        return CODEC;
    }

    @Override
    protected GrowingPlantHeadBlock getHeadBlock() {
        return (GrowingPlantHeadBlock) ModBlocks.ANCIENT_CAVE_VINES.get();
    }

    @Override
    protected BlockState updateHeadAfterConvertedFromBody(BlockState body, BlockState head) {
        return head.setValue(AncientCaveVines.BERRIES, body.getValue(AncientCaveVines.BERRIES));
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(ModItems.SOUL_BERRIES.get());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return AncientCaveVines.use(player, state, level, pos);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AncientCaveVines.BERRIES);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return !state.getValue(AncientCaveVines.BERRIES);
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(AncientCaveVines.BERRIES, true), 2);
    }
}
