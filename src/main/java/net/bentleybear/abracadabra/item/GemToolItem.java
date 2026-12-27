package net.bentleybear.abracadabra.item;

import java.util.function.Consumer;

import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.gadget.Gadgets;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import org.jspecify.annotations.Nullable;

/** A ruby, sapphire or peridot tool. It wears out, unless it has the FE upgrade and power left. */
public class GemToolItem extends Item {

    public static final int CAPACITY = 100_000;
    /** Power instead of one point of durability. */
    public static final int POWER_PER_USE = 50;

    public GemToolItem(Properties properties) {
        super(properties);
    }

    public static int power(ItemStack stack) {
        return stack.getOrDefault(Gadgets.WAND_POWER.get(), 0);
    }

    /** Whether it is about to break: with one more use it does. */
    public static boolean onLastUse(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1
                && !(ModAbilities.isOn(stack, Ability.FE_POWER) && power(stack) >= 2 * POWER_PER_USE);
    }

    /** Pays with power for as much of the damage as there is power for. The rest wears the tool out as usual. */
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<ItemStack> onBroken) {
        int power = power(stack);
        if (amount <= 0 || power < POWER_PER_USE || !ModAbilities.isOn(stack, Ability.FE_POWER) || entity == null
                || entity.hasInfiniteMaterials() || !(entity.level() instanceof ServerLevel level)) return amount;
        // Unbreaking saves power too.
        int uses = EnchantmentHelper.processDurabilityChange(level, stack, amount);
        int paid = Math.min(uses, power / POWER_PER_USE);
        if (paid > 0) stack.set(Gadgets.WAND_POWER.get(), power - paid * POWER_PER_USE);
        return uses - paid;
    }

    // The bar shows the power while there is some, then the durability.

    private static boolean showsPower(ItemStack stack) {
        return power(stack) >= POWER_PER_USE && ModAbilities.isOn(stack, Ability.FE_POWER);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return showsPower(stack) ? power(stack) < CAPACITY : super.isBarVisible(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return showsPower(stack) ? Math.max(1, Math.min(13, (int) (13L * power(stack) / CAPACITY))) : super.getBarWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return showsPower(stack) ? Mth.hsvToRgb(0.55F, 0.8F, 1) : super.getBarColor(stack);
    }

    /** Don't bob or start over on a block when the power changes. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return super.shouldCauseReequipAnimation(withoutPower(oldStack), withoutPower(newStack), slotChanged);
    }

    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return super.shouldCauseBlockBreakReset(withoutPower(oldStack), withoutPower(newStack));
    }

    private static ItemStack withoutPower(ItemStack stack) {
        if (!stack.has(Gadgets.WAND_POWER.get())) return stack;
        ItemStack copy = stack.copy();
        copy.remove(Gadgets.WAND_POWER.get());
        return copy;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (!ModAbilities.get(stack).has(Ability.FE_POWER)) return;
        tooltip.accept(Component.translatable("tooltip.abracadabra.wand_power", String.format("%,d", power(stack)), String.format("%,d", CAPACITY))
                .withStyle(ChatFormatting.GREEN));
        tooltip.accept(Component.translatable("tooltip.abracadabra.wand_charge").withStyle(ChatFormatting.DARK_GRAY));
    }
}
