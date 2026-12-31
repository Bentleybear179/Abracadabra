package net.bentleybear.abracadabra.machine;

import java.util.ArrayList;
import java.util.List;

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

/** The screen of any machine: its settings, slots and filter, and the player's inventory. */
public class MachineMenu extends AbstractContainerMenu {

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
        addMachineSlots();
        addStandardInventorySlots(inventory, left() + 8, INVENTORY_Y + 9);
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
    // LAYOUT, as in Just Dire Things: a title, the machine's panel and the inventory's panel
    // --------------------------------------------------

    public static final int PANEL_Y = 20;
    public static final int PANEL_HEIGHT = 102;
    public static final int INVENTORY_Y = PANEL_Y + PANEL_HEIGHT - 1;
    public static final int INVENTORY_HEIGHT = 93;

    /** Where the inventory's panel starts. The machine's panel is as wide or wider. */
    public int left() {
        return type.extraWidth() / 2;
    }

    /** Where the fluid bar is, from the screen's left. The fluid slot is under it, except in a generator, and in a Forger the button that clears it. */
    public int fluidBarX() {
        if (type == MachineType.FOUNDRY) return 64;
        return !type.hasEnergy() ? 5 : type.isAdvanced() ? 204 : 24;
    }

    public static final int FOUNDRY_TANK_X = 7;
    public static final int FOUNDRY_TANK_WIDTH = 52;

    /** How hot a slot of a Foundry is, from 0 to 100. */
    public int heat(int slot) {
        return extra(MachineBlockEntity.HEAT + slot);
    }

    /** Where the bar for molten metal is, with its slot or button under it. */
    public int moltenBarX() {
        // A Foundry's is wider, with the slot under the middle.
        return type == MachineType.FOUNDRY ? FOUNDRY_TANK_X + FOUNDRY_TANK_WIDTH / 2 - 9 : fluidBarX() + 19;
    }

    /**
     * A section takes all clicks in the rectangle around its slots. With the filter's slots in another
     * section, the buttons between the two still work.
     */
    private void addMachineSlot(int index, int x, int y) {
        // The slots under the bars are far from the others, with buttons between.
        boolean underBar = type.isFluidSlot(index) || index == type.chargeSlot() && type == MachineType.FORGER;
        addSlot(new Slot(machine, index, left() + x, PANEL_Y + y, underBar ? Slot.Section.SECOND_INPUT : Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                int slot = getContainerSlot();
                // The client has no machine to ask, but should know which slot an item goes in.
                return MachineBlockEntity.fits(type, slot, stack) && (type.isFluidSlot(slot) || container.canPlaceItem(slot, stack));
            }

            @Override
            public int getMaxStackSize() {
                return type == MachineType.FOUNDRY || type.isFluidSlot(getContainerSlot()) ? 1 : super.getMaxStackSize();
            }
        });
    }

    private void addMachineSlots() {
        for (int i = 0; i < type.slots; i++) {
            if (type.isGenerator()) {
                // What it burns to the left of the middle, what it charges to the right.
                addMachineSlot(i, i == type.chargeSlot() ? 104 : 56, 39);
            } else if (i == type.fluidSlot()) {
                if (type == MachineType.EXPERIENCE_HOLDER) addMachineSlot(i, 152, 42);
                else addMachineSlot(i, fluidBarX() - left() + 1, 80);
            } else if (i == type.moltenSlot()) {
                addMachineSlot(i, moltenBarX() - left() + 1, 80);
            } else if (type == MachineType.FORGER && i == type.chargeSlot()) {
                addMachineSlot(i, 6, 80);
            } else if (type == MachineType.FOUNDRY) {
                addMachineSlot(i, 92 + 18 * (i % 4), 6 + 18 * (i / 4));
            } else if (type == MachineType.FORGER) {
                addMachineSlot(i, i < type.outputSlot() ? 67 + 18 * i : 152, 39);
            } else if (type == MachineType.ADVANCED_DROPPER) {
                addMachineSlot(i, 62 + 18 * (i % 3), 25 + 18 * (i / 3));
            } else if (type.slots > 1) {
                addMachineSlot(i, 8 + 18 * i, 80);
            } else {
                addMachineSlot(i, 80, type.isAdvanced() ? 61 : 39);
            }
        }
        for (int i = 0; i < type.filterSlots; i++) {
            boolean one = type.filterSlots == 1;
            addSlot(new FilterSlot(filter, i, left() + (one ? 80 : 8 + 18 * i), PANEL_Y + (one ? 39 : 80)));
        }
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

    /** Power a generator makes per tick with its current fuel, or a Forger uses. */
    public int power() {
        return extra(MachineBlockEntity.POWER) & 0xFFFF;
    }

    public Fluid fluid() {
        return BuiltInRegistries.FLUID.byId(extra(MachineBlockEntity.FLUID));
    }

    public int fluidAmount() {
        return extra(MachineBlockEntity.FLUID_AMOUNT);
    }

    /** What is in the tank for molten metal. */
    public Fluid molten() {
        return BuiltInRegistries.FLUID.byId(extra(MachineBlockEntity.MOLTEN));
    }

    public int moltenAmount() {
        return extra(MachineBlockEntity.MOLTEN_AMOUNT);
    }

    /** A metal in a Foundry's tank. */
    public record Layer(Fluid fluid, int amount) {
    }

    /** The metals in a Foundry's tank, from the bottom. */
    public List<Layer> layers() {
        List<Layer> layers = new ArrayList<>();
        for (int i = 0; i < FoundryTank.LAYERS; i++) {
            int amount = extra(MachineBlockEntity.LAYERS + 2 * i + 1);
            if (amount > 0) layers.add(new Layer(BuiltInRegistries.FLUID.byId(extra(MachineBlockEntity.LAYERS + 2 * i)), amount));
        }
        return layers;
    }

    public int status() {
        return big(MachineBlockEntity.STATUS_LOW, MachineBlockEntity.STATUS_HIGH);
    }

    /** Ticks the fuel in a generator still burns. */
    public int burnTime() {
        return status() & 0xFFFF;
    }

    public int fullBurnTime() {
        return status() >> 16 & 0x7FFF;
    }

    /** Ticks a Forger has worked on what it makes, and how many it takes. */
    public int forgingProgress() {
        return status() >>> 16;
    }

    public int forgingTime() {
        return status() & 0xFFFF;
    }

    public boolean isGenerating() {
        return status() < 0;
    }

    /** The level some experience points are enough for. */
    public static int levelFor(int points) {
        return ExperienceHolderEntity.levelFor(points);
    }

    /** The experience points a level takes. */
    public static int pointsFor(int level) {
        return ExperienceHolderEntity.pointsFor(level);
    }

    // --------------------------------------------------
    // CLICKS
    // --------------------------------------------------

    /** The number a click on a setting is sent as. */
    public static int buttonId(int setting, boolean right, boolean shift) {
        return setting * 4 + (right ? 1 : 0) + (shift ? 2 : 0);
    }

    /** A Forger's tanks: a click on one with the held item, and on the button that clears it. One more for molten metal. */
    private static final int CLICK_TANK = 900;
    private static final int CLEAR_TANK = 902;
    private static final int TO_BOTTOM = 1000;

    public static int clickTankId(boolean molten) {
        return CLICK_TANK + (molten ? 1 : 0);
    }

    public static int clearTankId(boolean molten) {
        return CLEAR_TANK + (molten ? 1 : 0);
    }

    /** The number a click on a metal in a Foundry's tank is sent as. The metal and not its place, which can change meanwhile. */
    public static int toBottomId(Fluid fluid) {
        return TO_BOTTOM + BuiltInRegistries.FLUID.getId(fluid);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= TO_BOTTOM) {
            if (!(machine instanceof FoundryEntity foundry)) return false;
            foundry.toBottom(BuiltInRegistries.FLUID.byId(id - TO_BOTTOM));
            return true;
        }
        if (id >= CLICK_TANK && id < CLEAR_TANK + 2) {
            if (!(machine instanceof ForgerEntity forger)) return false;
            boolean molten = id % 2 != 0;
            if (id >= CLEAR_TANK) forger.clear(molten);
            else forger.clickTank(player, this, molten);
            return true;
        }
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

    /** Shift-click moves items between the machine and the inventory, or adds them to the filter if there is no slot for them. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int own = type.slots + type.filterSlots;
        if (index < type.slots) {
            if (!moveItemStackTo(stack, own, slots.size(), true)) return ItemStack.EMPTY;
        } else if (type.filterSlots > 0 && type.slots == (type.fluidSlot() >= 0 ? 1 : 0) && !(type.fluidSlot() >= 0 && MachineBlockEntity.container(stack) != null)) {
            addToFilter(stack);
            return ItemStack.EMPTY;
        } else if (type.outputSlot() >= 0 ? !moveItemStackTo(stack, 0, type.outputSlot(), false) && !moveItemStackTo(stack, type.outputSlot() + 1, type.slots, false)
                : !moveItemStackTo(stack, 0, type.slots, false)) {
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
