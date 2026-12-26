package net.bentleybear.abracadabra.gadget;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What a Portal Gun fires; opens a portal on the block it hits. */
public class PortalShot extends ThrowableProjectile {

    private static final EntityDataAccessor<Boolean> ORANGE = SynchedEntityData.defineId(PortalShot.class, EntityDataSerializers.BOOLEAN);
    private static final int LIFETIME = 60;

    private UUID gun;

    public PortalShot(EntityType<? extends PortalShot> type, Level level) {
        super(type, level);
    }

    public PortalShot(Level level, Player player, UUID gun, boolean orange) {
        this(Gadgets.PORTAL_SHOT.get(), level);
        setOwner(player);
        setPos(player.getEyePosition());
        this.gun = gun;
        entityData.set(ORANGE, orange);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ORANGE, false);
    }

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            DustParticleOptions dust = new DustParticleOptions(GunPortal.color(entityData.get(ORANGE)), 1.0F);
            for (int i = 0; i < 4; i++) {
                Vec3 at = position().subtract(getDeltaMovement().scale(i / 4.0));
                level().addParticle(dust, at.x, at.y, at.z, 0, 0, 0);
            }
        } else if (tickCount > LIFETIME) {
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!(level() instanceof ServerLevel level) || gun == null) return;
        boolean orange = entityData.get(ORANGE);
        Direction face = hit.getDirection();
        BlockPos open = hit.getBlockPos().relative(face);
        Vec3 motion = getDeltaMovement();
        Direction.Axis along = Math.abs(motion.x) > Math.abs(motion.z) ? Direction.Axis.X : Direction.Axis.Z;
        Vec3 at;
        if (face.getAxis().isHorizontal()) {
            // Two blocks tall: from the block that was hit up, or down if that puts it on the floor or there is no room above.
            if (free(level, open.below()) && (!free(level, open.above()) || !free(level, open.below(2)))) open = open.below();
            at = Vec3.atBottomCenterOf(open).relative(face, -0.45);
        } else {
            // Two blocks long, away from the player.
            Direction away = Direction.fromAxisAndDirection(along, motion.get(along) < 0 ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
            if (!free(level, open.relative(away)) && free(level, open.relative(away.getOpposite()))) away = away.getOpposite();
            at = Vec3.atCenterOf(open).relative(face, -0.45).relative(away, 0.5);
        }
        GunPortal portal = new GunPortal(level, at, face, along, gun, orange);
        // The gun's old portal of this colour is replaced, so only others are in the way.
        boolean blocked = !level.getEntitiesOfClass(GunPortal.class, portal.getBoundingBox().deflate(0.05), other -> !other.isSame(gun, orange)).isEmpty();
        if (!blocked) {
            PortalLinks.get(level.getServer()).set(gun, orange, new PortalLinks.End(portal.getUUID(), level.dimension(), at, face, along));
            level.addFreshEntity(portal);
        }
        level.playSound(null, at.x, at.y, at.z, blocked ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 0.7F, 1.3F);
        discard();
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
