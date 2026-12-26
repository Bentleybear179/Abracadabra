package net.bentleybear.abracadabra.furnace;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Something to right-click a furnace with. It acts before the furnace opens. */
abstract class FurnaceToolItem extends Item {

    FurnaceToolItem(Properties properties) {
        super(properties);
    }

    /** Whether it does something to this block, for the click on the client. */
    abstract boolean works(Level level, BlockPos pos, Player player, ItemStack stack);

    abstract void use(ServerLevel level, BlockPos pos, Player player, ItemStack stack);

    @Override
    public final InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.mayBuild() || !works(context.getLevel(), context.getClickedPos(), player, stack)) return InteractionResult.PASS;
        if (context.getLevel() instanceof ServerLevel level) use(level, context.getClickedPos(), player, stack);
        return InteractionResult.SUCCESS;
    }

    /** How many lines of help the item has: its id with .1, .2 and so on. */
    int helpLines() {
        return 1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        for (int i = 1; i <= helpLines(); i++) tooltip.accept(Component.translatable(helpKey() + "." + i).withStyle(ChatFormatting.GRAY));
    }

    String helpKey() {
        return getDescriptionId().replaceFirst("^item", "tooltip");
    }
}
