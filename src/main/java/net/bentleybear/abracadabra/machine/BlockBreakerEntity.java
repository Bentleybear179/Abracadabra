package net.bentleybear.abracadabra.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/** Breaks blocks with the tool in its slot, taking as long as a player would. */
class BlockBreakerEntity extends MachineBlockEntity {

    private @Nullable BlockPos breaking;
    private float progress;

    BlockBreakerEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private boolean canBreak(ServerLevel level, BlockPos pos) {
        ItemStack tool = getItem(0);
        BlockState state = level.getBlockState(pos);
        return !tool.isEmpty() && !state.isAir() && state.getFluidState().createLegacyBlock() != state && state.getDestroySpeed(level, pos) >= 0
                && (!state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state))
                && allows(state) && level.mayInteract(player(level), pos);
    }

    @Override
    protected boolean work(ServerLevel level, BlockPos pos) {
        if (!canBreak(level, pos)) return false;
        breaking = pos;
        progress = 0;
        mine(level);
        return true;
    }

    @Override
    protected boolean isBusy() {
        return breaking != null;
    }

    @Override
    protected void tick(ServerLevel level) {
        if (breaking != null) mine(level);
    }

    @Override
    protected void settingChanged(MachineSetting setting) {
        if (level instanceof ServerLevel server) stop(server);
    }

    private void stop(ServerLevel level) {
        if (breaking != null) level.destroyBlockProgress(crackId(), breaking, -1);
        breaking = null;
    }

    /** Whose cracks these are: something no player or mob has as its id. */
    private int crackId() {
        return -1 - (worldPosition.hashCode() & 0x3FFFFFFF);
    }

    private void mine(ServerLevel level) {
        BlockPos pos = breaking;
        // A pulse is over once its last block is started, so only the other modes stop here.
        if (!canBreak(level, pos) || get(MachineSetting.REDSTONE) != 3 && !isActive()) {
            stop(level);
            return;
        }
        ItemStack tool = getItem(0);
        MachinePlayer player = player(level);
        player.prepare(pos, facing(), tool, false);
        // Fake players float, and mining in mid-air is five times slower.
        player.setOnGround(true);
        progress += level.getBlockState(pos).getDestroyProgress(player, level, pos);
        if (progress >= 1) {
            stop(level);
            level.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_DESTROY_BLOCK, pos,
                    net.minecraft.world.level.block.Block.getId(level.getBlockState(pos)));
            player.gameMode.destroyBlock(pos);
        } else {
            level.destroyBlockProgress(crackId(), pos, (int) (progress * 10));
        }
        setItem(0, player.finish(tool, Vec3.atCenterOf(pos)));
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server) stop(server);
    }
}
