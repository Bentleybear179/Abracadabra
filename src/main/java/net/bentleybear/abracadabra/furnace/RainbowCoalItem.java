package net.bentleybear.abracadabra.furnace;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import org.jspecify.annotations.Nullable;

/** Fuel that wears out like a tool instead of burning up at once. */
public class RainbowCoalItem extends Item {

    RainbowCoalItem(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable ItemStackTemplate getCraftingRemainder(ItemInstance instance) {
        ItemStack stack = instance instanceof ItemStack item ? item.copyWithCount(1) : new ItemStack(this);
        stack.setDamageValue(stack.getDamageValue() + 1);
        return stack.getDamageValue() >= stack.getMaxDamage() ? null : ItemStackTemplate.fromNonEmptyStack(stack);
    }
}
