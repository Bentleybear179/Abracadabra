
package net.bentleybear.abracadabra.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;

public class ProtectedOtherBlock extends Block {

    public ProtectedOtherBlock(Properties properties) {
        super(
                properties
                        .requiresCorrectToolForDrops()
                        .isRedstoneConductor((state, level, pos) -> false)
                        .sound(BlockSoundSets.ANCIENT_DEBRIS)
                        .strength(-1.0F, 1500.0F)
        );
    }

    @Override
    public boolean canEntityDestroy(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            Entity entity
    ) {
        return OtherProtection.canEntityDestroy(
                pos,
                entity,
                super.canEntityDestroy(state, level, pos, entity)
        );
    }

    @Override
    protected float getDestroyProgress(
            BlockState state,
            Player player,
            BlockGetter level,
            BlockPos pos
    ) {
        return OtherProtection.getDestroyProgress(
                state,
                player,
                level,
                pos,
                this.canEntityDestroy(state, level, pos, player)
        );
    }
}
