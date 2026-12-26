package net.bentleybear.abracadabra.gadget;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.StreamSupport;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Turns the mob you right-click into a random other one: animals into animals, monsters into monsters.
 * Sneak-right-click a mob to make the wand always turn mobs into its kind, and the air to forget it.
 */
@EventBusSubscriber(modid = Abracadabra.MODID)
public class PolymorphicWandItem extends Item {

    private static final int COOLDOWN = 60;
    private static final int TARGET_COOLDOWN = 600;

    public PolymorphicWandItem(Properties properties) {
        super(properties);
    }

    /** Runs before the mob's own reaction, so that it works on villagers and horses too. */
    @SubscribeEvent
    static void onInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack wand = event.getItemStack();
        if (!(wand.getItem() instanceof PolymorphicWandItem) || !(event.getTarget() instanceof Mob mob)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        Player player = event.getEntity();
        if (!(event.getLevel() instanceof ServerLevel level) || player.isSpectator()) return;

        if (kind(mob) == null || mob instanceof OwnableEntity pet && pet.getOwnerReference() != null) {
            player.sendOverlayMessage(Component.translatable("message.abracadabra.polymorph_invalid"));
        } else if (player.isSecondaryUseActive()) {
            wand.set(Gadgets.POLYMORPH_TARGET.get(), mob.getType());
            player.sendOverlayMessage(Component.translatable("message.abracadabra.polymorph_target", mob.getType().getDescription()));
        } else if (!player.getCooldowns().isOnCooldown(wand)) {
            EntityType<?> target = wand.get(Gadgets.POLYMORPH_TARGET.get());
            if (change(level, mob, target != null ? target : random(mob))) {
                player.getCooldowns().addCooldown(wand, target != null ? TARGET_COOLDOWN : COOLDOWN);
            }
        }
    }

    private static TagKey<EntityType<?>> kind(Mob mob) {
        return mob.is(Gadgets.POLYMORPH_PEACEFUL) ? Gadgets.POLYMORPH_PEACEFUL : mob.is(Gadgets.POLYMORPH_HOSTILE) ? Gadgets.POLYMORPH_HOSTILE : null;
    }

    private static EntityType<?> random(Mob mob) {
        List<EntityType<?>> choices = StreamSupport.stream(BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(kind(mob)).spliterator(), false)
                .<EntityType<?>>map(Holder::value).filter(type -> type != mob.getType()).toList();
        return choices.isEmpty() ? mob.getType() : choices.get(mob.getRandom().nextInt(choices.size()));
    }

    private static boolean change(ServerLevel level, Mob old, EntityType<?> type) {
        if (type == old.getType() || !(type.create(level, EntitySpawnReason.CONVERSION) instanceof Mob mob)) return false;
        mob.snapTo(old.getX(), old.getY(), old.getZ(), old.getYRot(), old.getXRot());
        EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(old.blockPosition()), EntitySpawnReason.CONVERSION, null);
        mob.setCustomName(old.getCustomName());
        if (old.isPersistenceRequired()) mob.setPersistenceRequired();
        if (!level.addFreshEntity(mob)) return false;
        old.ejectPassengers();
        old.dropLeash();
        old.discard();
        level.sendParticles(ParticleTypes.WHITE_SMOKE, mob.getX(), mob.getEyeY(), mob.getZ(), 20, 0.25, 0.2, 0.25, 0);
        level.playSound(null, mob.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.5F, 0.75F);
        return true;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack wand = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || !wand.has(Gadgets.POLYMORPH_TARGET.get())) return InteractionResult.PASS;
        wand.remove(Gadgets.POLYMORPH_TARGET.get());
        if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.abracadabra.polymorph_random"));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        EntityType<?> target = stack.get(Gadgets.POLYMORPH_TARGET.get());
        tooltip.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.accept((target == null ? Component.translatable("message.abracadabra.polymorph_random")
                : Component.translatable("message.abracadabra.polymorph_target", target.getDescription())).withStyle(ChatFormatting.GREEN));
        tooltip.accept(Component.translatable("tooltip.abracadabra.polymorph_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
