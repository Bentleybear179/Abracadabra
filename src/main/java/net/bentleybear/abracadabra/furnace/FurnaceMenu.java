package net.bentleybear.abracadabra.furnace;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jspecify.annotations.Nullable;

/** A furnace's slots and settings, where Iron Furnaces has them. Which slots there are changes with the augments. */
public class FurnaceMenu extends AbstractContainerMenu {

    /** The number of the click that sets all sides to nothing; see {@link #buttonId}. */
    public static final int CLEAR_SIDES = FurnaceSetting.values().length * 8;

    /** The augments are on a page of their own. Only the client needs to know which one is shown. */
    public boolean augmentPage;

    public final FurnaceTier tier;
    private final Container furnace;
    private final ContainerData data;
    private final Level level;

    /** Client side. */
    public FurnaceMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, FurnaceTier.values()[buffer.readVarInt()], new SimpleContainer(TierFurnaceEntity.SLOTS),
                new SimpleContainerData(FurnaceSetting.values().length + TierFurnaceEntity.EXTRA_DATA));
    }

    FurnaceMenu(int id, Inventory inventory, FurnaceTier tier, Container furnace, ContainerData data) {
        super(Furnaces.MENU.get(), id);
        this.tier = tier;
        this.furnace = furnace;
        this.data = data;
        level = inventory.player.level();
        add(TierFurnaceEntity.INPUT, 56, 17, Slot.Section.INPUT);
        add(TierFurnaceEntity.FUEL, 56, 53, Slot.Section.FUEL);
        add(inventory.player, TierFurnaceEntity.OUTPUT, 116, 35);
        for (int i = 0; i < 3; i++) add(TierFurnaceEntity.AUGMENT_RECIPES + i, 26 + 54 * i, 35, Slot.Section.EQUIPMENT);
        add(TierFurnaceEntity.GENERATOR_FUEL, 56, 40, Slot.Section.FUEL);
        for (int i = 0; i < TierFurnaceEntity.FACTORY_COLUMNS; i++) add(TierFurnaceEntity.FACTORY_INPUT + i, columnX(i), 6, Slot.Section.INPUT);
        for (int i = 0; i < TierFurnaceEntity.FACTORY_COLUMNS; i++) add(inventory.player, TierFurnaceEntity.FACTORY_OUTPUT + i, columnX(i), 55);
        addStandardInventorySlots(inventory, 8, 84);
        addDataSlots(data);
    }

    public static int columnX(int column) {
        return 28 + 21 * column;
    }

    private void add(int index, int x, int y, Slot.Section section) {
        addSlot(new Slot(furnace, index, x, y, section) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return TierFurnaceEntity.accepts(level, tier, furnace, index, stack);
            }

            @Override
            public boolean isActive() {
                return isShown(index);
            }

            @Override
            public int getMaxStackSize() {
                return TierFurnaceEntity.isAugmentSlot(index) ? 1 : super.getMaxStackSize();
            }
        });
    }

    private void add(Player player, int index, int x, int y) {
        addSlot(new FurnaceResultSlot(player, furnace, index, x, y) {
            @Override
            public boolean isActive() {
                return isShown(index);
            }

            @Override
            protected void checkTakeAchievements(ItemStack carried) {
                super.checkTakeAchievements(carried);
                if (player instanceof ServerPlayer server && furnace instanceof TierFurnaceEntity entity) entity.awardExperience(server);
            }
        });
    }

    // --------------------------------------------------
    // VALUES
    // --------------------------------------------------

    private boolean isShown(int index) {
        return augmentPage == TierFurnaceEntity.isAugmentSlot(index) && hasSlot(index);
    }

    public boolean hasSlot(int index) {
        return TierFurnaceEntity.hasSlot(tier, mode(), index);
    }

    public TierFurnaceEntity.Mode mode() {
        return TierFurnaceEntity.mode(furnace);
    }

    /** Blasting, smoking or neither. */
    public @Nullable Augment recipes() {
        return TierFurnaceEntity.augment(furnace, TierFurnaceEntity.AUGMENT_RECIPES);
    }

    /** Whether a setting does something for what the furnace is now. */
    public boolean has(FurnaceSetting setting) {
        return setting != FurnaceSetting.AUTO_SPLIT || mode() == TierFurnaceEntity.Mode.FACTORY && tier.batch == 1;
    }

    public int setting(FurnaceSetting setting) {
        return Math.clamp(data.get(setting.ordinal()), 0, setting.max);
    }

    private int extra(int index) {
        return data.get(FurnaceSetting.values().length + index);
    }

    private int big(int low, int high) {
        return (extra(high) & 0xFFFF) << 16 | extra(low) & 0xFFFF;
    }

    public int energy() {
        return big(TierFurnaceEntity.ENERGY_LOW, TierFurnaceEntity.ENERGY_HIGH);
    }

    /** Power made or used per tick. */
    public int power() {
        return big(TierFurnaceEntity.POWER_LOW, TierFurnaceEntity.POWER_HIGH);
    }

    /** What is left of the burning fuel, out of {@link TierFurnaceEntity#FULL}. */
    public int burn() {
        return extra(TierFurnaceEntity.BURN);
    }

    /** How far a column of a factory is, or in column 0 the furnace. */
    public int progress(int column) {
        return extra(TierFurnaceEntity.COOK + column);
    }

    /** Ticks for what is in the furnace. */
    public int cookTime() {
        return extra(TierFurnaceEntity.COOK_TIME);
    }

    // --------------------------------------------------
    // CLICKS
    // --------------------------------------------------

    /** The number that a click which sets a setting is sent as. */
    public static int buttonId(FurnaceSetting setting, int value) {
        return setting.ordinal() * 8 + value;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > CLEAR_SIDES || !(furnace instanceof TierFurnaceEntity entity)) return false;
        if (id == CLEAR_SIDES) {
            entity.clearSides();
            return true;
        }
        FurnaceSetting setting = FurnaceSetting.values()[id / 8];
        if (id % 8 > setting.max || !has(setting)) return false;
        entity.set(setting, id % 8);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < TierFurnaceEntity.SLOTS) {
            if (!moveItemStackTo(stack, TierFurnaceEntity.SLOTS, slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else {
            boolean moved = false;
            for (int i = 0; i < TierFurnaceEntity.SLOTS && !stack.isEmpty(); i++) {
                if (slots.get(i).mayPlace(stack)) moved |= moveItemStackTo(stack, i, i + 1, false);
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return furnace.stillValid(player);
    }
}
