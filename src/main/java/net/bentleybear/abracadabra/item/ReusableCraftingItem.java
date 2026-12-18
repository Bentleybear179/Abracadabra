package net.bentleybear.abracadabra.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * An ordinary crafting ingredient that is returned unchanged after crafting.
 */
public class ReusableCraftingItem extends Item {

    public ReusableCraftingItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStackTemplate getCraftingRemainder(ItemInstance instance) {

        ItemStack stack;

        if (instance instanceof ItemStack itemStack) {
            stack = itemStack.copy();
        } else if (instance instanceof ItemStackTemplate template) {
            stack = template.create();
        } else {
            return null;
        }

        // Return one undamaged copy of the ingredient.
        stack.setCount(1);

        return ItemStackTemplate.fromNonEmptyStack(stack);
    }
}