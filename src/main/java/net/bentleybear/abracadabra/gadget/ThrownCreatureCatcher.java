package net.bentleybear.abracadabra.gadget;

import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * A Creature Catcher in flight. When it hits something it stops in the air for a second while the
 * mob shrinks into it or grows out of it, and then drops.
 */
public class ThrownCreatureCatcher extends ThrowableItemProjectile {

    public static final int ANIMATION_TICKS = 20;

    /** The mob being caught or let out, in a catcher; empty while flying. */
    private static final EntityDataAccessor<ItemStack> CREATURE = SynchedEntityData.defineId(ThrownCreatureCatcher.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> CATCHING = SynchedEntityData.defineId(ThrownCreatureCatcher.class, EntityDataSerializers.BOOLEAN);
    /** Where the mob stood, or will stand. */
    private static final EntityDataAccessor<Vector3fc> CREATURE_POSITION = SynchedEntityData.defineId(ThrownCreatureCatcher.class, EntityDataSerializers.VECTOR3);

    private int animation;

    public ThrownCreatureCatcher(EntityType<? extends ThrownCreatureCatcher> type, Level level) {
        super(type, level);
    }

    public ThrownCreatureCatcher(Level level, LivingEntity thrower, ItemStack catcher) {
        super(Gadgets.THROWN_CREATURE_CATCHER.get(), thrower, level, catcher);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CREATURE, ItemStack.EMPTY);
        builder.define(CATCHING, false);
        builder.define(CREATURE_POSITION, new Vector3f());
    }

    @Override
    protected Item getDefaultItem() {
        return Gadgets.CREATURE_CATCHER.get();
    }

    public ItemStack creature() {
        return entityData.get(CREATURE);
    }

    public boolean isCatching() {
        return entityData.get(CATCHING);
    }

    public Vec3 creaturePosition() {
        return new Vec3(entityData.get(CREATURE_POSITION));
    }

    /** How many ticks the mob has been shrinking or growing. */
    public int animation() {
        return animation;
    }

    /** An empty catcher flies past what it can't catch, and a full one past everything. */
    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && CreatureCatcherItem.caught(getItem()) == null
                && entity instanceof Mob mob && CreatureCatcherItem.canCatch(mob, getOwner());
    }

    @Override
    public void tick() {
        if (creature().isEmpty()) {
            super.tick();
            return;
        }
        baseTick();
        animation++;
        if (!(level() instanceof ServerLevel level) || animation <= ANIMATION_TICKS) return;
        ItemStack result = creature();
        if (!isCatching() && CreatureCatcherItem.release(level, result, creaturePosition())) result = new ItemStack(getDefaultItem());
        drop(level, result);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level) || isRemoved() || !creature().isEmpty()) return;
        EntityType<?> caught = CreatureCatcherItem.caught(getItem());
        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof Mob mob && caught == null) {
            // The mob goes into the catcher right away, so it can't end up both caught and free.
            Vec3 at = mob.position();
            stop(CreatureCatcherItem.catchMob(mob), true, at);
        } else if (hit instanceof BlockHitResult blockHit && caught != null) {
            // Clear of the wall or ceiling it hit.
            var size = caught.getDimensions();
            Direction face = blockHit.getDirection();
            stop(getItem().copyWithCount(1), false, hit.getLocation().relative(face,
                    face == Direction.UP ? 0.01 : face == Direction.DOWN ? size.height() + 0.01 : size.width() / 2 + 0.01));
        } else {
            drop(level, getItem());
        }
    }

    private void stop(ItemStack creature, boolean catching, Vec3 at) {
        entityData.set(CREATURE, creature);
        entityData.set(CATCHING, catching);
        entityData.set(CREATURE_POSITION, at.toVector3f());
        setDeltaMovement(Vec3.ZERO);
        setNoGravity(true);
        needsSync = true;
    }

    private void drop(ServerLevel level, ItemStack stack) {
        ItemEntity drop = new ItemEntity(level, getX(), getY(), getZ(), stack);
        drop.setPickUpDelay(10);
        level.addFreshEntity(drop);
        discard();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (creature().isEmpty()) return;
        output.store("creature", ItemStack.CODEC, creature());
        output.putBoolean("catching", isCatching());
        output.store("creature_position", Vec3.CODEC, creaturePosition());
        output.putInt("animation", animation);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(CREATURE, input.read("creature", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        entityData.set(CATCHING, input.getBooleanOr("catching", false));
        entityData.set(CREATURE_POSITION, input.read("creature_position", Vec3.CODEC).orElse(position()).toVector3f());
        animation = input.getIntOr("animation", 0);
    }
}
