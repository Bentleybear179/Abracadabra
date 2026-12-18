package net.bentleybear.abracadabra.block;

import net.bentleybear.abracadabra.block.entity.ModBrushableBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Suspicious clay and soul sand: brush them to uncover loot, like suspicious sand. */
public class ModBrushableBlock extends BrushableBlock {

    public ModBrushableBlock(Block turnsInto, SoundEvent brushSound, SoundEvent brushCompletedSound,
                             BlockBehaviour.Properties properties) {
        super(turnsInto, brushSound, brushCompletedSound, properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ModBrushableBlockEntity(pos, state);
    }
}
