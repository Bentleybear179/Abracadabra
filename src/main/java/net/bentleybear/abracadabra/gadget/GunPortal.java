package net.bentleybear.abracadabra.gadget;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.common.Tags;

import org.joml.Vector3f;

/** One of a portal gun's two portals. What touches it comes out of the other one with the same speed. */
public class GunPortal extends Entity {

    private static final EntityDataAccessor<Direction> FACING = SynchedEntityData.defineId(GunPortal.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Boolean> ALONG_X = SynchedEntityData.defineId(GunPortal.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ORANGE = SynchedEntityData.defineId(GunPortal.class, EntityDataSerializers.BOOLEAN);
    private static final double HALF_DEPTH = 0.1;
    private static final int COOLDOWN = 10;

    private UUID gun;
    /** How fast nearby entities moved last tick: landing on a floor portal must not lose the speed of the fall. */
    private Map<UUID, Vec3> speeds = Map.of();

    public GunPortal(EntityType<? extends GunPortal> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** {@code at} is the middle of the bottom edge on a wall, and the centre on a floor or ceiling. */
    public GunPortal(Level level, Vec3 at, Direction facing, Direction.Axis along, UUID gun, boolean orange) {
        this(Gadgets.GUN_PORTAL.get(), level);
        this.gun = gun;
        entityData.set(FACING, facing);
        entityData.set(ALONG_X, along == Direction.Axis.X);
        entityData.set(ORANGE, orange);
        setPos(at);
    }

    public static int color(boolean orange) {
        return orange ? 0xFFA500 : 0x1E9BFF;
    }

    public Direction facing() {
        return entityData.get(FACING);
    }

    public boolean isOrange() {
        return entityData.get(ORANGE);
    }

    boolean isSame(UUID gun, boolean orange) {
        return gun.equals(this.gun) && orange == isOrange();
    }

    @Override
    protected AABB makeBoundingBox(Vec3 at) {
        Direction facing = facing();
        if (facing.getAxis() == Direction.Axis.Y) {
            double x = entityData.get(ALONG_X) ? 1 : 0.5;
            double z = entityData.get(ALONG_X) ? 0.5 : 1;
            return new AABB(at.x - x, at.y - HALF_DEPTH, at.z - z, at.x + x, at.y + HALF_DEPTH, at.z + z);
        }
        double x = facing.getAxis() == Direction.Axis.X ? HALF_DEPTH : 0.5;
        double z = facing.getAxis() == Direction.Axis.X ? 0.5 : HALF_DEPTH;
        return new AABB(at.x - x, at.y, at.z - z, at.x + x, at.y + 2, at.z + z);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (FACING.equals(accessor) || ALONG_X.equals(accessor)) setBoundingBox(makeBoundingBox(position()));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        PortalLinks links = PortalLinks.get(level.getServer());
        PortalLinks.End self = gun == null ? null : links.end(gun, isOrange());
        if (self == null || !self.portal().equals(getUUID())) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.4F, 1.5F);
            discard();
            return;
        }
        PortalLinks.End other = links.end(gun, !isOrange());
        AABB near = getBoundingBox().expandTowards(Vec3.atLowerCornerOf(facing().getUnitVec3i()).scale(3));
        Map<UUID, Vec3> now = new HashMap<>();
        for (Entity entity : level.getEntities(this, near, GunPortal::canTravel)) {
            Vec3 speed = entity.getKnownMovement();
            Vec3 before = speeds.getOrDefault(entity.getUUID(), Vec3.ZERO);
            now.put(entity.getUUID(), speed);
            if (other == null || !entity.getBoundingBox().intersects(getBoundingBox())) continue;
            // Step out before going back, as with nether portals.
            if (entity.isOnPortalCooldown()) {
                entity.setPortalCooldown(COOLDOWN);
            } else {
                send(level, entity, before.lengthSqr() > speed.lengthSqr() ? before : speed, other);
            }
        }
        speeds = now;
    }

    private static boolean canTravel(Entity entity) {
        return entity.isAlive() && !entity.isSpectator() && !entity.isPassenger() && !(entity instanceof GunPortal) && !(entity instanceof PortalShot)
                && !(entity instanceof TimeAccelerator) && !entity.isMultipartEntity() && entity.canUsePortal(true)
                && !entity.is(Tags.EntityTypes.TELEPORTING_NOT_SUPPORTED);
    }

    private void send(ServerLevel level, Entity entity, Vec3 speed, PortalLinks.End other) {
        ServerLevel target = level.getServer().getLevel(other.level());
        if (target == null) return;
        Direction out = other.facing();
        target.getChunkAt(BlockPos.containing(other.pos()));
        Vec3 at = other.pos().relative(out, HALF_DEPTH + 0.01);
        if (out.getAxis().isHorizontal()) {
            // As high above the portal's bottom edge as it went in, as long as it fits.
            double height = facing().getAxis().isHorizontal() ? entity.getY() - getY() : 0;
            at = at.relative(out, entity.getBbWidth() / 2).add(0, Math.clamp(height, 0.0, Math.max(0.0, 2.0 - entity.getBbHeight())), 0);
        } else if (out == Direction.DOWN) {
            at = at.add(0, -entity.getBbHeight(), 0);
        }

        // Going in along -facing means coming out along the other portal's facing.
        Vector3f motion = speed.toVector3f();
        facing().getRotation().invert().transform(motion);
        out.getOpposite().getRotation().transform(motion);
        float yaw = entity.getYRot();
        if (out.getAxis().isHorizontal()) {
            yaw = facing().getAxis().isHorizontal() ? yaw + out.toYRot() - facing().getOpposite().toYRot() : out.toYRot();
        }
        entity.setPortalCooldown(COOLDOWN);
        Entity arrived = entity.teleport(new TeleportTransition(target, at, new Vec3(motion), Mth.wrapDegrees(yaw), entity.getXRot(),
                TeleportTransition.PLACE_PORTAL_TICKET));
        if (arrived == null) return;
        arrived.setPortalCooldown(COOLDOWN);
        arrived.resetFallDistance();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 0.3F, 1.3F);
        target.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 0.3F, 1.3F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FACING, Direction.NORTH);
        builder.define(ALONG_X, false);
        builder.define(ORANGE, false);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        gun = input.read("gun", UUIDUtil.CODEC).orElse(null);
        entityData.set(FACING, input.read("facing", Direction.CODEC).orElse(Direction.NORTH));
        entityData.set(ALONG_X, input.getBooleanOr("along_x", false));
        entityData.set(ORANGE, input.getBooleanOr("orange", false));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.storeNullable("gun", UUIDUtil.CODEC, gun);
        output.store("facing", Direction.CODEC, facing());
        output.putBoolean("along_x", entityData.get(ALONG_X));
        output.putBoolean("orange", isOrange());
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }
}
