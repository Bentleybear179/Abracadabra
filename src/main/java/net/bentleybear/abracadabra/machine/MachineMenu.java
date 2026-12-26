package net.bentleybear.abracadabra.machine;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** The screen of any machine: a row or two of settings, its slots, its filter and the player's inventory. */
public class MachineMenu extends AbstractContainerMenu {

    public static final int BUTTONS_PER_ROW = 9;
    private static final int TOP = 18;

    public final MachineType type;
    private final Container machine;
    private final Container filter;
    private final ContainerData data;

    /** Client side. */
    public MachineMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, MachineType.values()[buffer.readVarInt()]);
    }

    private MachineMenu(int id, Inventory inventory, MachineType type) {
        this(id, inventory, type, new SimpleContainer(type.slots), new SimpleContainer(type.filterSlots),
                new SimpleContainerData(type.settings.size() + MachineBlockEntity.EXTRA_DATA));
    }

    MachineMenu(int id, Inventory inventory, MachineType type, Container machine, Container filter, ContainerData data) {
        super(Machines.MENU.get(), id);
        this.type = type;
        this.machine = machine;
        this.filter = filter;
        this.data = data;
        for (int i = 0; i < type.slots; i++) {
            addSlot(new Slot(machine, i, 8 + 18 * i, slotsY(), Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return container.canPlaceItem(getContainerSlot(), stack);
                }
            });
        }
        for (int i = 0; i < type.filterSlots; i++) addSlot(new FilterSlot(filter, i, 8 + 18 * i, filterY()));
        addStandardInventorySlots(inventory, 8, inventoryY());
        addDataSlots(data);
    }

    /** Holds a picture of an item instead of the item; see {@link #clicked}. */
    public static class FilterSlot extends Slot {
        FilterSlot(Container container, int index, int x, int y) {
            super(container, index, x, y, Section.CONTAINER);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    // --------------------------------------------------
    // LAYOUT, from top to bottom
    // --------------------------------------------------

    public int buttonX(int index) {
        return 7 + 18 * (index % BUTTONS_PER_ROW);
    }

    public int buttonY(int index) {
        return TOP + 18 * (index / BUTTONS_PER_ROW);
    }

    public int statusY() {
        return buttonY(type.settings.size() - 1) + 22;
    }

    private int slotsY() {
        return statusY() + (type.hasStatus() ? 13 : 1);
    }

    private int filterY() {
        return slotsY() + (type.slots > 0 ? 22 : 0);
    }

    public int inventoryY() {
        return filterY() + (type.filterSlots > 0 ? 22 : 0) + 11;
    }

    // --------------------------------------------------
    // VALUES
    // --------------------------------------------------

    public int setting(int index) {
        MachineSetting setting = type.settings.get(index);
        return Math.clamp(data.get(index), setting.min, setting.max);
    }

    private int extra(int index) {
        return data.get(type.settings.size() + index);
    }

    private int big(int low, int high) {
        return (extra(high) & 0xFFFF) << 16 | extra(low) & 0xFFFF;
    }

    public int energy() {
        return big(MachineBlockEntity.ENERGY_LOW, MachineBlockEntity.ENERGY_HIGH);
    }

    public Fluid fluid() {
        return BuiltInRegistries.FLUID.byId(extra(MachineBlockEntity.FLUID));
    }

    public int fluidAmount() {
        return extra(MachineBlockEntity.FLUID_AMOUNT);
    }

    public int status() {
        return big(MachineBlockEntity.STATUS_LOW, MachineBlockEntity.STATUS_HIGH);
    }

    /** The level some experience points are enough for. */
    public static int levelFor(int points) {
        return ExperienceHolderEntity.levelFor(points);
    }

    // --------------------------------------------------
    // CLICKS
    // --------------------------------------------------

    /** The number a click on a setting is sent as. */
    public static int buttonId(int setting, boolean right, boolean shift) {
        return setting * 4 + (right ? 1 : 0) + (shift ? 2 : 0);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        int index = id / 4;
        if (id < 0 || index >= type.settings.size() || !(machine instanceof MachineBlockEntity entity)) return false;
        MachineSetting setting = type.settings.get(index);
        boolean right = (id & 1) != 0;
        boolean shift = (id & 2) != 0;
        if (setting.isAction()) {
            if (player instanceof ServerPlayer server) entity.action(server, setting, right, shift);
        } else {
            entity.set(setting, setting.step(entity.get(setting), right, shift));
        }
        return true;
    }

    /** Clicking a filter slot copies the held item into it, or empties it. The held item stays in hand. */
    @Override
    public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
        if (slotIndex >= 0 && slotIndex < slots.size() && slots.get(slotIndex) instanceof FilterSlot slot) {
            if (input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE) slot.set(getCarried().copyWithCount(1));
            return;
        }
        super.clicked(slotIndex, button, input, player);
    }

    /** Shift-click moves items between the machine and the inventory, or adds them to the filter if there are no slots. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int own = type.slots + type.filterSlots;
        if (index < type.slots) {
            if (!moveItemStackTo(stack, own, slots.size(), true)) return ItemStack.EMPTY;
        } else if (type.slots == 0) {
            addToFilter(stack);
            return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, type.slots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    private void addToFilter(ItemStack stack) {
        for (int i = 0; i < filter.getContainerSize(); i++) {
            if (ItemStack.isSameItemSameComponents(filter.getItem(i), stack)) return;
        }
        for (int i = 0; i < filter.getContainerSize(); i++) {
            if (filter.getItem(i).isEmpty()) {
                filter.setItem(i, stack.copyWithCount(1));
                return;
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return machine.stillValid(player);
    }
}
