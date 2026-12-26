package net.bentleybear.abracadabra.gadget;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** A wand with a few settings; sneak and right-click the air to switch between them. */
abstract class WandItem extends Item {

    private final String settingKey;
    private final int[] settings;

    /** {@code settingKey} names what the settings change, as in "Distance: %s". The highest one is the default. */
    WandItem(Properties properties, String settingKey, int... settings) {
        super(properties);
        this.settingKey = "message.abracadabra." + settingKey;
        this.settings = settings;
    }

    int setting(ItemStack wand) {
        return settings[index(wand)];
    }

    private int index(ItemStack wand) {
        return Math.min(settings.length - 1, wand.getOrDefault(Gadgets.WAND_SETTING.get(), settings.length - 1));
    }

    @Override
    public final InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack wand = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            wand.set(Gadgets.WAND_SETTING.get(), (index(wand) + 1) % settings.length);
            if (player instanceof ServerPlayer) player.sendOverlayMessage(Component.translatable(settingKey, setting(wand)));
            player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.3F, 1.0F);
            return InteractionResult.SUCCESS;
        }
        return cast(level, player, wand);
    }

    /** Right-click in the air, not sneaking. */
    InteractionResult cast(Level level, Player player, ItemStack wand) {
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable(settingKey, setting(stack)).withStyle(ChatFormatting.GREEN));
        tooltip.accept(Component.translatable("tooltip.abracadabra.wand_setting").withStyle(ChatFormatting.DARK_GRAY));
    }
}
