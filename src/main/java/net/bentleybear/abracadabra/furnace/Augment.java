package net.bentleybear.abracadabra.furnace;

import java.util.Locale;

import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

/** What can go in a furnace's three augment slots, two for each. */
public enum Augment {
    BLASTING(TierFurnaceEntity.AUGMENT_RECIPES),
    SMOKING(TierFurnaceEntity.AUGMENT_RECIPES),
    SPEED(TierFurnaceEntity.AUGMENT_SPEED),
    FUEL(TierFurnaceEntity.AUGMENT_SPEED),
    FACTORY(TierFurnaceEntity.AUGMENT_MODE),
    GENERATOR(TierFurnaceEntity.AUGMENT_MODE);

    public final int slot;

    Augment(int slot) {
        this.slot = slot;
    }

    public String id() {
        return "augment_" + name().toLowerCase(Locale.ROOT);
    }

    public static @Nullable Augment of(ItemStack stack) {
        return stack.getItem() instanceof AugmentItem item ? item.augment : null;
    }
}
