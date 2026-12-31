package net.bentleybear.abracadabra.machine;

import static net.bentleybear.abracadabra.machine.MachineSetting.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Every machine: its slots, its screen buttons and its block entity. Simple machines work on
 * the block in front of them; advanced ones run on power and work on an area.
 */
public enum MachineType {
    SIMPLE_BLOCK_BREAKER(BlockBreakerEntity::new, 1, 0, REDSTONE, SPEED),
    ADVANCED_BLOCK_BREAKER(BlockBreakerEntity::new, 1, 9, REDSTONE, SPEED),
    SIMPLE_BLOCK_PLACER(BlockPlacerEntity::new, 1, 0, REDSTONE, SPEED, DIRECTION),
    ADVANCED_BLOCK_PLACER(BlockPlacerEntity::new, 9, 0, REDSTONE, SPEED, DIRECTION),
    SIMPLE_CLICKER(ClickerEntity::new, 1, 0, REDSTONE, SPEED, DIRECTION, CLICK_TYPE, CLICK_TARGET, SNEAK),
    ADVANCED_CLICKER(ClickerEntity::new, 1, 9, REDSTONE, SPEED, DIRECTION, CLICK_TYPE, CLICK_TARGET, SNEAK),
    SIMPLE_DROPPER(DropperEntity::new, 1, 0, REDSTONE, SPEED, DROP_COUNT),
    ADVANCED_DROPPER(DropperEntity::new, 9, 0, REDSTONE, SPEED, DROP_COUNT),
    SIMPLE_SWAPPER(BlockSwapperEntity::new, 0, 0, REDSTONE, SPEED, SWAP_BLOCKS, SWAP_ENTITIES),
    ADVANCED_SWAPPER(BlockSwapperEntity::new, 0, 9, REDSTONE, SPEED, SWAP_BLOCKS, SWAP_ENTITIES),
    SIMPLE_SENSOR(SensorEntity::new, 0, 1, SPEED, SENSE_TARGET, COMPARE, SENSE_AMOUNT, STRONG_SIGNAL),
    ADVANCED_SENSOR(SensorEntity::new, 0, 9, SPEED, SENSE_TARGET, COMPARE, SENSE_AMOUNT, STRONG_SIGNAL),
    SIMPLE_FLUID_COLLECTOR(FluidCollectorEntity::new, 1, 0, REDSTONE, SPEED),
    ADVANCED_FLUID_COLLECTOR(FluidCollectorEntity::new, 1, 9, REDSTONE, SPEED),
    SIMPLE_FLUID_PLACER(FluidPlacerEntity::new, 1, 0, REDSTONE, SPEED),
    ADVANCED_FLUID_PLACER(FluidPlacerEntity::new, 1, 0, REDSTONE, SPEED),
    ITEM_COLLECTOR(ItemCollectorEntity::new, 0, 9, REDSTONE, SPEED, PICKUP_DELAY),
    EXPERIENCE_HOLDER(ExperienceHolderEntity::new, 1, 0, REDSTONE, STORE_XP, TAKE_XP, TARGET_LEVEL, COLLECT_ORBS, OWNER_ONLY),
    PLAYER_ACCESSOR(PlayerAccessorEntity::new, 0, 0, SIDE_DOWN, SIDE_UP, SIDE_NORTH, SIDE_SOUTH, SIDE_WEST, SIDE_EAST),
    FUEL_GENERATOR(GeneratorEntity::new, 2, 0),
    LAVA_GENERATOR(GeneratorEntity::new, 2, 0),
    FORGER(ForgerEntity::new, ForgingRecipe.MAX_INGREDIENTS + 2, 0, REDSTONE, SHOW_RECIPES),
    FOUNDRY(FoundryEntity::new, FoundryEntity.INPUTS + 2, 0, REDSTONE);

    interface Factory {
        MachineBlockEntity create(MachineType type, BlockPos pos, BlockState state);
    }

    final Factory factory;
    public final int slots;
    public final int filterSlots;
    public final List<MachineSetting> settings;

    MachineType(Factory factory, int slots, int filterSlots, MachineSetting... settings) {
        this.factory = factory;
        this.slots = slots;
        this.filterSlots = filterSlots;
        List<MachineSetting> list = new ArrayList<>(List.of(settings));
        // Not isAdvanced() and so on in here: they compare with constants that don't exist yet.
        if (filterSlots > 0) list.addAll(List.of(FILTER_MODE, MATCH_COMPONENTS));
        boolean area = name().startsWith("ADVANCED") || name().equals("ITEM_COLLECTOR") || name().equals("EXPERIENCE_HOLDER");
        if (area) {
            // A dropper has a place to drop at rather than an area.
            list.add(SHOW_AREA);
            if (!name().equals("ADVANCED_DROPPER")) list.addAll(List.of(RADIUS_X, RADIUS_Y, RADIUS_Z));
            list.addAll(List.of(OFFSET_X, OFFSET_Y, OFFSET_Z));
        }
        this.settings = List.copyOf(list);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isAdvanced() {
        return name().startsWith("ADVANCED");
    }

    /** With a window and a fire on the side it faces, see {@link FurnaceFrontBlock}. */
    public boolean hasFront() {
        return this == FOUNDRY || this == FORGER;
    }

    public boolean isGenerator() {
        return this == FUEL_GENERATOR || this == LAVA_GENERATOR;
    }

    public boolean hasArea() {
        return settings.contains(SHOW_AREA);
    }

    public boolean hasEnergy() {
        return isAdvanced() || isGenerator() || this == FORGER;
    }

    /** The most power it holds. */
    public int energyCapacity() {
        return isAdvanced() ? 100_000 : 1_000_000;
    }

    /** The slot for what the machine makes, or -1. Nothing can be put in it. */
    public int outputSlot() {
        return this == FORGER ? ForgerEntity.OUTPUT : -1;
    }

    /** The slot that charges the item in it, or -1. The Forger's takes power from the item instead. */
    public int chargeSlot() {
        return switch (this) {
            case LAVA_GENERATOR -> 0;
            case FUEL_GENERATOR -> 1;
            case FORGER -> ForgerEntity.OUTPUT + 1;
            default -> -1;
        };
    }

    /** The slot for a bucket or tank, or -1. The last, but for {@link #moltenSlot}. In the Forger, the tanks themselves are clicked. */
    public int fluidSlot() {
        if (this == FORGER) return -1;
        if (this == FOUNDRY) return FoundryEntity.INPUTS;
        return hasFluid() || this == EXPERIENCE_HOLDER ? slots - 1 : -1;
    }

    /** The slot for a bucket or tank of molten metal, or -1. */
    public int moltenSlot() {
        return this == FOUNDRY ? FoundryEntity.INPUTS + 1 : -1;
    }

    /** Whether a bucket or tank goes in this slot, one at a time. */
    public boolean isFluidSlot(int slot) {
        return slot >= 0 && (slot == fluidSlot() || slot == moltenSlot());
    }

    /** Whether it has a second tank, for molten metal. */
    public boolean hasMolten() {
        return this == FORGER || this == FOUNDRY;
    }

    public boolean hasFluid() {
        return this == LAVA_GENERATOR || this == FORGER || this == FOUNDRY || name().contains("FLUID");
    }

    /** Sits on the block it was placed against and faces it, like a collector on a chest. */
    public boolean isAttached() {
        return this == ITEM_COLLECTOR || this == EXPERIENCE_HOLDER;
    }

    /** The radius a new machine starts with. */
    int startRadius() {
        return this == ITEM_COLLECTOR ? 5 : this == EXPERIENCE_HOLDER ? 3 : 0;
    }

    /** How much wider the machine's part of the screen is than the inventory's. */
    public int extraWidth() {
        return isAdvanced() ? 60 : isAttached() ? 20 : 0;
    }
}
