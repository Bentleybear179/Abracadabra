package net.bentleybear.abracadabra.item;

import java.util.List;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/** Food values and on-eat effects for Abracadabra's edible items. */
public final class ModFoods {

    private ModFoods() {
    }

    public static final FoodProperties ALLTHEMODIUM_APPLE = new FoodProperties.Builder()
            .nutrition(20)
            .saturationModifier(2.0F)
            .alwaysEdible()
            .build();

    public static final Consumable ALLTHEMODIUM_APPLE_EFFECTS = Consumables.defaultFood()
            .consumeSeconds(0.8F)
            .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                    new MobEffectInstance(MobEffects.RESISTANCE, 300, 1),
                    new MobEffectInstance(MobEffects.REGENERATION, 600, 1),
                    new MobEffectInstance(MobEffects.ABSORPTION, 600, 1),
                    new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 1))))
            .build();

    public static final FoodProperties ALLTHEMODIUM_CARROT = new FoodProperties.Builder()
            .nutrition(40)
            .saturationModifier(4.0F)
            .alwaysEdible()
            .build();

    public static final Consumable ALLTHEMODIUM_CARROT_EFFECTS = Consumables.defaultFood()
            .consumeSeconds(0.3F)
            .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                    new MobEffectInstance(MobEffects.REGENERATION, 600, 1),
                    new MobEffectInstance(MobEffects.ABSORPTION, 600, 1),
                    new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 1))))
            .build();

    public static final FoodProperties SOUL_BERRIES = new FoodProperties.Builder()
            .nutrition(5)
            .saturationModifier(4.0F)
            .alwaysEdible()
            .build();

    public static final Consumable SOUL_BERRIES_EFFECTS = Consumables.defaultFood()
            .consumeSeconds(1.2F)
            .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                    new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 1))))
            .build();
}
