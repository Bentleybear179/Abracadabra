package net.bentleybear.abracadabra.gadget;

import java.util.function.Consumer;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Carry it when you die and you respawn with it, bound to that place. Hold right-click to go back there, once. */
@EventBusSubscriber(modid = Abracadabra.MODID)
public class DeathRecallTotemItem extends Item {

    private static final int USE_TICKS = 30;
    private static final String SAVED = Abracadabra.MODID + ":death_recall";

    public DeathRecallTotemItem(Properties properties) {
        super(properties);
    }

    /** After everything that could still cancel the death. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!(stack.getItem() instanceof DeathRecallTotemItem) || stack.has(Gadgets.DEATH_POINT.get())) continue;
            stack.shrink(1);
            // Not into the void.
            BlockPos at = player.blockPosition().atY(Math.max(player.getBlockY(), player.level().getMinY()));
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, GlobalPos.of(player.level().dimension(), at))
                    .ifSuccess(tag -> player.getPersistentData().put(SAVED, tag));
            return;
        }
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        var saved = event.getOriginal().getPersistentData().get(SAVED);
        if (saved == null) return;
        GlobalPos.CODEC.parse(NbtOps.INSTANCE, saved).ifSuccess(point -> {
            ItemStack totem = new ItemStack(Gadgets.TOTEM_OF_DEATH_RECALL.get());
            totem.set(Gadgets.DEATH_POINT.get(), point);
            event.getEntity().getInventory().add(totem);
        });
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).has(Gadgets.DEATH_POINT.get())) return InteractionResult.PASS;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        GlobalPos point = stack.get(Gadgets.DEATH_POINT.get());
        if (point == null || !(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) return stack;
        ServerLevel target = serverLevel.getServer().getLevel(point.dimension());
        if (target == null) return stack;
        player.teleport(new TeleportTransition(target, Vec3.atBottomCenterOf(point.pos()), Vec3.ZERO, player.getYRot(), player.getXRot(),
                TeleportTransition.PLACE_PORTAL_TICKET));
        player.resetFallDistance();
        target.playSound(null, point.pos(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.0F);
        stack.consume(1, player);
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_TICKS;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(Gadgets.DEATH_POINT.get()) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        GlobalPos point = stack.get(Gadgets.DEATH_POINT.get());
        tooltip.accept(point == null ? Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY)
                : Component.translatable("tooltip.abracadabra.death_point", point.pos().toShortString(), point.dimension().identifier().getPath())
                        .withStyle(ChatFormatting.DARK_PURPLE));
    }
}
