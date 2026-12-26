package net.bentleybear.abracadabra.gadget;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A Creature Catcher in flight. */
public class ThrownCreatureCatcher extends ThrowableItemProjectile {

    public ThrownCreatureCatcher(EntityType<? extends ThrownCreatureCatcher> type, Level level) {
        super(type, level);
    }

    public ThrownCreatureCatcher(Level level, LivingEntity thrower, ItemStack catcher) {
        super(Gadgets.THROWN_CREATURE_CATCHER.get(), thrower, level, catcher);
    }

    @Override
    protected Item getDefaultItem() {
        return Gadgets.CREATURE_CATCHER.get();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        ItemStack result = getItem();
        if (CreatureCatcherItem.caught(result) != null) {
            Vec3 at = hit.getLocation();
            if (hit instanceof BlockHitResult blockHit) {
                // Clear of the wall or ceiling it hit.
                var size = CreatureCatcherItem.caught(result).getDimensions();
                Direction face = blockHit.getDirection();
                at = at.relative(face, face == Direction.UP ? 0.01 : face == Direction.DOWN ? size.height() + 0.01 : size.width() / 2 + 0.01);
            }
            if (CreatureCatcherItem.release(level, result, at)) {
                result = new ItemStack(getDefaultItem());
                effect(level, at);
            }
        } else if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof Mob mob && CreatureCatcherItem.canCatch(mob, getOwner())) {
            effect(level, mob.getBoundingBox().getCenter());
            result = CreatureCatcherItem.catchMob(mob);
        }
        ItemEntity drop = new ItemEntity(level, getX(), getY(), getZ(), result);
        drop.setPickUpDelay(10);
        level.addFreshEntity(drop);
        discard();
    }

    private static void effect(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.3, at.z, 15, 0.3, 0.3, 0.3, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.7F, 1.4F);
    }
}
