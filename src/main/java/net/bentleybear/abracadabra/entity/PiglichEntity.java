package net.bentleybear.abracadabra.entity;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsTargetGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.event.EventHooks;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

/**
 * The Piglich: an undying piglin sorcerer. It hits hard in melee, throws blaze-style
 * fireball volleys at range, and calls in reinforcements when a player hurts it.
 * Animated with GeckoLib, using AllTheModium's model and animations.
 */
public class PiglichEntity extends Monster implements GeoEntity {

    private static final EntityDataAccessor<Boolean> DATA_CASTING =
            SynchedEntityData.defineId(PiglichEntity.class, EntityDataSerializers.BOOLEAN);

    private static final Identifier SPEED_MODIFIER_ID = Identifier.withDefaultNamespace("attacking");
    private static final AttributeModifier SPEED_MODIFIER =
            new AttributeModifier(SPEED_MODIFIER_ID, 0.08, AttributeModifier.Operation.ADD_VALUE);

    private static final List<EntityType<? extends Monster>> SUPPORT_TYPES = List.of(
            EntityTypes.PIGLIN_BRUTE, EntityTypes.BLAZE, EntityTypes.ENDERMAN,
            EntityTypes.EVOKER, EntityTypes.VINDICATOR, EntityTypes.WITCH);

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle.piglich.nik");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk.piglich.nik");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run.piglich.nik");
    private static final RawAnimation SUMMON = RawAnimation.begin().then("summon.piglich.nik", LoopType.PLAY_ONCE);
    private static final RawAnimation MELEE = RawAnimation.begin().then("meleeattack.piglich.nik", LoopType.PLAY_ONCE);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /** Ticks left of the casting glow after a summon or fireball volley: the summon animation's length. */
    private int castingTicks;

    public PiglichEntity(EntityType<? extends PiglichEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.08)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
                .add(Attributes.ARMOR, 24.0)
                .add(Attributes.ARMOR_TOUGHNESS, 24.0)
                .add(Attributes.MAX_HEALTH, 9999.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.5, true) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (canPerformAttack(target)) triggerAnim("actions", "melee");
                super.checkAndPerformAttack(target);
            }
        });
        goalSelector.addGoal(2, new MoveTowardsTargetGoal(this, 1.5, 48.0F));
        goalSelector.addGoal(2, new SupportGoal());
        goalSelector.addGoal(2, new FireballGoal());
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, WitherSkeleton.class, true));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Skeleton.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CASTING, false);
    }

    public boolean isCasting() {
        return entityData.get(DATA_CASTING);
    }

    private void startCasting() {
        castingTicks = 46;
        entityData.set(DATA_CASTING, true);
        triggerAnim("actions", "summon");
    }

    // --------------------------------------------------
    // GECKOLIB ANIMATIONS
    // --------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Idle, walk, or run while it is chasing something (MeleeAttackGoal sets "aggressive").
        controllers.add(new AnimationController<PiglichEntity>("main", 0, test -> test.setAndContinue(
                !test.isMoving() ? IDLE : test.animatable().isAggressive() ? RUN : WALK)));
        // One-off attack and summon animations, started from the server with triggerAnim.
        controllers.add(new AnimationController<PiglichEntity>("actions", 0, test -> PlayState.STOP)
                .triggerableAnim("summon", SUMMON)
                .triggerableAnim("melee", MELEE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        // Walks slowly, but speeds up while it has someone to chase.
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        boolean chasing = getTarget() != null && getTarget().isAlive();
        if (speed != null && chasing != speed.hasModifier(SPEED_MODIFIER_ID)) {
            if (chasing) speed.addTransientModifier(SPEED_MODIFIER);
            else speed.removeModifier(SPEED_MODIFIER_ID);
        }
        if (castingTicks > 0 && --castingTicks == 0) {
            entityData.set(DATA_CASTING, false);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        level().addParticle(ParticleTypes.LARGE_SMOKE,
                getX() + (random.nextDouble() - 0.5) * 0.5, getY() + 0.8 + random.nextDouble() * 0.6,
                getZ() + (random.nextDouble() - 0.5) * 0.5, 0.0, 0.015, 0.0);
        if (isCasting()) {
            for (int i = 0; i < 2; i++) {
                double x = getX() + (random.nextDouble() - 0.5) * 0.8;
                double y = getY() + random.nextDouble() * 1.5 + 0.5;
                double z = getZ() + (random.nextDouble() - 0.5) * 0.8;
                level().addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.05, 0.0);
                level().addParticle(ParticleTypes.LARGE_SMOKE, x, y, z, 0.0, 0.02, 0.0);
            }
        } else if (random.nextInt(3) == 0) {
            level().addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    getX() + (random.nextDouble() - 0.5) * 0.8, getY() + random.nextDouble() * 1.5 + 0.5,
                    getZ() + (random.nextDouble() - 0.5) * 0.8, 0.0, 0.03, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PIGLIN_BRUTE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PIGLIN_BRUTE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PIGLIN_BRUTE_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.PIGLIN_BRUTE_STEP, 0.15F, 1.0F);
    }

    // --------------------------------------------------
    // FIREBALLS
    // --------------------------------------------------

    private void shootFireballs(ServerLevel level, LivingEntity target, double distanceSqr) {
        if (!isSilent()) level.levelEvent(null, 1018, blockPosition(), 0);
        double dx = target.getX() - getX();
        double dy = target.getY(0.5) - getY(0.5);
        double dz = target.getZ() - getZ();
        double spread = Math.sqrt(Math.sqrt(distanceSqr)) * 0.5;
        Vec3 view = getViewVector(1.0F);
        for (int i = 0; i < 3; i++) {
            Vec3 direction = new Vec3(random.triangle(dx, 2.297 * spread), dy, random.triangle(dz, 2.297 * spread));
            SmallFireball fireball = new SmallFireball(level, this, direction.normalize());
            fireball.setPos(getX() + view.x * 2.0, getY(0.5) + 0.5, getZ() + view.z * 2.0);
            level.addFreshEntity(fireball);
        }
    }

    /** Winds up, fires three volleys a few ticks apart, then rests (like a blaze). */
    private class FireballGoal extends Goal {
        private int attackStep;
        private int attackTime;

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && canAttack(target) && distanceToSqr(target) >= 4.0;
        }

        @Override
        public void start() {
            attackStep = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            attackTime--;
            LivingEntity target = getTarget();
            if (target == null || !(level() instanceof ServerLevel level)) return;
            double distanceSqr = distanceToSqr(target);
            double range = getAttributeValue(Attributes.FOLLOW_RANGE);
            if (distanceSqr > range * range || !getSensing().hasLineOfSight(target)) return;
            getLookControl().setLookAt(target, 10.0F, 10.0F);
            if (attackTime > 0) return;

            attackStep++;
            if (attackStep == 1) {
                attackTime = 60;
            } else if (attackStep <= 4) {
                attackTime = 6;
            } else {
                attackTime = 100;
                attackStep = 0;
            }
            if (attackStep > 1) {
                if (attackStep == 2) startCasting();
                shootFireballs(level, target, distanceSqr);
            }
        }
    }

    // --------------------------------------------------
    // REINFORCEMENTS
    // --------------------------------------------------

    /** When a player hurts it, summons one helper (at most every 10 seconds). */
    private class SupportGoal extends Goal {
        private int lastHurtTimestamp;
        private long nextSummonTime;

        @Override
        public boolean canUse() {
            int hurtAt = getLastHurtByMobTimestamp();
            if (hurtAt == lastHurtTimestamp) return false;
            lastHurtTimestamp = hurtAt;
            return getLastHurtByMob() instanceof Player player && canAttack(player)
                    && level().getGameTime() >= nextSummonTime;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            if (!(level() instanceof ServerLevel level) || !(getLastHurtByMob() instanceof Player player)) return;
            nextSummonTime = level.getGameTime() + 200L;
            setTarget(player);
            spawnSupport(level, player);
        }
    }

    private void spawnSupport(ServerLevel level, LivingEntity target) {
        for (int attempt = 0; attempt < 12; attempt++) {
            EntityType<? extends Monster> type = SUPPORT_TYPES.get(random.nextInt(SUPPORT_TYPES.size()));
            Monster helper = type.create(level, EntitySpawnReason.REINFORCEMENT);
            if (helper == null) continue;
            BlockPos pos = blockPosition().offset(supportOffset(), Mth.nextInt(random, -2, 2), supportOffset());
            if (!canSpawnSupport(level, helper, pos)) continue;
            helper.setTarget(target);
            EventHooks.finalizeMobSpawn(helper, level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.REINFORCEMENT, null);
            if (helper.isSpawnCancelled()) return;
            level.addFreshEntityWithPassengers(helper);
            startCasting();
            return;
        }
    }

    private int supportOffset() {
        int distance = Mth.nextInt(random, 3, 10);
        return random.nextBoolean() ? distance : -distance;
    }

    private static boolean canSpawnSupport(ServerLevel level, Monster helper, BlockPos pos) {
        if (!NaturalSpawner.isValidEmptySpawnBlock(level, pos, level.getBlockState(pos), level.getFluidState(pos), helper.getType())) {
            return false;
        }
        helper.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        return !level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 4.0)
                && level.loadedAndEntityCanStandOn(pos.below(), helper)
                && level.isUnobstructed(helper)
                && !level.containsAnyLiquid(helper.getBoundingBox());
    }
}
