package net.bentleybear.abracadabra.item;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * A smithing template that is never used up: crafting returns it, and so does the smithing table, see
 * {@link net.bentleybear.abracadabra.mixin.SmithingMenuMixin}.
 */
public class PermanentTemplateItem extends SmithingTemplateItem {

    private static final List<Identifier> GEAR_ICONS = Stream.of("helmet", "sword", "chestplate", "pickaxe", "leggings", "axe", "boots", "hoe", "shovel")
            .map(PermanentTemplateItem::icon).toList();

    /** @param texts where its texts are in the language file, up to the last dot */
    public PermanentTemplateItem(String texts, Properties properties) {
        super(Component.translatable(texts + ".applies_to").withStyle(ChatFormatting.BLUE), Component.translatable(texts + ".ingredients").withStyle(ChatFormatting.BLUE),
                Component.translatable(texts + ".base_slot_description"), Component.translatable(texts + ".additions_slot_description"),
                GEAR_ICONS, List.of(icon("ingot")), properties);
    }

    private static Identifier icon(String name) {
        return Identifier.withDefaultNamespace("container/slot/" + name);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("tooltip.abracadabra.permanent_template").withStyle(ChatFormatting.GOLD));
    }

    @Override
    public ItemStackTemplate getCraftingRemainder(ItemInstance instance) {
        ItemStack stack;
        if (instance instanceof ItemStack itemStack) stack = itemStack.copy();
        else if (instance instanceof ItemStackTemplate template) stack = template.create();
        else return null;
        stack.setCount(1);
        return ItemStackTemplate.fromNonEmptyStack(stack);
    }
}
