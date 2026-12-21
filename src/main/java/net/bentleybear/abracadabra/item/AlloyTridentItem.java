package net.bentleybear.abracadabra.item;

import net.bentleybear.abracadabra.entity.AlloyTrident;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

/** Throws an {@link AlloyTrident} instead of a vanilla one. Riptide works as normal. */
public class AlloyTridentItem extends TridentItem {

    private static final float THROW_POWER = 3.5F;

    public AlloyTridentItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        // Short taps and riptide are vanilla's.
        if (!(entity instanceof Player player) || getUseDuration(stack, entity) - remainingTime < THROW_THRESHOLD_TIME
                || EnchantmentHelper.getTridentSpinAttackStrength(stack, player) > 0.0F) {
            return super.releaseUsing(stack, level, entity, remainingTime);
        }
        if (level instanceof ServerLevel serverLevel) {
            AlloyTrident trident = Projectile.spawnProjectileFromRotation(
                    AlloyTrident::new, serverLevel, stack.consumeAndReturn(1, player), player, 0.0F, THROW_POWER, 1.0F);
            if (player.hasInfiniteMaterials()) trident.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            level.playSound(null, trident, EnchantmentHelper.pickHighestLevel(stack, EnchantmentEffectComponents.TRIDENT_SOUND)
                    .orElse(SoundEvents.TRIDENT_THROW).value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return true;
    }

    @Override
    public Projectile asProjectile(Level level, Position position, ItemStack stack, Direction direction) {
        AlloyTrident trident = new AlloyTrident(level, position.x(), position.y(), position.z(), stack.copyWithCount(1));
        trident.pickup = AbstractArrow.Pickup.ALLOWED;
        return trident;
    }
}
