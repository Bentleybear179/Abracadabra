package net.bentleybear.abracadabra.item;

import java.util.function.Consumer;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.gadget.Gadgets;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.ArmorHurtEvent;

import org.jspecify.annotations.Nullable;

/**
 * A ruby, sapphire or peridot tool or piece of armor. It never wears out, but only works while it has a battery (the
 * upgrade for {@link Ability#FE_POWER}) with power in it. Without, a tool is no better than a bare hand, armor
 * protects from nothing, and no ability works.
 */
@EventBusSubscriber(modid = Abracadabra.MODID)
public class GemGearItem extends Item {

    public static final int CAPACITY = 5_000;
    /** Power for a mined block or a hit, and for each piece of armor when its wearer is hit. */
    private static final int POWER_PER_USE = 1;
    /** Power on top for each block mined with Fortune or Silk Touch, and with Efficiency. */
    private static final int POWER_PER_BLOCK_ABILITY = 1;
    /** Power for each use of an ability with a cooldown. */
    public static final int POWER_PER_ACTIVE_ABILITY = 10;

    public GemGearItem(Properties properties) {
        // The materials give it durability.
        super(properties
                .delayedComponent(DataComponents.MAX_DAMAGE, context -> null)
                .delayedComponent(DataComponents.DAMAGE, context -> null)
                .delayedComponent(DataComponents.REPAIRABLE, context -> null));
    }

    // --------------------------------------------------
    // POWER
    // --------------------------------------------------

    public static boolean hasBattery(ItemStack stack) {
        return ModAbilities.get(stack).has(Ability.FE_POWER);
    }

    public static int power(ItemStack stack) {
        return hasBattery(stack) ? Math.min(CAPACITY, stack.getOrDefault(Gadgets.WAND_POWER.get(), 0)) : 0;
    }

    /** Whether it is gem gear that doesn't work, for want of a battery or of power. */
    public static boolean isDead(ItemStack stack) {
        return stack.getItem() instanceof GemGearItem && power(stack) < POWER_PER_USE;
    }

    /** Whether there is only enough power for one more block. */
    public static boolean onLastBlock(ItemStack stack) {
        return stack.getItem() instanceof GemGearItem && power(stack) < 2 * POWER_PER_USE + abilityPower(stack);
    }

    /** What the abilities that are switched on take for one mined block. */
    private static int abilityPower(ItemStack stack) {
        int power = 0;
        if (ModAbilities.isOn(stack, Ability.FORTUNE) || ModAbilities.isOn(stack, Ability.SILK_TOUCH)) power += POWER_PER_BLOCK_ABILITY;
        if (ModAbilities.isOn(stack, Ability.EFFICIENCY)) power += POWER_PER_BLOCK_ABILITY;
        return power;
    }

    /** Takes power, or what is left of it. Does nothing to other gear. */
    public static void pay(ItemStack stack, LivingEntity user, int amount) {
        if (amount <= 0 || !(stack.getItem() instanceof GemGearItem) || isDead(stack) || user.hasInfiniteMaterials()) return;
        stack.set(Gadgets.WAND_POWER.get(), Math.max(0, power(stack) - amount));
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity user) {
        int abilities = abilityPower(stack);
        boolean mined = super.mineBlock(stack, level, state, pos, user);
        // Plants and the like are free.
        if (!level.isClientSide() && state.getDestroySpeed(level, pos) != 0) pay(stack, user, abilities);
        return mined;
    }

    /** Power instead of durability. Unbreaking saves some. */
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<ItemStack> onBroken) {
        if (amount > 0 && entity != null && entity.level() instanceof ServerLevel level) {
            pay(stack, entity, EnchantmentHelper.processDurabilityChange(level, stack, amount) * POWER_PER_USE);
        }
        return 0;
    }

    /** The game leaves out armor without durability here. */
    @SubscribeEvent
    static void onArmorHurt(ArmorHurtEvent event) {
        event.getArmorMap().forEach((slot, entry) -> {
            if (entry.armorItemStack.getItem() instanceof GemGearItem && entry.armorItemStack.canBeHurtBy(event.getDamageSource())) entry.newDamage = 1;
        });
    }

    // --------------------------------------------------
    // WITHOUT POWER
    // --------------------------------------------------

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return isDead(stack) ? 1 : super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return !isDead(stack) && super.isCorrectToolForDrops(stack, state);
    }

    /** No stripping, tilling, path making or sweeping. */
    @Override
    public boolean canPerformAction(ItemInstance stack, ItemAbility ability) {
        return !(stack instanceof ItemStack itemStack && isDead(itemStack)) && super.canPerformAction(stack, ability);
    }

    /** No attack damage, armor or toughness. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onAttributes(ItemAttributeModifierEvent event) {
        if (isDead(event.getItemStack())) event.clearModifiers();
    }

    // --------------------------------------------------
    // LOOKS
    // --------------------------------------------------

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return hasBattery(stack) && power(stack) < CAPACITY;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return power(stack) == 0 ? 0 : Math.max(1, 13 * power(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(0.55F, 0.8F, 1);
    }

    /** Don't bob or start over on a block when the power changes. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        // Not super's, which asks whether it is the very same stack. Copies never are, so the hand would stay down.
        return slotChanged || !ItemStack.matches(withoutPower(oldStack), withoutPower(newStack));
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
        if (!hasBattery(stack)) {
            tooltip.accept(Component.translatable("tooltip.abracadabra.needs_battery").withStyle(ChatFormatting.RED));
            return;
        }
        tooltip.accept(Component.translatable("tooltip.abracadabra.wand_power", String.format("%,d", power(stack)), String.format("%,d", CAPACITY))
                .withStyle(isDead(stack) ? ChatFormatting.RED : ChatFormatting.GREEN));
        tooltip.accept(Component.translatable("tooltip.abracadabra.wand_charge").withStyle(ChatFormatting.DARK_GRAY));
    }
}
