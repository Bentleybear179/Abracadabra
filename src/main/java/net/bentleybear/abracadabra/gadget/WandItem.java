package net.bentleybear.abracadabra.gadget;

import java.util.Map;
import java.util.function.Consumer;

import net.bentleybear.abracadabra.ability.Abilities;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The Blazejet, Voidshift and Eclipsegate Wands. Each comes with a few abilities (see {@link WandAbilities}), which
 * are set up in the tool settings screen: how strong they are, and whether a right-click, a left-click or a key uses them.
 * They run on power, or on durability if they hold none.
 */
public class WandItem extends Item {

    private final int capacity;
    private final Map<Ability, Integer> strongest;

    /** {@code capacity} is the most power it holds, 0 to use durability; {@code strongest} the highest setting of each ability. */
    public WandItem(Properties properties, int capacity, Map<Ability, Integer> strongest) {
        super(properties);
        this.capacity = capacity;
        this.strongest = strongest;
    }

    /** With every ability switched on at its highest setting. {@code leftClick} are those a left-click uses; the others start on right-click. */
    static Properties properties(Properties properties, Map<Ability, Integer> strongest, Ability... leftClick) {
        Abilities keys = Abilities.NONE;
        for (Ability ability : leftClick) keys = keys.with(ability, ModAbilities.LEFT_CLICK);
        properties.fireResistant().component(ModAbilities.ABILITIES.get(), new Abilities(strongest));
        return leftClick.length == 0 ? properties : properties.component(ModAbilities.ABILITY_KEYS.get(), keys);
    }

    public int strongest(Ability ability) {
        return strongest.getOrDefault(ability, 0);
    }

    // --------------------------------------------------
    // USING IT
    // --------------------------------------------------

    /** Whether a click with this button code uses an ability; without a key, a right-click does. */
    public static boolean usedBy(ItemStack wand, Ability ability, int code) {
        Abilities keys = ModAbilities.keys(wand);
        return ability.usedWithKey() && ModAbilities.isOn(wand, ability)
                && (keys.has(ability) ? keys.setting(ability) : ModAbilities.RIGHT_CLICK) == code;
    }

    /** Sneak-right-clicking opens the settings before it gets here (MiningAbilities). */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        ItemStack wand = context.getItemInHand();
        if (player == null || player.isSecondaryUseActive() || !usedBy(wand, Ability.ECLIPSE_GATE, ModAbilities.RIGHT_CLICK)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            WandAbilities.eclipseGate(serverPlayer, wand, context.getClickedPos(), context.getClickedFace());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack wand = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) return InteractionResult.PASS;
        boolean used = false;
        for (Ability ability : strongest.keySet()) {
            // The gate needs a block, see useOn.
            if (ability == Ability.ECLIPSE_GATE || !usedBy(wand, ability, ModAbilities.RIGHT_CLICK)) continue;
            used = true;
            if (player instanceof ServerPlayer serverPlayer) WandAbilities.use(serverPlayer, wand, ability);
        }
        return used ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    // --------------------------------------------------
    // POWER
    // --------------------------------------------------

    public int capacity() {
        return capacity;
    }

    public static int power(ItemStack wand) {
        return wand.getOrDefault(Gadgets.WAND_POWER.get(), 0);
    }

    /** How often {@code ability} could be used now: once per block for some, or per point of strength. */
    int usesLeft(ItemStack wand, Ability ability) {
        return capacity > 0 ? power(wand) / WandAbilities.power(ability) : wand.getMaxDamage() - wand.getDamageValue();
    }

    public boolean canPay(Player player, ItemStack wand, Ability ability, int uses) {
        return player.hasInfiniteMaterials() || usesLeft(wand, ability) >= uses;
    }

    void pay(ServerPlayer player, ItemStack wand, Ability ability, int uses) {
        if (player.hasInfiniteMaterials()) return;
        if (capacity > 0) {
            wand.set(Gadgets.WAND_POWER.get(), Math.max(0, power(wand) - uses * WandAbilities.power(ability)));
        } else {
            wand.hurtAndBreak(uses, player, player.getOffhandItem() == wand ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return capacity > 0 ? power(stack) < capacity : super.isBarVisible(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return capacity > 0 ? Math.min(13, (int) (13L * power(stack) / capacity)) : super.getBarWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return capacity > 0 ? Mth.hsvToRgb(Math.min(1, (float) power(stack) / capacity) / 3, 1, 1) : super.getBarColor(stack);
    }

    /** Don't bob every time the power changes. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        if (capacity == 0) return;
        tooltip.accept(Component.translatable("tooltip.abracadabra.wand_power", String.format("%,d", power(stack)), String.format("%,d", capacity))
                .withStyle(ChatFormatting.GREEN));
        tooltip.accept(Component.translatable("tooltip.abracadabra.wand_charge").withStyle(ChatFormatting.DARK_GRAY));
    }
}
