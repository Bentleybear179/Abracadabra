package net.bentleybear.abracadabra.ability;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The armor upgrades: worn and switched on, each one works every tick. */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class ArmorAbilities {

    private ArmorAbilities() {
    }

    /** Night vision is topped up to this many ticks, so it never starts to flicker. */
    private static final int NIGHT_VISION_TICKS = 300;

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        Abilities helmet = ModAbilities.working(player.getItemBySlot(EquipmentSlot.HEAD));
        ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        Abilities chest = ModAbilities.working(chestStack);
        Abilities legs = ModAbilities.working(player.getItemBySlot(EquipmentSlot.LEGS));
        Abilities boots = ModAbilities.working(player.getItemBySlot(EquipmentSlot.FEET));

        // Attributes run on both sides so movement feels right straight away.
        modifier(player, Attributes.MOVEMENT_SPEED, Ability.WALK_SPEED, legs.level(Ability.WALK_SPEED) * 0.1);
        modifier(player, Attributes.MOVEMENT_SPEED, Ability.RUN_SPEED, player.isSprinting() ? legs.level(Ability.RUN_SPEED) * 0.15 : 0);
        modifier(player, NeoForgeMod.SWIM_SPEED, Ability.SWIM_SPEED, legs.level(Ability.SWIM_SPEED) * 0.5);
        modifier(player, Attributes.STEP_HEIGHT, Ability.STEP_HEIGHT, boots.isOn(Ability.STEP_HEIGHT) ? 0.5 : 0);
        modifier(player, Attributes.JUMP_STRENGTH, Ability.JUMP_BOOST, boots.level(Ability.JUMP_BOOST) * 0.1);
        modifier(player, NeoForgeMod.CREATIVE_FLIGHT, Ability.FLIGHT, chest.isOn(Ability.FLIGHT) ? 1 : 0);

        if (player.level().isClientSide()) return;

        // Elytra: the chestplate glides while the upgrade is on.
        if (chest.has(Ability.ELYTRA) && chest.isOn(Ability.ELYTRA) != chestStack.has(DataComponents.GLIDER)) {
            if (chest.isOn(Ability.ELYTRA)) {
                chestStack.set(DataComponents.GLIDER, Unit.INSTANCE);
            } else {
                chestStack.remove(DataComponents.GLIDER);
            }
        }

        MobEffectInstance nightVision = player.getEffect(MobEffects.NIGHT_VISION);
        if (helmet.isOn(Ability.NIGHT_VISION)) {
            if (nightVision == null || nightVision.endsWithin(NIGHT_VISION_TICKS - 80)) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_VISION_TICKS, 0, true, false, true));
            }
        } else if (nightVision != null && nightVision.isAmbient() && nightVision.getDuration() <= NIGHT_VISION_TICKS) {
            player.removeEffect(MobEffects.NIGHT_VISION); // ours, from before it was switched off
        }

        if (helmet.isOn(Ability.WATER_BREATHING) && player.isUnderWater()) {
            player.setAirSupply(player.getMaxAirSupply());
        }
        if (chest.isOn(Ability.LAVA_IMMUNITY) && player.isOnFire()) {
            player.clearFire();
        }
    }

    /** Lava Immunity blocks fire and lava damage; Negate Fall Damage blocks fall damage. */
    @SubscribeEvent
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getSource().is(DamageTypeTags.IS_FIRE)
                && ModAbilities.isOn(player.getItemBySlot(EquipmentSlot.CHEST), Ability.LAVA_IMMUNITY)) {
            event.setCanceled(true);
        } else if (event.getSource().is(DamageTypeTags.IS_FALL)
                && ModAbilities.isOn(player.getItemBySlot(EquipmentSlot.FEET), Ability.NEGATE_FALL_DAMAGE)) {
            event.setCanceled(true);
        }
    }

    /**
     * Players who can fly take no fall damage in vanilla, so with the Flight upgrade on the
     * fall is skipped. Deal the normal damage here instead; No Fall Damage still blocks it.
     */
    @SubscribeEvent
    static void onFlyableFall(PlayerFlyableFallEvent event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level) || player.isCreative() || player.isSpectator()
                || !ModAbilities.isOn(player.getItemBySlot(EquipmentSlot.CHEST), Ability.FLIGHT)) return;
        double power = player.fallDistance + 1.0E-6 - player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
        int damage = Mth.floor(power * event.getMultiplier() * player.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER));
        if (damage > 0) player.hurtServer(level, player.damageSources().fall(), damage);
    }

    /** Whether {@code entity} is a player in boots with this ability switched on. */
    public static boolean onBoots(Entity entity, Ability ability) {
        return entity instanceof Player player && ModAbilities.isOn(player.getItemBySlot(EquipmentSlot.FEET), ability);
    }

    /** Adds, changes or removes (amount 0) this ability's modifier, only touching the attribute when it changes. */
    private static void modifier(Player player, Holder<Attribute> attribute, Ability ability, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        Identifier id = Identifier.fromNamespaceAndPath(Abracadabra.MODID, ability.id());
        AttributeModifier current = instance.getModifier(id);
        if (amount == 0) {
            if (current != null) instance.removeModifier(id);
        } else if (current == null || current.amount() != amount) {
            AttributeModifier.Operation operation = attribute == Attributes.MOVEMENT_SPEED || attribute == NeoForgeMod.SWIM_SPEED
                    ? AttributeModifier.Operation.ADD_MULTIPLIED_BASE : AttributeModifier.Operation.ADD_VALUE;
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }
}
