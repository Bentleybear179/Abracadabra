package net.bentleybear.abracadabra.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Places blocks from its slots. */
class BlockPlacerEntity extends MachineBlockEntity {

    BlockPlacerEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof BlockItem;
    }

    @Override
    protected boolean work(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).canBeReplaced()) return false;
        MachinePlayer player = player(level);
        if (!level.mayInteract(player, pos)) return false;
        Direction look = look();
        for (int slot = 0; slot < type.slots; slot++) {
            ItemStack stack = getItem(slot);
            // Placing snow on snow only makes it deeper; that isn't filling a space.
            if (!(stack.getItem() instanceof BlockItem item) || level.getBlockState(pos).is(item.getBlock())) continue;
            player.prepare(pos, look, stack, false);
            boolean placed = stack.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, MachinePlayer.hit(pos, look))).consumesAction();
            setItem(slot, player.finish(stack, Vec3.atCenterOf(pos)));
            if (placed) return true;
        }
        return false;
    }
}
