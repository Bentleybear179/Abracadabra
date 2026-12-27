package net.bentleybear.abracadabra.ability;

import net.minecraft.world.phys.HitResult;
import net.minecraft.world.item.BlockItem;
import net.bentleybear.abracadabra.gadget.WandItem;
import net.bentleybear.abracadabra.item.GemToolItem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.gadget.WandAbilities;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Abilities used with a key, each followed by a cooldown. Ore Scanner draws on the client (OreScanner). */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class ActiveAbilities {

    private ActiveAbilities() {
    }

    /** Uses an active ability on the item in a slot, if it is installed, on and off cooldown. */
    public static void activate(ServerPlayer player, ItemStack stack, Ability ability) {
        if (!ability.usedWithKey() || !ModAbilities.isOn(stack, ability)) return;
        if (ability.isWandAbility()) {
            WandAbilities.use(player, stack, ability);
            return;
        }
        ServerLevel level = player.level();
        int left = ModAbilities.cooldownLeft(stack, ability, level.getGameTime());
        if (left > 0) {
            player.sendOverlayMessage(Component.translatable("message.abracadabra.cooldown", ability.displayName(), (left + 19) / 20)
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (ability == Ability.EPIC_ARROW) {
            // The cooldown starts when the arrow is shot (BowAbilities).
            if (stack.has(ModAbilities.EPIC_READY.get())) return;
            stack.set(ModAbilities.EPIC_READY.get(), Unit.INSTANCE);
            level.playSound(null, player.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 1.0F, 0.5F);
            player.sendOverlayMessage(Component.translatable("message.abracadabra.epic_ready").withStyle(ChatFormatting.GOLD));
            return;
        }
        if (use(player, level, ability)) {
            ModAbilities.startCooldown(stack, ability, level.getGameTime());
            GemToolItem.payForAbility(stack, player, GemToolItem.POWER_PER_SCAN);
        }
    }

    /**
     * Uses what is set to right-click on a tool in the main hand. Not while it is on cooldown, or when the click is
     * for the other hand: a block to place, or a shield, food and the like. Runs on both sides.
     */
    static boolean rightClick(Player player, ItemStack tool) {
        if (tool.getItem() instanceof WandItem) return false; // see there
        ItemStack other = player.getOffhandItem();
        if (other.getUseDuration(player) > 0 || other.getItem() instanceof BlockItem
                && player.pick(player.blockInteractionRange(), 1.0F, false).getType() == HitResult.Type.BLOCK) return false;
        boolean used = false;
        for (Ability ability : ModAbilities.get(tool).settings().keySet()) {
            if (!ModAbilities.usedBy(tool, ability, ModAbilities.RIGHT_CLICK)
                    || ModAbilities.cooldownLeft(tool, ability, player.level().getGameTime()) > 0) continue;
            used = true;
            if (player instanceof ServerPlayer serverPlayer) activate(serverPlayer, tool, ability);
            else ModAbilities.showScan.accept(player, ability);
        }
        return used;
    }

    /** Does the ability's effect; false if there was nothing to do, so no cooldown starts. */
    private static boolean use(ServerPlayer player, ServerLevel level, Ability ability) {
        switch (ability) {
            case DEBUFF_REMOVER -> {
                boolean any = false;
                for (MobEffectInstance effect : new ArrayList<>(player.getActiveEffects())) {
                    if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                        any |= player.removeEffect(effect.getEffect());
                    }
                }
                return any;
            }
            case INVULNERABILITY -> {
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 4));
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.5F);
                return true;
            }
            case EXTINGUISH -> {
                player.clearFire();
                for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-5, -3, -5), player.blockPosition().offset(5, 3, 5))) {
                    if (level.getBlockState(pos).is(BlockTags.FIRE)) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
                level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.0F);
                return true;
            }
            case DECOY -> {
                // Turn invisible and make nearby mobs forget you; until it ends, mobs can't pick you as a target.
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, DECOY_TICKS, 0, false, false, true));
                DECOYED.put(player.getUUID(), level.getGameTime() + DECOY_TICKS);
                for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24), mob -> mob.getTarget() == player)) {
                    mob.setTarget(null);
                }
                level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 1, player.getZ(), 30, 0.5, 1, 0.5, 0.05);
                return true;
            }
            case GROUND_STOMP -> {
                pushMobs(player, level, 5, 4.0F, 1.5, 0.3);
                level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY(), player.getZ(), 4, 1.5, 0.1, 1.5, 0);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6F, 1.4F);
                return true;
            }
            case EARTHQUAKE -> {
                pushMobs(player, level, 8, 10.0F, 0.8, 0.9);
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY(), player.getZ(), 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY(), player.getZ(), 40, 4, 0.2, 4, 0.02);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
                return true;
            }
            case CAUTERIZE_WOUNDS -> {
                if (player.getHealth() >= player.getMaxHealth()) return false;
                player.setHealth(player.getMaxHealth());
                level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
                return true;
            }
            case GLOWING -> {
                List<Mob> mobs = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(20));
                mobs.forEach(mob -> mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200)));
                if (mobs.isEmpty()) return false;
                level.playSound(null, player.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 1.0F, 1.0F);
                return true;
            }
            case STUPEFY -> {
                if (!(BowAbilities.lookedAt(player, 32, entity -> entity instanceof Mob) instanceof Mob mob)) return false;
                STUPEFIED.values().removeIf(stupefied -> level.getGameTime() >= stupefied.until());
                STUPEFIED.put(mob.getUUID(), new Stupefied(player.getUUID(), level.getGameTime() + STUPEFY_TICKS));
                mob.setTarget(null);
                level.sendParticles(ParticleTypes.WHITE_SMOKE, mob.getX(), mob.getEyeY(), mob.getZ(), 20, 0.25, 0.2, 0.25, 0);
                level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.5F, 0.75F);
                return true;
            }
            case NO_AI -> {
                List<Mob> mobs = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(5), mob -> !mob.isNoAi()
                        && !mob.is(NO_AI_DENY) && !(mob instanceof TamableAnimal pet && pet.isTame()));
                if (mobs.isEmpty()) return false;
                for (Mob mob : mobs) {
                    mob.setNoAi(true);
                    level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getEyeY(), mob.getZ(), 20, 0.25, 0.2, 0.25, 0);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.5F);
                return true;
            }
            case ORE_SCANNER, MOB_SCANNER -> {
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static final int DECOY_TICKS = 200;
    /** Players using Decoy, and the game time it ends. */
    private static final Map<UUID, Long> DECOYED = new HashMap<>();

    /** Bosses and other mobs No AI can't freeze. */
    private static final TagKey<EntityType<?>> NO_AI_DENY =
            TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Abracadabra.MODID, "no_ai_deny"));

    private static final int STUPEFY_TICKS = 200;
    /** Stupefied mobs, by their id: who they can't target, and the game time it ends. */
    private static final Map<UUID, Stupefied> STUPEFIED = new HashMap<>();

    private record Stupefied(UUID player, long until) {
    }

    /**
     * Mobs can't target a player while their Decoy lasts. A stupefied mob can't target whoever
     * stupefied it, and Mind Fog cuts the range at which mobs notice its wearer.
     */
    @SubscribeEvent
    static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getNewAboutToBeSetTarget() instanceof Player player)) return;
        LivingEntity mob = event.getEntity();
        Stupefied stupefied = STUPEFIED.get(mob.getUUID());
        if (stupefied != null && player.level().getGameTime() >= stupefied.until()) {
            STUPEFIED.remove(mob.getUUID());
        } else if (stupefied != null && stupefied.player().equals(player.getUUID())) {
            event.setCanceled(true);
            return;
        }
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (ModAbilities.isOn(helmet, Ability.MIND_FOG)) {
            // A third of the normal range for allthemodium, a quarter for vibranium, a fifth for unobtainium.
            double range = mob.getAttributes().hasAttribute(Attributes.FOLLOW_RANGE) ? mob.getAttributeValue(Attributes.FOLLOW_RANGE) : 16;
            if (mob.distanceTo(player) > range / (GearKind.tier(helmet) + 1)) {
                event.setCanceled(true);
                return;
            }
        }
        Long until = DECOYED.get(player.getUUID());
        if (until == null) return;
        if (player.level().getGameTime() < until) {
            event.setCanceled(true);
        } else {
            DECOYED.remove(player.getUUID());
        }
    }

    /** Hurts hostile mobs within {@code radius} and throws them away from (and up off) the ground. */
    private static void pushMobs(ServerPlayer player, ServerLevel level, double radius, float damage, double push, double lift) {
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                e -> e instanceof Enemy && e.isAlive())) {
            mob.hurtServer(level, player.damageSources().playerAttack(player), damage);
            mob.knockback(push, player.getX() - mob.getX(), player.getZ() - mob.getZ(), player.damageSources().playerAttack(player), damage);
            mob.setDeltaMovement(mob.getDeltaMovement().add(0, lift, 0));
            mob.needsSync = true;
        }
    }

    /** Death Protection: like a totem of undying, then a 5 minute cooldown. */
    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level)) return;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!ModAbilities.isOn(chest, Ability.DEATH_PROTECTION)
                || ModAbilities.cooldownLeft(chest, Ability.DEATH_PROTECTION, level.getGameTime()) > 0) return;
        event.setCanceled(true);
        player.setHealth(player.getMaxHealth() / 2);
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
        level.broadcastEntityEvent(player, EntityEvent.PROTECTED_FROM_DEATH);
        ModAbilities.startCooldown(chest, Ability.DEATH_PROTECTION, level.getGameTime());
    }
}
