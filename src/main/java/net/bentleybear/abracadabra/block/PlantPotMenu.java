package net.bentleybear.abracadabra.block;

import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.block.entity.PlantPotBlockEntity;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Plant pot screen: soil, plant and growth upgrade slots, and nine harvest slots. */
public class PlantPotMenu extends AbstractContainerMenu {

    private final Container pot;
    private final ContainerData data;

    /** Client side. */
    public PlantPotMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(PlantPotBlockEntity.SLOTS), new SimpleContainerData(2));
    }

    public PlantPotMenu(int id, Inventory inventory, Container pot, ContainerData data) {
        super(ModAbilities.PLANT_POT_MENU.get(), id);
        this.pot = pot;
        this.data = data;
        addSlot(new LimitedSlot(pot, PlantPotBlockEntity.PLANT, 44, 20, 1, Slot.Section.INPUT));
        addSlot(new LimitedSlot(pot, PlantPotBlockEntity.SOIL, 44, 52, 1, Slot.Section.SECOND_INPUT));
        addSlot(new LimitedSlot(pot, PlantPotBlockEntity.UPGRADES, 8, 52, PlantPotBlockEntity.MAX_UPGRADES, Slot.Section.FUEL));
        for (int i = 0; i < PlantPotBlockEntity.OUTPUT_SLOTS; i++) {
            addSlot(new Slot(pot, PlantPotBlockEntity.OUTPUT + i, 116 + i % 3 * 18, 17 + i / 3 * 18, Slot.Section.RESULT) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        addStandardInventorySlots(inventory, 8, 84);
        addDataSlots(data);
    }

    /** A pot slot that takes only what fits it, at most {@code limit} at a time. */
    private static class LimitedSlot extends Slot {
        private final int limit;

        LimitedSlot(Container container, int index, int x, int y, int limit, Section section) {
            super(container, index, x, y, section);
            this.limit = limit;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return container.canPlaceItem(getContainerSlot(), stack);
        }

        @Override
        public int getMaxStackSize() {
            return limit;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return limit;
        }
    }

    /** Growth so far, from 0 to 1. */
    public float progress() {
        return data.get(1) == 0 ? 0 : Math.min(1.0F, (float) data.get(0) / data.get(1));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int potSlots = PlantPotBlockEntity.SLOTS;
        if (index < potSlots) {
            if (!moveItemStackTo(stack, potSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 3, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return pot.stillValid(player);
    }
}
