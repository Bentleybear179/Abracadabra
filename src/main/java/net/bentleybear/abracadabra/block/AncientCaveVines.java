package net.bentleybear.abracadabra.block;

import java.util.function.ToIntFunction;

import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Shared behaviour for the Other's glowing cave vines, which grow soul berries. */
public final class AncientCaveVines {

    private AncientCaveVines() {
    }

    public static final VoxelShape SHAPE = Block.column(14.0, 0.0, 16.0);
    public static final BooleanProperty BERRIES = BlockStateProperties.BERRIES;

    /** Light level 14 while the vine carries berries. */
    public static ToIntFunction<BlockState> emission(int light) {
        return state -> state.getValue(BERRIES) ? light : 0;
    }

    public static boolean hasBerries(BlockState state) {
        return state.hasProperty(BERRIES) && state.getValue(BERRIES);
    }

    /** Picks the berries off a vine. */
    public static InteractionResult use(Entity entity, BlockState state, Level level, BlockPos pos) {
        if (!state.getValue(BERRIES)) {
            return InteractionResult.PASS;
        }
        Block.popResource(level, pos, new ItemStack(ModItems.SOUL_BERRIES.get()));
        float pitch = Mth.randomBetween(level.getRandom(), 0.8F, 1.2F);
        level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, pitch);
        BlockState picked = state.setValue(BERRIES, false);
        level.setBlock(pos, picked, 2);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(entity, picked));
        return InteractionResult.SUCCESS;
    }
}
