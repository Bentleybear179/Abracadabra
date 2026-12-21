package net.bentleybear.abracadabra.block;

import net.bentleybear.abracadabra.block.entity.ModBrushableBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Suspicious clay and soul sand: brush them to uncover loot, like suspicious sand.
 * Unlike suspicious sand they never fall, because clay and soul sand don't, so the
 * ones placed in ancient city and bastion walls and ceilings stay put.
 */
public class ModBrushableBlock extends BrushableBlock {

    public ModBrushableBlock(Block turnsInto, SoundEvent brushSound, SoundEvent brushCompletedSound,
                             BlockBehaviour.Properties properties) {
        super(turnsInto, brushSound, brushCompletedSound, properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ModBrushableBlockEntity(pos, state);
    }

    /** Only resets a half-brushed block; vanilla would also make it fall here. */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BrushableBlockEntity brushable) {
            brushable.checkReset(level);
        }
    }

    /** No falling-dust particles, since the block never falls. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    }
}
