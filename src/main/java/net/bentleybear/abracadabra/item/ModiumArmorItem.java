package net.bentleybear.abracadabra.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorType;

/**
 * Allthemodium-family armor. Each piece is unbreakable, fire resistant and keeps
 * piglins neutral, plus one worn effect:
 * helmet - endless air, clears blindness and darkness;
 * chestplate - clears freezing;
 * leggings - clears wither and poison, dolphin's grace in water;
 * boots - walk on powder snow.
 */
public class ModiumArmorItem extends Item {

    private final ArmorType armorType;

    public ModiumArmorItem(Item.Properties properties, ArmorType armorType) {
        super(properties
                .fireResistant()
                .rarity(Rarity.EPIC)
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE));
        this.armorType = armorType;
    }

    private static EquipmentSlot slotFor(ArmorType type) {
        return switch (type) {
            case HELMET -> EquipmentSlot.HEAD;
            case CHESTPLATE -> EquipmentSlot.CHEST;
            case LEGGINGS -> EquipmentSlot.LEGS;
            case BOOTS -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);

        if (!(entity instanceof ServerPlayer player) || slot != slotFor(armorType)) {
            return;
        }

        switch (armorType) {
            case HELMET -> {
                player.setAirSupply(player.getMaxAirSupply());
                if (player.tickCount % 20 == 0) {
                    player.removeEffect(MobEffects.BLINDNESS);
                    player.removeEffect(MobEffects.DARKNESS);
                }
            }
            case CHESTPLATE -> player.clearFreeze();
            case LEGGINGS -> {
                if (player.tickCount % 20 == 0) {
                    player.removeEffect(MobEffects.WITHER);
                    player.removeEffect(MobEffects.POISON);
                    if (player.isInWater()) {
                        player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 100, 0));
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    public boolean makesPiglinsNeutral(ItemStack stack, LivingEntity wearer) {
        return true;
    }

    @Override
    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
        return armorType == ArmorType.BOOTS;
    }
}
