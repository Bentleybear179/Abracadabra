
package net.bentleybear.abracadabra.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

public class ReusableHammerItem extends Item {

    private final boolean damageOnCraft;

    public ReusableHammerItem(Properties properties) {
        this(properties, true);
    }

    public ReusableHammerItem(Properties properties, boolean damageOnCraft) {
        super(properties);
        this.damageOnCraft = damageOnCraft;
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

        if (damageOnCraft && stack.isDamageableItem()) {
            stack.setDamageValue(stack.getDamageValue() + 1);

            // Break the hammer when its durability is exhausted.
            if (stack.getDamageValue() >= stack.getMaxDamage()) {
                return null;
            }
        }

        stack.setCount(1);
        return ItemStackTemplate.fromNonEmptyStack(stack);
    }
}
