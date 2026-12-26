package net.bentleybear.abracadabra.gadget;

import java.util.ArrayList;
import java.util.List;

import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.Tags;

import org.jspecify.annotations.Nullable;

/** What the wands do, with the strengths and costs of Just Dire Things. */
public final class WandAbilities {

    /** No drops and no updates: torches and the like on the edge of a gate stay where they are. */
    static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private WandAbilities() {
    }

    /** Power per point of strength, per block travelled or per block opened. */
    static int power(Ability ability) {
        return ability == Ability.VOID_SHIFT ? 50 : 250;
    }

    /** Use an ability because of its key or click, if it is on. */
    public static void use(ServerPlayer player, ItemStack wand, Ability ability) {
        if (!(wand.getItem() instanceof WandItem) || !ModAbilities.isOn(wand, ability) || player.isSpectator()) return;
        switch (ability) {
            case AIR_BURST -> airBurst(player, wand);
            case VOID_SHIFT -> voidShift(player, wand);
            case ECLIPSE_GATE -> {
                if (player.pick(player.blockInteractionRange(), 1.0F, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
                    eclipseGate(player, wand, hit.getBlockPos(), hit.getDirection());
                }
            }
            default -> {
            }
        }
    }

    private static boolean canPay(ServerPlayer player, ItemStack wand, Ability ability, int uses) {
        if (((WandItem) wand.getItem()).canPay(player, wand, ability, uses)) return true;
        player.sendOverlayMessage(Component.translatable("message.abracadabra.wand_empty").withStyle(ChatFormatting.RED));
        return false;
    }

    private static int setting(ItemStack wand, Ability ability) {
        return Math.min(ModAbilities.get(wand).setting(ability), ((WandItem) wand.getItem()).strongest(ability));
    }

    /** Launch the player the way they look. */
    private static void airBurst(ServerPlayer player, ItemStack wand) {
        int strength = setting(wand, Ability.AIR_BURST);
        if (!canPay(player, wand, Ability.AIR_BURST, strength)) return;
        player.setDeltaMovement(player.getLookAngle().scale(1.5 + strength / 2.0));
        player.syncVelocity = true;
        player.resetFallDistance();
        player.level().playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.5F, 0.125F);
        ((WandItem) wand.getItem()).pay(player, wand, Ability.AIR_BURST, strength);
    }

    /** Teleport the player to where they look. */
    private static void voidShift(ServerPlayer player, ItemStack wand) {
        ServerLevel level = player.level();
        Vec3 target = shiftTarget(player, wand, 1.0F);
        if (target == null || !level.getWorldBorder().isWithinBounds(target)) return;
        int distance = (int) player.position().distanceTo(target);
        if (!canPay(player, wand, Ability.VOID_SHIFT, distance)) return;
        if (player.isPassenger()) player.stopRiding();
        player.teleportTo(target.x, target.y, target.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.syncVelocity = true;
        player.resetFallDistance();
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        ((WandItem) wand.getItem()).pay(player, wand, Ability.VOID_SHIFT, distance);
    }

    /** Where Void Shift would take the player: the middle of the block they look at, or as near as they fit. Also used for the preview. */
    public static @Nullable Vec3 shiftTarget(Player player, ItemStack wand, float partialTicks) {
        Level level = player.level();
        int distance = setting(wand, Ability.VOID_SHIFT);
        if (!(player.pick(distance, partialTicks, false) instanceof BlockHitResult hit)) return null;
        boolean missed = hit.getType() == HitResult.Type.MISS;
        BlockPos aim = missed ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
        BlockPos below = aim.below();
        VoxelShape floor = level.getBlockState(below).getCollisionShape(level, below, CollisionContext.of(player));
        Vec3 feet = Vec3.atBottomCenterOf(below).add(0, floor.isEmpty() ? 0 : floor.max(Direction.Axis.Y), 0);
        if (fits(player, feet)) return feet;
        // Too tight there: step back towards the player until there is room.
        Vec3 look = player.getViewVector(partialTicks);
        for (double back = 0; back < distance; back += 0.25) {
            Vec3 at = hit.getLocation().subtract(look.scale(back));
            if (at.distanceToSqr(player.getEyePosition(partialTicks)) < 1) return null;
            if (fits(player, at)) return at;
        }
        return null;
    }

    private static boolean fits(Player player, Vec3 feet) {
        return player.level().noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(feet).deflate(1.0E-5));
    }

    /** Open a 3x3 tunnel for five seconds, as far as the power goes. */
    static void eclipseGate(ServerPlayer player, ItemStack wand, BlockPos start, Direction face) {
        ServerLevel level = player.level();
        WandItem item = (WandItem) wand.getItem();
        Direction into = face.getOpposite();
        Direction.Axis axis = into.getAxis();
        int x = axis == Direction.Axis.X ? 0 : 1;
        int y = axis == Direction.Axis.Y ? 0 : 1;
        int z = axis == Direction.Axis.Z ? 0 : 1;
        List<BlockPos> opened = new ArrayList<>();
        // Layer by layer, so with little power it still opens the near end.
        for (int depth = 0, end = setting(wand, Ability.ECLIPSE_GATE); depth < end; depth++) {
            BlockPos middle = start.relative(into, depth);
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-x, -y, -z), middle.offset(x, y, z))) {
                if (!canOpen(level, player, pos)) continue;
                if (!item.canPay(player, wand, Ability.ECLIPSE_GATE, opened.size() + 1)) {
                    if (opened.isEmpty()) canPay(player, wand, Ability.ECLIPSE_GATE, 1); // says so
                    depth = end;
                    break;
                }
                open(level, pos);
                opened.add(pos.immutable());
            }
        }
        if (opened.isEmpty()) return;
        item.pay(player, wand, Ability.ECLIPSE_GATE, opened.size());
        level.playSound(null, start, SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 1.0F, 1.0F);
        int particles = opened.size() > 10 ? 1 : 5;
        for (BlockPos pos : opened) {
            level.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, particles, 0.3, 0.3, 0.3, 0);
        }
    }

    private static boolean canOpen(ServerLevel level, ServerPlayer player, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.hasBlockEntity() && !(state.getBlock() instanceof LiquidBlock) && state.getDestroySpeed(level, pos) >= 0
                && !state.is(Gadgets.ECLIPSE_GATE_DENY) && !state.is(Tags.Blocks.RELOCATION_NOT_SUPPORTED)
                && level.isInWorldBounds(pos) && level.mayInteract(player, pos)
                && !player.blockActionRestricted(level, pos, player.gameMode())
                && !CommonHooks.fireBlockBreak(level, player.gameMode(), player, pos, state).isCanceled();
    }

    private static void open(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        level.setBlock(pos, Gadgets.ECLIPSE_GATE.get().defaultBlockState(), QUIET);
        if (level.getBlockEntity(pos) instanceof EclipseGateBlockEntity gate) gate.setHidden(state);
    }
}
