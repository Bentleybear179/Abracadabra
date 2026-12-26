package net.bentleybear.abracadabra.furnace;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** A furnace's item, which tells how fast it is. */
public class FurnaceItem extends BlockItem {

    private final FurnaceTier tier;

    FurnaceItem(TierFurnaceBlock block, Properties properties) {
        super(block, properties);
        tier = block.tier;
    }

    /** Ticks as seconds, without trailing zeros. */
    public static String seconds(int ticks) {
        return java.math.BigDecimal.valueOf(ticks).divide(java.math.BigDecimal.valueOf(20)).stripTrailingZeros().toPlainString();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("tooltip.abracadabra.furnace.speed", seconds(tier.cookTime)).withStyle(ChatFormatting.GRAY));
        if (tier.batch > 1) tooltip.accept(Component.translatable("tooltip.abracadabra.furnace.batch", tier.batch).withStyle(ChatFormatting.GRAY));
        if (tier != FurnaceTier.RAINBOW) return;
        tooltip.accept(Component.translatable("tooltip.abracadabra.rainbow_furnace.power", String.format("%,d", TierFurnaceEntity.RAINBOW_POWER)).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.abracadabra.rainbow_furnace.condition").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.abracadabra.rainbow_furnace.hint").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }
}
