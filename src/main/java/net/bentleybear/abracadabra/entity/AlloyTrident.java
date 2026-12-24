package net.bentleybear.abracadabra.entity;

import java.util.Comparator;

import net.bentleybear.abracadabra.registry.ModEquipment;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The thrown Alloy Trident. Every hit deals 75 damage and calls down
 * lightning, then the trident flies on to the nearest visible monster within
 * 20 blocks. After five extra targets, or when none is left, it returns to
 * its thrower as if it had Loyalty III.
 *
 * ThrownTrident's private fields used here are opened up in
 * META-INF/accesstransformer.cfg.
 */
public class AlloyTrident extends ThrownTrident {

    private static final float DAMAGE = 75.0F;
    private static final int MAX_CHAINS = 5;
    private static final double CHAIN_RANGE = 20.0;
    private static final byte RETURN_LOYALTY = 3;

    private int chains;

    public AlloyTrident(EntityType<? extends AlloyTrident> type, Level level) {
        super(type, level);
    }

    public AlloyTrident(Level level, double x, double y, double z, ItemStack stack) {
        this(ModEntities.ALLOY_TRIDENT.get(), level);
        setPos(x, y, z);
        setPickupItemStack(stack.copy());
        entityData.set(ID_LOYALTY, loyalty(stack));
        entityData.set(ID_FOIL, stack.hasFoil());
    }

    public AlloyTrident(Level level, LivingEntity owner, ItemStack stack) {
        this(level, owner.getX(), owner.getEyeY() - 0.1F, owner.getZ(), stack);
        setOwner(owner);
    }

    private byte loyalty(ItemStack stack) {
        return level() instanceof ServerLevel level
                ? (byte) Math.clamp(EnchantmentHelper.getTridentReturnToOwnerAcceleration(level, stack, this), 0, 127)
                : 0;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        super.onHitEntity(hit); // vanilla's 8 damage, knockback, enchantments and bounce
        if (!(level() instanceof ServerLevel level)) return;

        // Hurting again within the target's damage cooldown only adds the difference,
        // so the total is DAMAGE rather than DAMAGE + 8.
        Entity owner = getOwner();
        DamageSource source = damageSources().trident(this, owner == null ? this : owner);
        target.hurtServer(level, source, EnchantmentHelper.modifyDamage(level, getWeaponItem(), target, source, DAMAGE));

        // A real bolt would also strike the dropped items and destroy them, so the bolt is
        // only for show and the lightning hits the target alone.
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.snapTo(target.position());
            if (owner instanceof ServerPlayer player) bolt.setCause(player);
            level.addFreshEntity(bolt);
            if (target.isAlive()) target.thunderHit(level, bolt);
        }

        Monster next = chains++ >= MAX_CHAINS ? null : level
                .getEntitiesOfClass(Monster.class, getBoundingBox().inflate(CHAIN_RANGE),
                        monster -> monster != target && monster.isAlive() && monster.hasLineOfSight(this))
                .stream().min(Comparator.comparingDouble(monster -> distanceToSqr(monster))).orElse(null);
        if (next == null) {
            entityData.set(ID_LOYALTY, (byte) Math.max(entityData.get(ID_LOYALTY), RETURN_LOYALTY));
        } else {
            dealtDamage = false;
            Vec3 aim = next.getBoundingBox().getCenter().subtract(position());
            shoot(aim.x, aim.y, aim.z, 2.5F, 0.0F);
        }
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModEquipment.EQUIPMENT.get("alloy_trident").get());
    }
}
