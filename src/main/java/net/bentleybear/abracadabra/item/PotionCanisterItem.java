package net.bentleybear.abracadabra.item;

import net.bentleybear.abracadabra.ability.ModAbilities;

import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

/**
 * Holds up to four bottles of one potion for the bow's potion upgrades, which use the first
 * canister in the inventory that has enough. Right-click it in an inventory with a potion on
 * the cursor to pour the potion in. The potion is stored as vanilla's potion contents, so the
 * tooltip lists its effects.
 */
public class PotionCanisterItem extends Item {

    public static final int CAPACITY = 1000;
    private static final int BOTTLE = 250;

    public PotionCanisterItem(Properties properties) {
        super(properties);
    }

    public static int amount(ItemStack canister) {
        return canister.getOrDefault(ModAbilities.POTION_AMOUNT.get(), 0);
    }

    public static PotionContents contents(ItemStack canister) {
        return canister.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
    }

    /** Takes some potion out; an emptied canister can be filled with something else. */
    public static void drain(ItemStack canister, int amount) {
        int left = Math.max(0, amount(canister) - amount);
        if (left > 0) {
            canister.set(ModAbilities.POTION_AMOUNT.get(), left);
        } else {
            canister.remove(ModAbilities.POTION_AMOUNT.get());
            canister.remove(DataComponents.POTION_CONTENTS);
        }
    }

    /** Pours in one bottle, if it is the same potion and there is room. */
    public static boolean fill(ItemStack canister, ItemStack potion) {
        PotionContents poured = potion.get(DataComponents.POTION_CONTENTS);
        if (!potion.is(Items.POTION) || poured == null || !poured.hasEffects()) return false;
        int amount = amount(canister);
        if (amount + BOTTLE > CAPACITY || amount > 0 && !poured.equals(contents(canister))) return false;
        canister.set(DataComponents.POTION_CONTENTS, poured);
        canister.set(ModAbilities.POTION_AMOUNT.get(), amount + BOTTLE);
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot slot, ClickAction clickAction, Player player, SlotAccess carriedItem) {
        if (clickAction != ClickAction.SECONDARY || other.getCount() != 1 || !slot.allowModification(player) || !fill(self, other)) return false;
        carriedItem.set(new ItemStack(Items.GLASS_BOTTLE));
        player.playSound(SoundEvents.BOTTLE_EMPTY, 0.8F, 1.0F);
        return true;
    }

    /** The bar shows how full it is. */
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return amount(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.clamp(Math.round(13.0F * amount(stack) / CAPACITY), 1, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return contents(stack).getColor();
    }
}
