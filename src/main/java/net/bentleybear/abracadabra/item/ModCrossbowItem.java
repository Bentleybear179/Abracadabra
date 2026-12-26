package net.bentleybear.abracadabra.item;

import net.bentleybear.abracadabra.ability.BowAbilities;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.Level;

/**
 * The Unobtainium crossbow: loads in 0.75s instead of 1.25s and shoots about
 * half as fast again as a vanilla crossbow.
 */
public class ModCrossbowItem extends CrossbowItem {

    /** Vanilla charge time divided by this one: 1.25s / 0.75s. */
    private static final int SPEED_UP_NUMERATOR = 5;
    private static final int SPEED_UP_DENOMINATOR = 3;

    public ModCrossbowItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ChargedProjectiles loaded = stack.get(DataComponents.CHARGED_PROJECTILES);
        if (loaded == null || loaded.isEmpty()) return super.use(level, player, hand);
        performShooting(level, player, hand, stack, loaded.contains(Items.FIREWORK_ROCKET) ? 2.4F : 4.6F, 1.0F, null);
        return InteractionResult.CONSUME;
    }

    /** Makes vanilla's charging logic see more time passed than really has. */
    private int faster(ItemStack stack, LivingEntity entity, int remaining) {
        int duration = getUseDuration(stack, entity);
        return duration - (duration - remaining) * SPEED_UP_NUMERATOR / SPEED_UP_DENOMINATOR;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        super.onUseTick(level, entity, stack, faster(stack, entity, remaining));
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        return super.releaseUsing(stack, level, entity, faster(stack, entity, remaining));
    }

    /** Upgrades such as Homing and Splash change the arrow. */
    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack projectile, ItemStack weapon) {
        return BowAbilities.upgrade(super.customArrow(arrow, projectile, weapon), weapon);
    }
}
