package net.bentleybear.abracadabra.furnace;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Copies one furnace's settings to others. */
public class SettingsLinkerItem extends FurnaceToolItem {

    SettingsLinkerItem(Properties properties) {
        super(properties);
    }

    @Override
    boolean works(Level level, BlockPos pos, Player player, ItemStack stack) {
        return level.getBlockState(pos).getBlock() instanceof TierFurnaceBlock;
    }

    @Override
    void use(ServerLevel level, BlockPos pos, Player player, ItemStack stack) {
        if (!(level.getBlockEntity(pos) instanceof TierFurnaceEntity furnace)) return;
        List<Integer> settings = stack.get(Furnaces.SETTINGS.get());
        String message;
        if (!player.isSecondaryUseActive()) {
            stack.set(Furnaces.SETTINGS.get(), furnace.settings());
            message = "copied";
        } else if (settings == null) {
            message = "empty";
        } else {
            furnace.setSettings(settings);
            message = "applied";
        }
        player.sendOverlayMessage(Component.translatable("message.abracadabra.furnace_settings_linker." + message));
    }

    @Override
    int helpLines() {
        return 2;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        List<Integer> settings = stack.get(Furnaces.SETTINGS.get());
        if (settings == null) return;
        for (FurnaceSetting setting : FurnaceSetting.values()) {
            if (setting.ordinal() >= settings.size()) break;
            tooltip.accept(Component.translatable("machine_setting.abracadabra.line", setting.title(), setting.valueName(settings.get(setting.ordinal())))
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
