package net.bentleybear.abracadabra.buildinggadgets.common.items;

import net.bentleybear.abracadabra.buildinggadgets.client.screen.ScreenOpener;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public class TemplateItem extends Item {
    public TemplateItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
        super.appendHoverText(stack, context, display, tooltip, flagIn);
        String templateName = GadgetNBT.getTemplateName(stack);
        if (!templateName.isEmpty()) {
            tooltip.accept(Component.translatable("building_gadgets.abracadabra.templatename", templateName).withStyle(ChatFormatting.AQUA));
        }
    }

    @Override
    public InteractionResult use(Level worldIn, Player playerIn, InteractionHand handIn) {
        if (!playerIn.isShiftKeyDown()) {
            return super.use(worldIn, playerIn, handIn);
        }

        if (worldIn.isClientSide()) {
            ScreenOpener.openMaterialList(playerIn.getItemInHand(handIn));
        }

        return super.use(worldIn, playerIn, handIn);
    }
}
