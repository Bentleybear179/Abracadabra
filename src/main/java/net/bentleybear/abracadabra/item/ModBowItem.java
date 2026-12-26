package net.bentleybear.abracadabra.item;

import java.util.List;

import net.bentleybear.abracadabra.ability.BowAbilities;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import net.neoforged.neoforge.event.EventHooks;

/**
 * The Allthemodium bow. Drawing past a full pull keeps adding power, up to
 * double a vanilla bow's, and arrows leave much faster.
 */
public class ModBowItem extends BowItem {

    private static final float MAX_POWER = 2.0F;
    private static final float VELOCITY = 5.0F;

    public ModBowItem(Properties properties) {
        super(properties);
    }

    private static float power(int timeHeld) {
        float pow = timeHeld / 20.0F;
        return Math.min((pow * pow + pow * 2.0F) / 3.0F, MAX_POWER);
    }

    /** Vanilla's release, with {@link #power} and {@link #VELOCITY} in place of its fixed values. */
    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        if (!(entity instanceof Player player)) return false;
        ItemStack projectile = player.getProjectile(stack);
        if (projectile.isEmpty()) return false;

        int timeHeld = EventHooks.onArrowLoose(stack, level, player, getUseDuration(stack, entity) - remainingTime);
        float pow = power(timeHeld);
        if (timeHeld < 0 || pow < 0.1F) return false;

        List<ItemStack> arrows = draw(stack, projectile, player);
        if (level instanceof ServerLevel serverLevel && !arrows.isEmpty()) {
            shoot(serverLevel, player, player.getUsedItemHand(), stack, arrows, pow * VELOCITY, 1.0F, pow >= 1.0F, null);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS,
                1.0F, 1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + pow * 0.5F);
        player.awardStat(Stats.ITEM_USED.get(this));
        return true;
    }

    @Override
    public int getDefaultProjectileRange() {
        return 85;
    }

    /** Upgrades such as Homing and Splash change the arrow. */
    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack projectile, ItemStack weapon) {
        return BowAbilities.upgrade(super.customArrow(arrow, projectile, weapon), weapon);
    }
}
