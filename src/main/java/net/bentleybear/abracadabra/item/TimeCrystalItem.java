package net.bentleybear.abracadabra.item;

import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

/** Carrying a time crystal now and then speeds you up or slows you down. Time Protection stops it. */
public class TimeCrystalItem extends Item {

    private static final float CHANCE = 0.005F;

    public TimeCrystalItem(Properties properties) {
        super(properties);
    }

    /** Whether a Time Protection chestplate shields this entity from time effects. */
    public static boolean isProtected(LivingEntity entity) {
        return ModAbilities.isOn(entity.getItemBySlot(EquipmentSlot.CHEST), Ability.TIME_PROTECTION);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (level.getRandom().nextFloat() < CHANCE && owner instanceof LivingEntity entity) distort(level, entity);
    }

    /** Speeds an entity up or slows it down for five seconds, never both at once. */
    public static void distort(ServerLevel level, LivingEntity entity) {
        if (isProtected(entity) || entity.hasEffect(MobEffects.SPEED) || entity.hasEffect(MobEffects.SLOWNESS)) return;
        entity.addEffect(new MobEffectInstance(level.getRandom().nextBoolean() ? MobEffects.SPEED : MobEffects.SLOWNESS, 100, 4, false, false));
    }
}
