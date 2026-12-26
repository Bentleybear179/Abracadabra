package net.bentleybear.abracadabra.entity;

import java.util.Comparator;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.event.EventHooks;

/**
 * An arrow shot with bow upgrades. It can carry a potion from a canister (given to what it
 * hits, splashed, or left as a cloud), fly through blocks, turn towards mobs, and an epic
 * arrow deals ten times the damage and flies on to five more mobs.
 */
public class UpgradedArrow extends Arrow {

    private static final double HOMING_RANGE = 10;
    private static final double EPIC_RANGE = 20;
    private static final double EPIC_DAMAGE = 20;
    private static final byte EPIC_TARGETS = 5;
    /** A phasing arrow never lands, so it is removed after ten seconds. */
    private static final int PHASE_TICKS = 200;

    /** Whether the potion it carries is given to the mob it hits: always for a tipped arrow, else with Potion Arrow. */
    private boolean potionOnHit = true;
    private boolean fromCanister;
    private boolean splash;
    private boolean lingering;
    private boolean phase;
    private boolean homing;
    private boolean homingOnAnyMob;
    private boolean epic;
    private LivingEntity target;

    public UpgradedArrow(EntityType<? extends UpgradedArrow> type, Level level) {
        super(type, level);
    }

    /** A copy of the vanilla arrow a bow was about to shoot. */
    public UpgradedArrow(Arrow arrow) {
        this(ModEntities.UPGRADED_ARROW.get(), arrow.level());
        setPos(arrow.position());
        setOwner(arrow.getOwner());
        setPickupItemStack(arrow.getPickupItemStackOrigin().copy());
        pickup = arrow.pickup;
        firedFromWeapon = arrow.firedFromWeapon;
        baseDamage = arrow.baseDamage;
        setPierceLevel(arrow.getPierceLevel());
        setCritArrow(arrow.isCritArrow());
    }

    /** {@code stack} is the arrow with the potion's contents on it. */
    public void setPotion(ItemStack stack, boolean onHit, boolean splash, boolean lingering) {
        // Potion Arrow gives half the potion's duration.
        stack.set(DataComponents.POTION_DURATION_SCALE, 0.5F);
        setPickupItemStack(stack);
        fromCanister = true;
        potionOnHit = onHit;
        this.splash = splash;
        this.lingering = lingering;
    }

    public void setPhase(boolean phase) {
        this.phase = phase;
        setNoPhysics(phase);
        setGlowingTag(phase);
    }

    public void setHoming(boolean anyMob) {
        homing = true;
        homingOnAnyMob = anyMob;
    }

    public void setEpic() {
        epic = true;
        baseDamage = Math.max(baseDamage, EPIC_DAMAGE);
        setPierceLevel((byte) Math.max(getPierceLevel(), EPIC_TARGETS));
        setGlowingTag(true);
    }

    public void setTarget(LivingEntity target) {
        this.target = target;
    }

    /** Whether it turns towards this entity: hostile mobs and angry neutral ones, or any mob if so set, and never the shooter's pets. */
    public boolean canHome(LivingEntity entity) {
        if (!(entity instanceof Mob mob) || !mob.isAlive() || getOwner() != null && mob.isAlliedTo(getOwner()) || !canHitEntity(mob)) return false;
        if (homingOnAnyMob) return true;
        return mob instanceof NeutralMob neutral ? neutral.isAngry() : mob instanceof Enemy;
    }

    @Override
    public void tick() {
        if (!level().isClientSide()) {
            if (homing && !isInGround()) home();
            if (phase) {
                if (tickCount > PHASE_TICKS) {
                    discard();
                    return;
                }
                hitWhilePhasing();
                if (isRemoved()) return;
            }
        }
        super.tick();
        if (isNoPhysics()) {
            // Vanilla turns arrows that ignore blocks backwards, for returning tridents.
            Vec3 movement = getDeltaMovement();
            setYRot((float) (Mth.atan2(movement.x, movement.z) * Mth.RAD_TO_DEG));
        }
    }

    /** Points the arrow straight at its target, keeping its speed. */
    private void home() {
        if (target == null || !canHome(target) || distanceToSqr(target) > 60 * 60) {
            double range = epic ? EPIC_RANGE : HOMING_RANGE;
            target = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(range), mob -> canHome(mob) && (phase || mob.hasLineOfSight(this)))
                    .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        }
        if (target == null) return;
        Vec3 aim = target.getBoundingBox().getCenter().subtract(position());
        if (aim.lengthSqr() < 1.0E-4) return;
        setDeltaMovement(aim.normalize().scale(getDeltaMovement().length()));
        needsSync = true;
    }

    /** Vanilla skips hitting anything while ignoring blocks, so find the entities on this tick's path here. */
    private void hitWhilePhasing() {
        Vec3 from = position();
        var hits = findHitEntities(from, from.add(getDeltaMovement())).stream()
                .sorted(Comparator.comparingDouble(hit -> from.distanceToSqr(hit.getEntity().position()))).toList();
        for (EntityHitResult hit : hits) {
            if (isRemoved()) return;
            if (canHitEntity(hit.getEntity()) && !EventHooks.onProjectileImpact(this, hit)) hitTargetOrDeflectSelf(hit);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        // Before the hit: hitting an entity removes the arrow.
        ItemStack potion = getPickupItemStackOrigin().copy();
        super.onHit(hit);
        if (!fromCanister || !(level() instanceof ServerLevel level) || hit.getType() == HitResult.Type.MISS) return;
        potion.remove(DataComponents.POTION_DURATION_SCALE);
        Vec3 at = hit.getLocation();
        if (splash) {
            ThrownSplashPotion thrown = new ThrownSplashPotion(level, at.x, at.y, at.z, potion);
            thrown.setOwner(getOwner());
            thrown.onHitAsPotion(level, potion, hit);
            level.levelEvent(2002, blockPosition(), getColor());
        }
        if (lingering) {
            ItemStack cloud = potion.copy();
            // Lingering potions last a quarter as long.
            cloud.set(DataComponents.POTION_DURATION_SCALE, 0.25F);
            ThrownLingeringPotion thrown = new ThrownLingeringPotion(level, at.x, at.y, at.z, cloud);
            thrown.setOwner(getOwner());
            thrown.onHitAsPotion(level, cloud, hit);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.LINGERING_POTION_THROW, getSoundSource(), 0.6F, 0.8F);
        }
        if (splash || lingering) {
            // The potion is used up; it doesn't burst again on the next mob.
            fromCanister = false;
            setPickupItemStack(new ItemStack(Items.ARROW));
        }
    }

    @Override
    protected void doPostHurtEffects(LivingEntity mob) {
        if (potionOnHit) super.doPostHurtEffects(mob);
    }

    /** A potion from a canister doesn't stay on the arrow when it is picked up. */
    @Override
    protected ItemStack getPickupItem() {
        return fromCanister ? new ItemStack(Items.ARROW) : super.getPickupItem();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("potion_on_hit", potionOnHit);
        output.putBoolean("from_canister", fromCanister);
        output.putBoolean("splash", splash);
        output.putBoolean("lingering", lingering);
        output.putBoolean("phase", phase);
        output.putBoolean("homing", homing);
        output.putBoolean("homing_any", homingOnAnyMob);
        output.putBoolean("epic", epic);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        potionOnHit = input.getBooleanOr("potion_on_hit", true);
        fromCanister = input.getBooleanOr("from_canister", false);
        splash = input.getBooleanOr("splash", false);
        lingering = input.getBooleanOr("lingering", false);
        homing = input.getBooleanOr("homing", false);
        homingOnAnyMob = input.getBooleanOr("homing_any", false);
        epic = input.getBooleanOr("epic", false);
        if (input.getBooleanOr("phase", false)) setPhase(true);
    }
}
