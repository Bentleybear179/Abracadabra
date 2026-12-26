package net.bentleybear.abracadabra.gadget;

import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Shoots a blue and an orange portal in turn, linked to each other, also across dimensions. Sneak-right-click closes both. */
public class PortalGunItem extends Item {

    private static final int COOLDOWN = 10;

    public PortalGunItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.SUCCESS;
        ItemStack gun = player.getItemInHand(hand);
        UUID id = gun.get(Gadgets.PORTAL_GUN_ID.get());
        if (id == null) {
            id = UUID.randomUUID();
            gun.set(Gadgets.PORTAL_GUN_ID.get(), id);
        }
        if (player.isSecondaryUseActive()) {
            PortalLinks.get(serverLevel.getServer()).close(id);
            gun.remove(Gadgets.ORANGE_NEXT.get());
            return InteractionResult.SUCCESS;
        }
        boolean orange = gun.getOrDefault(Gadgets.ORANGE_NEXT.get(), false);
        gun.set(Gadgets.ORANGE_NEXT.get(), !orange);
        PortalShot shot = new PortalShot(level, player, id, orange);
        shot.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.5F, 0.0F);
        level.addFreshEntity(shot);
        level.playSound(null, player.blockPosition(), SoundEvents.SHULKER_SHOOT, SoundSource.PLAYERS, 0.5F, orange ? 1.2F : 1.5F);
        player.getCooldowns().addCooldown(gun, COOLDOWN);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        boolean orange = stack.getOrDefault(Gadgets.ORANGE_NEXT.get(), false);
        tooltip.accept(Component.translatable("tooltip.abracadabra.portal_next." + (orange ? "orange" : "blue"))
                .withStyle(orange ? ChatFormatting.GOLD : ChatFormatting.BLUE));
        tooltip.accept(Component.translatable("tooltip.abracadabra.portal_close").withStyle(ChatFormatting.DARK_GRAY));
    }
}
