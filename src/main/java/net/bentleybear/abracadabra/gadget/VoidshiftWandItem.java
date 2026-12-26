package net.bentleybear.abracadabra.gadget;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/** Teleports you to where you look. */
public class VoidshiftWandItem extends WandItem {

    private static final int COOLDOWN = 20;

    public VoidshiftWandItem(Properties properties) {
        super(properties, "wand_distance", 5, 10, 20, 30);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        return player == null || player.isSecondaryUseActive() ? InteractionResult.PASS : cast(context.getLevel(), player, context.getItemInHand());
    }

    @Override
    InteractionResult cast(Level level, Player player, ItemStack wand) {
        if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.SUCCESS;
        Vec3 target = target(serverLevel, player, setting(wand));
        if (target == null || !level.getWorldBorder().isWithinBounds(target)) return InteractionResult.FAIL;
        if (player.isPassenger()) player.stopRiding();
        player.teleportTo(target.x, target.y, target.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.syncVelocity = true;
        player.resetFallDistance();
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.getCooldowns().addCooldown(wand, COOLDOWN);
        return InteractionResult.SUCCESS;
    }

    /** The furthest point along the player's view, up to the first block, where they fit. */
    private static @Nullable Vec3 target(ServerLevel level, Player player, int distance) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(distance)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 at = hit.getLocation();
        if (hit.getType() == HitResult.Type.BLOCK) {
            // Stand on the floor, or right next to the wall or ceiling.
            Direction face = hit.getDirection();
            double out = face.getAxis().isHorizontal() ? player.getBbWidth() / 2 : face == Direction.DOWN ? player.getBbHeight() : 0;
            at = at.relative(face, out + 0.01);
        }
        for (double back = 0; back < distance; back += 0.25) {
            Vec3 feet = at.subtract(look.scale(back));
            if (feet.distanceToSqr(eye) < 1) return null;
            AABB box = player.getDimensions(player.getPose()).makeBoundingBox(feet);
            if (level.noCollision(player, box)) return feet;
        }
        return null;
    }
}
