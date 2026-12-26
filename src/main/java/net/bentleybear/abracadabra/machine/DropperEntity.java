package net.bentleybear.abracadabra.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Drops a set number of items at a time. */
class DropperEntity extends MachineBlockEntity {

    DropperEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected boolean work(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) return false;
        for (int slot = 0; slot < type.slots; slot++) {
            ItemStack stack = removeItem(slot, get(MachineSetting.DROP_COUNT));
            if (stack.isEmpty()) continue;
            dropItem(level, Vec3.atCenterOf(pos), facing().getUnitVec3().scale(0.2), stack);
            return true;
        }
        return false;
    }
}
