package net.bentleybear.abracadabra.item;

import java.text.NumberFormat;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** A compressed block's item. Its tooltip shows how many base blocks it holds. */
public class CompressedBlockItem extends BlockItem {

    private final long baseBlocks;

    public CompressedBlockItem(Block block, Properties properties, int level) {
        super(block, properties);
        long count = 1;
        for (int i = 0; i < level; i++) count *= 9;
        this.baseBlocks = count;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("tooltip.abracadabra.compressed",
                NumberFormat.getInstance().format(baseBlocks)).withStyle(ChatFormatting.GRAY));
    }
}
