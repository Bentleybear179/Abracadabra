package net.bentleybear.abracadabra.ability;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Slots for a tool or armor piece, an upgrade and gems. An upgrade put in is installed
 * straight away for one gem; clicking an installed upgrade in the screen takes it out and
 * gives it back for free.
 */
public class UpgradeStationMenu extends AbstractContainerMenu {

    public static final int GEAR_SLOT = 0;
    public static final int UPGRADE_SLOT = 1;
    public static final int FUEL_SLOT = 2;
    private static final int STATION_SLOTS = 3;

    /** Rubies, sapphires and peridots. One is used up for each upgrade installed. */
    public static final TagKey<Item> FUEL = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Abracadabra.MODID, "upgrade_station_gems"));

    private final ContainerLevelAccess access;
    private final Player player;
    private boolean installing;

    private final SimpleContainer station = new SimpleContainer(STATION_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };

    /** Client side. */
    public UpgradeStationMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public UpgradeStationMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModAbilities.UPGRADE_STATION_MENU.get(), id);
        this.access = access;
        this.player = inventory.player;
        addSlot(new Slot(station, GEAR_SLOT, 8, 20, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModAbilities.UPGRADEABLE);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Slot(station, UPGRADE_SLOT, 8, 50, Slot.Section.SECOND_INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ModAbilities.abilityOf(stack) != null;
            }
        });
        addSlot(new Slot(station, FUEL_SLOT, 28, 50, Slot.Section.FUEL) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(FUEL);
            }
        });
        addStandardInventorySlots(inventory, 8, 84);
    }

    public ItemStack gear() {
        return station.getItem(GEAR_SLOT);
    }

    /** Installs the upgrade, one gem each, while it still fits (so a stack of Fortune adds level after level). */
    @Override
    public void slotsChanged(net.minecraft.world.Container container) {
        super.slotsChanged(container);
        if (installing || player.level().isClientSide()) return;
        installing = true;
        boolean installed = false;
        while (true) {
            ItemStack upgrade = station.getItem(UPGRADE_SLOT);
            Ability ability = ModAbilities.abilityOf(upgrade);
            ItemStack fuel = station.getItem(FUEL_SLOT);
            if (ability == null || gear().isEmpty() || fuel.isEmpty()) break;
            ItemStack result = ModAbilities.install(gear(), ability);
            if (result.isEmpty()) break;
            station.setItem(GEAR_SLOT, result);
            upgrade.shrink(1);
            station.setItem(UPGRADE_SLOT, upgrade);
            fuel.shrink(1);
            station.setItem(FUEL_SLOT, fuel);
            installed = true;
        }
        installing = false;
        if (installed) {
            access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F));
        }
    }

    /** Button id = the ability's ordinal: take one of that upgrade out and give it back. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= Ability.values().length) return false;
        Ability ability = Ability.values()[id];
        if (!ModAbilities.get(gear()).has(ability)) return false;
        installing = true; // don't reinstall straight from the upgrade slot
        station.setItem(GEAR_SLOT, ModAbilities.remove(gear(), ability));
        installing = false;
        player.getInventory().placeItemBackInInventory(new ItemStack(ModAbilities.UPGRADES.get(ability).get()), Prediction.SERVER_ONLY);
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 1.0F));
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < STATION_SLOTS) {
            if (!moveItemStackTo(stack, STATION_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.is(FUEL)) {
            if (!moveItemStackTo(stack, FUEL_SLOT, FUEL_SLOT + 1, false)) return ItemStack.EMPTY;
        } else if (ModAbilities.abilityOf(stack) != null) {
            if (!moveItemStackTo(stack, UPGRADE_SLOT, UPGRADE_SLOT + 1, false)) return ItemStack.EMPTY;
        } else if (stack.is(ModAbilities.UPGRADEABLE)) {
            if (!moveItemStackTo(stack, GEAR_SLOT, GEAR_SLOT + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    /** Hand back whatever is left in the station. */
    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, station));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModAbilities.UPGRADE_STATION.get());
    }
}
