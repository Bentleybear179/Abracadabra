package net.bentleybear.abracadabra.block.entity;

import net.bentleybear.abracadabra.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Vanilla's brushable block entity, under Abracadabra's own block entity type. */
public class ModBrushableBlockEntity extends BrushableBlockEntity {

    public ModBrushableBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public BlockEntityType<?> getType() {
        return ModBlocks.BRUSHABLE_BLOCK.get();
    }
}
