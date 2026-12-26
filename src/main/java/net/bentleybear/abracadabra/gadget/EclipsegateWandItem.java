package net.bentleybear.abracadabra.gadget;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.Tags;

/** Opens a 3x3 tunnel through blocks for five seconds; then they come back. */
public class EclipsegateWandItem extends WandItem {

    private static final int COOLDOWN = 60;
    /** No drops and no updates: torches and the like on the edge stay where they are. */
    static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    public EclipsegateWandItem(Properties properties) {
        super(properties, "wand_depth", 5, 10, 15, 20);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null || context.getPlayer().isSecondaryUseActive()) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;

        Direction into = context.getClickedFace().getOpposite();
        Direction.Axis axis = into.getAxis();
        BlockPos start = context.getClickedPos();
        BlockPos end = start.relative(into, setting(context.getItemInHand()) - 1);
        int x = axis == Direction.Axis.X ? 0 : 1;
        int y = axis == Direction.Axis.Y ? 0 : 1;
        int z = axis == Direction.Axis.Z ? 0 : 1;
        int opened = 0;
        for (BlockPos pos : BlockPos.betweenClosed(start.offset(-x, -y, -z), end.offset(x, y, z))) {
            opened += open(level, player, pos);
        }
        if (opened == 0) return InteractionResult.FAIL;
        level.playSound(null, start, SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.getCooldowns().addCooldown(context.getItemInHand(), COOLDOWN);
        return InteractionResult.SUCCESS;
    }

    private static int open(ServerLevel level, ServerPlayer player, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity() || state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(level, pos) < 0
                || state.is(Gadgets.ECLIPSE_GATE_DENY) || state.is(Tags.Blocks.RELOCATION_NOT_SUPPORTED)
                || !level.isInWorldBounds(pos) || !level.mayInteract(player, pos)
                || player.blockActionRestricted(level, pos, player.gameMode())
                || CommonHooks.fireBlockBreak(level, player.gameMode(), player, pos, state).isCanceled()) return 0;
        level.setBlock(pos, Gadgets.ECLIPSE_GATE.get().defaultBlockState(), QUIET);
        if (level.getBlockEntity(pos) instanceof EclipseGateBlockEntity gate) gate.setHidden(state);
        level.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.1);
        return 1;
    }
}
