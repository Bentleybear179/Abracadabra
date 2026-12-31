package net.bentleybear.abracadabra.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.bentleybear.abracadabra.Abracadabra;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.neoforged.neoforge.transfer.ResourceHandler;
import java.util.UUID;
import java.util.stream.IntStream;

import net.bentleybear.abracadabra.block.Wrenchable;
import net.bentleybear.abracadabra.gadget.CreatureCatcherItem;
import net.bentleybear.abracadabra.gadget.Gadgets;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import org.jspecify.annotations.Nullable;

/**
 * What all machines have in common: settings, filter, area, redstone control, power, a tank and
 * the timing of their work. A machine overrides {@link #run} or, to go through its area one block
 * at a time, {@link #work}.
 */
public abstract class MachineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, Wrenchable {

    public static final int TANK_CAPACITY = 8000;
    /** Power an advanced machine uses for each thing it does. */
    static final int ENERGY_COST = 50;
    /** A machine that finds nothing to do waits at least this long before it looks again. */
    private static final int IDLE_TICKS = 10;

    // After the settings, the menu gets these numbers. They travel as shorts, so big ones are split.
    static final int ENERGY_LOW = 0;
    static final int ENERGY_HIGH = 1;
    static final int FLUID = 2;
    static final int FLUID_AMOUNT = 3;
    static final int STATUS_LOW = 4;
    static final int STATUS_HIGH = 5;
    static final int POWER = 6;
    static final int MOLTEN = 7;
    static final int MOLTEN_AMOUNT = 8;
    /** One for each of a Foundry's slots. */
    static final int HEAT = 9;
    /** The fluid and amount of each layer in a Foundry, from the bottom. */
    static final int LAYERS = HEAT + FoundryEntity.INPUTS;
    static final int EXTRA_DATA = LAYERS + 2 * FoundryTank.LAYERS;

    public final MachineType type;
    private final int[] settings;
    private NonNullList<ItemStack> items;
    /** The filter's items are only pictures of the real ones. */
    final SimpleContainer filter;
    final @Nullable SimpleEnergyHandler energy;
    final @Nullable FluidStacksResourceHandler tank;
    /** A second tank that only takes {@link #MOLTEN_FLUIDS}. The other one doesn't take those. */
    final @Nullable FluidStacksResourceHandler moltenTank;
    private final @Nullable ResourceHandler<FluidResource> tanks;
    private final List<FluidSlot> fluidSlots = new ArrayList<>();

    @Nullable UUID owner;
    private String ownerName = "";

    private int timer;
    private boolean started;
    private boolean signal;
    /** With redstone set to pulse: a pulse came in and its work isn't finished. */
    private boolean pulsed;
    /** Where in the area to carry on. */
    private int cursor;
    private @Nullable MachinePlayer player;

    protected MachineBlockEntity(MachineType type, BlockPos pos, BlockState state) {
        super(Machines.ENTITY.get(), pos, state);
        this.type = type;
        settings = type.settings.stream().mapToInt(setting -> setting.name().startsWith("RADIUS_") ? type.startRadius() : setting.defaultValue).toArray();
        if (type.isAdvanced()) {
            // Start with just the block in front, like the simple machines.
            Direction facing = state.getValue(MachineBlock.FACING);
            settings[type.settings.indexOf(MachineSetting.OFFSET_X)] = facing.getStepX();
            settings[type.settings.indexOf(MachineSetting.OFFSET_Y)] = facing.getStepY();
            settings[type.settings.indexOf(MachineSetting.OFFSET_Z)] = facing.getStepZ();
        }
        items = NonNullList.withSize(type.slots, ItemStack.EMPTY);
        filter = new SimpleContainer(type.filterSlots) {
            @Override
            public void setChanged() {
                super.setChanged();
                MachineBlockEntity.this.setChanged();
            }

            @Override
            public boolean stillValid(Player player) {
                return MachineBlockEntity.this.stillValid(player);
            }
        };
        // Generators only give power and the others only take it.
        energy = !type.hasEnergy() ? null : new SimpleEnergyHandler(type.energyCapacity(), type.isGenerator() ? 0 : type.energyCapacity(), type.isGenerator() ? type.energyCapacity() : 0) {
            @Override
            protected void onEnergyChanged(int previous) {
                setChanged();
            }
        };
        tank = type.hasFluid() ? newTank(resource -> !(type.hasMolten() && isMolten(resource)) && acceptsFluid(resource)) : null;
        moltenTank = type == MachineType.FOUNDRY ? new FoundryTank(TANK_CAPACITY, MachineBlockEntity::isMolten, this::setChanged)
                : type.hasMolten() ? newTank(MachineBlockEntity::isMolten) : null;
        tanks = moltenTank == null ? tank : new CombinedResourceHandler<>(type == MachineType.FOUNDRY ? new FuelTank(tank) : tank, moltenTank);
        if (type.fluidSlot() >= 0) fluidSlots.add(new FluidSlot(type.fluidSlot(), "fluid_move", moltenTank == null ? this::fluids : () -> tank));
        if (type.moltenSlot() >= 0) fluidSlots.add(new FluidSlot(type.moltenSlot(), "molten_move", () -> moltenTank));
    }

    /** Fuel can be put in from outside but not taken out, so pipes and buckets get the metal. */
    private static class FuelTank extends DelegatingResourceHandler<FluidResource> {
        FuelTank(ResourceHandler<FluidResource> tank) {
            super(tank);
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public int extract(FluidResource resource, int amount, TransactionContext transaction) {
            return 0;
        }
    }

    private FluidStacksResourceHandler newTank(Predicate<FluidResource> accepts) {
        return new FluidStacksResourceHandler(1, TANK_CAPACITY) {
            @Override
            public boolean isValid(int index, FluidResource resource) {
                return accepts.test(resource);
            }

            @Override
            protected void onContentsChanged(int index, FluidStack previous) {
                setChanged();
            }
        };
    }

    /** Molten metals, which have a tank of their own in the Forger. So does any the {@link Foundry} knows. */
    static final TagKey<Fluid> MOLTEN_FLUIDS = TagKey.create(Registries.FLUID, Identifier.fromNamespaceAndPath(Abracadabra.MODID, "molten"));

    private static boolean isMolten(FluidResource resource) {
        return resource.is(MOLTEN_FLUIDS) || Foundry.metal(resource.getFluid()) != null;
    }

    protected boolean acceptsFluid(FluidResource resource) {
        return true;
    }

    /** What pipes and buckets fill and empty, if anything. */
    @Nullable ResourceHandler<FluidResource> fluids() {
        return tanks;
    }

    /** Called when somebody places the machine. */
    void placed(@Nullable LivingEntity by) {
        if (by instanceof Player player) {
            owner = player.getUUID();
            ownerName = player.getGameProfile().name();
        }
        sync();
    }

    @Override
    public boolean mayWrench(Player player) {
        return mayConfigure(player);
    }

    @Override
    public void wrenched(ItemStack stack, CompoundTag data) {
        // Whoever places it is the new owner.
        data.remove("owner");
        data.remove("owner_name");
        if (type.isAdvanced() && center().equals(worldPosition.relative(facing()))) {
            // It stays in front, whichever way the machine faces next.
            CompoundTag saved = data.getCompoundOrEmpty("settings");
            for (MachineSetting offset : new MachineSetting[] {MachineSetting.OFFSET_X, MachineSetting.OFFSET_Y, MachineSetting.OFFSET_Z}) saved.remove(offset.id());
        }
    }

    public Direction facing() {
        return getBlockState().getValue(MachineBlock.FACING);
    }

    boolean isOwner(Player player) {
        return owner == null || owner.equals(player.getUUID());
    }

    /** Whether a player may open the screen. */
    boolean mayConfigure(Player player) {
        return true;
    }

    // --------------------------------------------------
    // SETTINGS
    // --------------------------------------------------

    public int get(MachineSetting setting) {
        int index = type.settings.indexOf(setting);
        return index < 0 ? setting.defaultValue : settings[index];
    }

    public boolean isSet(MachineSetting setting) {
        return get(setting) != 0;
    }

    public void set(MachineSetting setting, int value) {
        int index = type.settings.indexOf(setting);
        if (index < 0) return;
        settings[index] = Math.clamp(value, setting.min, setting.max);
        // Start over, so half-finished work doesn't mix old and new settings.
        cursor = 0;
        if (setting == MachineSetting.REDSTONE) pulsed = false;
        settingChanged(setting);
        sync();
    }

    protected void settingChanged(MachineSetting setting) {
    }

    /** A click on an action button. */
    protected void action(ServerPlayer player, MachineSetting setting, boolean all, boolean fast) {
    }

    // --------------------------------------------------
    // AREA AND FILTER
    // --------------------------------------------------

    /** The middle of the area: the block in front for simple machines. */
    public BlockPos center() {
        if (!type.hasArea()) return worldPosition.relative(facing());
        return worldPosition.offset(get(MachineSetting.OFFSET_X), get(MachineSetting.OFFSET_Y), get(MachineSetting.OFFSET_Z));
    }

    public AABB area() {
        return new AABB(center()).inflate(get(MachineSetting.RADIUS_X), get(MachineSetting.RADIUS_Y), get(MachineSetting.RADIUS_Z));
    }

    /** How many blocks the area has. */
    protected int areaSize() {
        return (get(MachineSetting.RADIUS_X) * 2 + 1) * (get(MachineSetting.RADIUS_Y) * 2 + 1) * (get(MachineSetting.RADIUS_Z) * 2 + 1);
    }

    /** Block number {@code index} of the area, from the top layer down. */
    protected BlockPos areaPos(int index) {
        int x = get(MachineSetting.RADIUS_X);
        int y = get(MachineSetting.RADIUS_Y);
        int z = get(MachineSetting.RADIUS_Z);
        int width = x * 2 + 1;
        int length = z * 2 + 1;
        return center().offset(index % width - x, y - index / (width * length), index / width % length - z);
    }

    /** Whether the filter lets an item through. An empty filter lets everything through. */
    protected boolean allows(ItemStack stack) {
        if (filter.isEmpty()) return true;
        boolean listed = false;
        for (ItemStack wanted : filter) {
            if (wanted.isEmpty()) continue;
            listed |= isSet(MachineSetting.MATCH_COMPONENTS) ? ItemStack.isSameItemSameComponents(wanted, stack) : ItemStack.isSameItem(wanted, stack);
        }
        return listed == isSet(MachineSetting.FILTER_MODE);
    }

    /** The same for a block, which is in the filter as its item. */
    protected boolean allows(BlockState state) {
        if (filter.isEmpty()) return true;
        boolean listed = false;
        for (ItemStack wanted : filter) {
            listed |= wanted.getItem() instanceof BlockItem item && state.is(item.getBlock());
        }
        return listed == isSet(MachineSetting.FILTER_MODE);
    }

    /**
     * The same for a creature, which is in the filter as a full Creature Catcher, a spawn egg
     * or, for a player, a name tag with their name; or for a dropped item.
     */
    protected boolean allows(Entity entity) {
        if (entity instanceof ItemEntity item) return allows(item.getItem());
        if (filter.isEmpty()) return true;
        boolean listed = false;
        for (ItemStack wanted : filter) {
            listed |= wanted.getItem() instanceof CreatureCatcherItem ? CreatureCatcherItem.matches(wanted, entity, isSet(MachineSetting.MATCH_COMPONENTS))
                    : wanted.getItem() instanceof SpawnEggItem && SpawnEggItem.spawnsEntity(wanted, entity.getType())
                    || wanted.is(Items.NAME_TAG) && wanted.has(DataComponents.CUSTOM_NAME) && entity instanceof Player player
                    && wanted.getHoverName().getString().equalsIgnoreCase(player.getGameProfile().name());
        }
        return listed == isSet(MachineSetting.FILTER_MODE);
    }

    /** The same for a fluid, which is in the filter as its bucket. */
    protected boolean allows(Fluid fluid) {
        if (filter.isEmpty()) return true;
        boolean listed = false;
        for (ItemStack wanted : filter) {
            listed |= !wanted.isEmpty() && FluidUtil.getFirstStackContained(wanted).is(fluid);
        }
        return listed == isSet(MachineSetting.FILTER_MODE);
    }

    // --------------------------------------------------
    // WORKING
    // --------------------------------------------------

    void setSignal(boolean on) {
        if (on && !signal && started && get(MachineSetting.REDSTONE) == 3) {
            pulsed = true;
            cursor = 0;
            timer = Integer.MAX_VALUE - 1; // straight away
        }
        signal = on;
    }

    /** Whether redstone lets the machine run. */
    protected boolean isActive() {
        return switch (get(MachineSetting.REDSTONE)) {
            case 1 -> !signal;
            case 2 -> signal;
            case 3 -> pulsed;
            default -> true;
        };
    }

    void serverTick(ServerLevel level) {
        if (!started) {
            signal = level.hasNeighborSignal(worldPosition);
            started = true;
        }
        if (player != null) player.getCooldowns().tick();
        fluidSlots.forEach(FluidSlot::move);
        tick(level);
        if (type.chargeSlot() >= 0) charge();
        if (timer < Integer.MAX_VALUE) timer++;
        if (timer < get(MachineSetting.SPEED) || !isActive() || isBusy()) return;
        if (type.isAdvanced() && energy.getAmountAsInt() < ENERGY_COST) return;
        timer = 0;
        int done = run(level);
        if (done > 0) {
            if (type.isAdvanced()) energy.set(Math.max(0, energy.getAmountAsInt() - done * ENERGY_COST));
            setChanged();
        } else {
            timer = Math.min(0, get(MachineSetting.SPEED) - IDLE_TICKS);
        }
    }

    /** Something to do every tick, whatever the speed and redstone settings say. */
    protected void tick(ServerLevel level) {
    }

    /** Still at the last piece of work. */
    protected boolean isBusy() {
        return false;
    }

    /** Do some work, and return how many things were done. By default, the next block of the area that needs it. */
    protected int run(ServerLevel level) {
        int size = areaSize();
        while (cursor < size) {
            BlockPos pos = areaPos(cursor++);
            if (!pos.equals(worldPosition) && level.isLoaded(pos) && level.isInWorldBounds(pos) && work(level, pos)) {
                if (cursor >= size) finishRound();
                return 1;
            }
        }
        finishRound();
        return 0;
    }

    /** Been through the whole area: start again, or wait for the next pulse. */
    protected final void finishRound() {
        cursor = 0;
        pulsed = false;
    }

    /** Work on one block of the area. False if there was nothing to do there. */
    protected boolean work(ServerLevel level, BlockPos pos) {
        return false;
    }

    protected MachinePlayer player(ServerLevel level) {
        if (player == null || player.level() != level) player = new MachinePlayer(level, owner, ownerName);
        return player;
    }

    /** The way the machine's player looks. */
    protected Direction look() {
        int direction = get(MachineSetting.DIRECTION);
        return direction == 0 ? facing() : Direction.values()[direction - 1];
    }

    static void dropItem(Level level, Vec3 at, Vec3 motion, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, at.x, at.y - 0.125, at.z, stack);
        item.setDeltaMovement(motion);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    // --------------------------------------------------
    // CHARGING SLOT AND FLUID SLOTS
    // --------------------------------------------------

    /** Power per tick into the item in the charging slot, and into each block next to a generator. More than any fuel makes. */
    static final int POWER_OUTPUT = 4000;

    /** Which way fluid moves. Decided when an item comes in, or a bucket would be filled and emptied forever. */
    private enum FluidMove {
        NONE, INTO_MACHINE, INTO_ITEM
    }

    /** The power in an item, or null if it doesn't hold any. */
    static @Nullable EnergyHandler battery(ItemStack stack) {
        return stack.isEmpty() ? null : ItemAccess.forStack(stack).getCapability(Capabilities.Energy.ITEM);
    }

    /** The fluid in a bucket or tank, or null if it's something else. Only to look at: a bucket can't change this way. */
    static @Nullable ResourceHandler<FluidResource> container(ItemStack stack) {
        return stack.isEmpty() ? null : ItemAccess.forStack(stack).getCapability(Capabilities.Fluid.ITEM);
    }

    /** The power that can be taken from an item, or null. The wands and gem tools don't give theirs to other machines, but do here. */
    private static @Nullable EnergyHandler source(ItemStack stack) {
        return stack.has(Gadgets.WAND_POWER.get())
                ? new ItemAccessEnergyHandler(ItemAccess.forStack(stack), Gadgets.WAND_POWER.get(), Integer.MAX_VALUE, 0, Integer.MAX_VALUE) : battery(stack);
    }

    private static boolean hasPower(ItemStack stack) {
        EnergyHandler source = source(stack);
        return source != null && source.getAmountAsLong() > 0;
    }

    private void charge() {
        if (type == MachineType.FORGER) {
            EnergyHandler source = source(getItem(type.chargeSlot()));
            if (source != null && EnergyHandlerUtil.move(source, energy, POWER_OUTPUT, null) > 0) setChanged();
            return;
        }
        EnergyHandler battery = battery(getItem(type.chargeSlot()));
        if (battery == null || energy.getAmountAsInt() == 0) return;
        try (Transaction transaction = Transaction.openRoot()) {
            int moved = battery.insert(Math.min(POWER_OUTPUT, energy.getAmountAsInt()), transaction);
            if (moved == 0) return;
            transaction.commit();
            energy.set(energy.getAmountAsInt() - moved);
        }
        setChanged();
    }

    /** Throws away what is in a tank. */
    void clear(boolean molten) {
        (molten ? moltenTank : tank).set(0, FluidResource.EMPTY, 0);
    }

    /** A click on a tank with a bucket or tank in hand: what is in it goes into the machine, and an empty one is filled. One of a stack at a time. */
    void clickTank(Player player, AbstractContainerMenu menu, boolean molten) {
        if (menu.getCarried().isEmpty()) return;
        ResourceHandler<FluidResource> item = ItemAccess.forPlayerCursor(player, menu).oneByOne().getCapability(Capabilities.Fluid.ITEM);
        if (item == null) return;
        ResourceHandler<FluidResource> machine = molten ? moltenTank : tank;
        boolean in = ResourceHandlerUtil.move(item, machine, fluid -> true, Integer.MAX_VALUE, null) > 0;
        if (!in && ResourceHandlerUtil.move(machine, item, fluid -> true, Integer.MAX_VALUE, null) == 0) return;
        player.level().playSound(null, player.blockPosition(), in ? SoundEvents.BUCKET_EMPTY : SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** A slot for a bucket or tank, and the machine's tank it fills or empties. */
    private class FluidSlot {
        final int slot;
        /** What {@link #move} is saved as. */
        final String key;
        private final Supplier<ResourceHandler<FluidResource>> machine;
        FluidMove move = FluidMove.NONE;
        /** The item in the slot after the last tick. Another one is a new item. */
        ItemStack last = ItemStack.EMPTY;

        FluidSlot(int slot, String key, Supplier<ResourceHandler<FluidResource>> machine) {
            this.slot = slot;
            this.key = key;
            this.machine = machine;
        }

        /** A bucket or tank with something in it empties into the machine, and an empty one is filled from it. */
        void move() {
            ItemStack stack = getItem(slot);
            if (!ItemStack.matches(stack, last)) {
                move = FluidMove.NONE;
                last = stack.copy();
            }
            if (stack.getCount() != 1) return;
            // The item can turn into another one, so it needs a slot around it.
            SimpleContainer holder = new SimpleContainer(stack.copy());
            ResourceHandler<FluidResource> item = ItemAccess.forHandlerIndexStrict(VanillaContainerWrapper.ofUncached(holder), 0).getCapability(Capabilities.Fluid.ITEM);
            if (item == null) return;
            if (move == FluidMove.NONE) {
                move = ResourceHandlerUtil.findExtractableResource(item, fluid -> true, null) == null ? FluidMove.INTO_ITEM : FluidMove.INTO_MACHINE;
                setChanged();
            }
            boolean in = move == FluidMove.INTO_MACHINE;
            // Of the metals in a Foundry, only the one at the bottom comes out.
            FluidResource bottom = machine.get() == moltenTank ? moltenTank.getResource(0) : null;
            if (ResourceHandlerUtil.move(in ? item : machine.get(), in ? machine.get() : item, fluid -> in || bottom == null || fluid.equals(bottom), Integer.MAX_VALUE, null) == 0) return;
            last = holder.getItem(0).copy();
            setItem(slot, holder.getItem(0));
        }

        /** Whether the bucket or tank in the slot is as empty or full as it was to be. */
        boolean isDone(ItemStack stack) {
            ResourceHandler<FluidResource> item = container(stack);
            if (item == null) return true;
            if (move == FluidMove.NONE || !ItemStack.matches(stack, last)) return false;
            return move == FluidMove.INTO_MACHINE ? ResourceHandlerUtil.isEmpty(item) : ResourceHandlerUtil.isFull(item);
        }
    }

    // --------------------------------------------------
    // SLOTS
    // --------------------------------------------------

    /** Whether an item can be in a slot, as far as that doesn't depend on the machine. The client asks this too. */
    static boolean fits(MachineType type, int slot, ItemStack stack) {
        if (slot == type.outputSlot()) return false;
        if (slot == type.chargeSlot()) return type == MachineType.FORGER ? hasPower(stack) : battery(stack) != null;
        if (type.isFluidSlot(slot)) {
            ResourceHandler<FluidResource> item = container(stack);
            if (item == null || !type.hasMolten()) return item != null;
            // A full one goes to the tank for what is in it, an empty one can be filled from either.
            for (int i = 0; i < item.size(); i++) {
                FluidResource fluid = item.getResource(i);
                if (fluid.isEmpty()) continue;
                if (type == MachineType.FOUNDRY && slot == type.fluidSlot()) return FoundryEntity.isFuel(fluid);
                return isMolten(fluid) == (slot == type.moltenSlot());
            }
            return true;
        }
        if (type == MachineType.FOUNDRY) return Foundry.melting(stack) != null;
        return type != MachineType.FUEL_GENERATOR || stack.has(DataComponents.COOKING_FUEL);
    }

    /** One bucket or tank at a time. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return fits(type, slot, stack) && (!type.isFluidSlot(slot) || getItem(slot).isEmpty());
    }

    @Override
    public int getContainerSize() {
        return type.slots;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return IntStream.range(0, type.slots).toArray();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        for (FluidSlot fluidSlot : fluidSlots) if (slot == fluidSlot.slot) return fluidSlot.isDone(stack);
        if (slot != type.chargeSlot()) return true;
        if (type == MachineType.FORGER) return !hasPower(stack);
        EnergyHandler battery = battery(stack);
        return battery == null || battery.getAmountAsLong() >= battery.getCapacityAsLong();
    }

    // --------------------------------------------------
    // SCREEN
    // --------------------------------------------------

    /** The number behind the status line; what it means depends on the machine. */
    protected int status() {
        return 0;
    }

    /** Power a generator makes per tick with its current fuel, or a Forger uses. At most 65535. */
    protected int power() {
        return 0;
    }

    /** How hot a slot of a Foundry is, from 0 to 100. */
    protected int heat(int slot) {
        return 0;
    }

    private int layer(int index) {
        if (!(moltenTank instanceof FoundryTank layers)) return 0;
        return index % 2 == 0 ? BuiltInRegistries.FLUID.getId(layers.getResource(index / 2).getFluid()) : layers.getAmountAsInt(index / 2);
    }

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index < settings.length) return settings[index];
            int power = energy == null ? 0 : energy.getAmountAsInt();
            return switch (index - settings.length) {
                case ENERGY_LOW -> power & 0xFFFF;
                case ENERGY_HIGH -> power >>> 16;
                case FLUID -> tank == null ? 0 : BuiltInRegistries.FLUID.getId(tank.getResource(0).getFluid());
                case FLUID_AMOUNT -> tank == null ? 0 : tank.getAmountAsInt(0);
                case STATUS_LOW -> status() & 0xFFFF;
                case STATUS_HIGH -> status() >>> 16;
                case POWER -> power();
                case MOLTEN -> moltenTank == null ? 0 : BuiltInRegistries.FLUID.getId(moltenTank.getResource(0).getFluid());
                case MOLTEN_AMOUNT -> moltenTank == null ? 0 : moltenTank.getAmountAsInt(0);
                default -> index - settings.length < LAYERS ? heat(index - settings.length - HEAT) : layer(index - settings.length - LAYERS);
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return settings.length + EXTRA_DATA;
        }
    };

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new MachineMenu(id, inventory, type, this, filter, data);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(type.ordinal());
    }

    // --------------------------------------------------
    // SAVING AND SYNCING
    // --------------------------------------------------

    /** What was behind the window when players were last told. The client knows this one. */
    private Fluid shown = Fluids.EMPTY;

    public final Fluid shownFluid() {
        return shown;
    }

    /** What is behind the window of a machine that {@link MachineType#hasFront}. */
    protected Fluid windowFluid() {
        return Fluids.EMPTY;
    }

    /** Shows players what is in the window, and whether the fire burns. */
    protected final void updateFront(ServerLevel level, boolean lit) {
        if (getBlockState().getValue(FurnaceFrontBlock.LIT) != lit) {
            level.setBlock(worldPosition, getBlockState().setValue(FurnaceFrontBlock.LIT, lit), Block.UPDATE_CLIENTS);
        }
        Fluid now = windowFluid();
        if (now == shown) return;
        shown = now;
        sync();
    }

    /** Send the settings to nearby players, who may be looking at the area outline. */
    final void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        ContainerHelper.saveAllItems(output.child("filter"), filter.getItems());
        saveSettings(output);
        if (energy != null) energy.serialize(output.child("energy"));
        if (tank != null) tank.serialize(output.child("tank"));
        if (moltenTank != null) moltenTank.serialize(output.child("molten"));
        output.storeNullable("owner", UUIDUtil.CODEC, owner);
        output.putString("owner_name", ownerName);
        output.putBoolean("pulsed", pulsed);
        for (FluidSlot slot : fluidSlots) if (slot.move != FluidMove.NONE) output.putInt(slot.key, slot.move.ordinal());
    }

    private void saveSettings(ValueOutput output) {
        ValueOutput saved = output.child("settings");
        for (int i = 0; i < settings.length; i++) saved.putInt(type.settings.get(i).id(), settings[i]);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        // Only in what players are sent. The server finds out in its next tick.
        shown = input.read("shown", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        input.child("settings").ifPresent(saved -> {
            for (int i = 0; i < settings.length; i++) {
                MachineSetting setting = type.settings.get(i);
                settings[i] = Math.clamp(saved.getIntOr(setting.id(), settings[i]), setting.min, setting.max);
            }
        });
        items = NonNullList.withSize(type.slots, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        NonNullList<ItemStack> wanted = NonNullList.withSize(type.filterSlots, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input.childOrEmpty("filter"), wanted);
        for (int i = 0; i < wanted.size(); i++) filter.getItems().set(i, wanted.get(i));
        if (energy != null) input.child("energy").ifPresent(energy::deserialize);
        if (tank != null) input.child("tank").ifPresent(tank::deserialize);
        if (moltenTank != null) input.child("molten").ifPresent(moltenTank::deserialize);
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        ownerName = input.getStringOr("owner_name", "");
        pulsed = input.getBooleanOr("pulsed", false);
        for (FluidSlot slot : fluidSlots) {
            slot.move = FluidMove.values()[Math.clamp(input.getIntOr(slot.key, 0), 0, 2)];
            slot.last = getItem(slot.slot).copy();
        }
        player = null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        // Players only need the settings, for the area outline, and what is in the window.
        try (var problems = new net.minecraft.util.ProblemReporter.ScopedCollector(problemPath(), com.mojang.logging.LogUtils.getLogger())) {
            var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(problems, registries);
            saveSettings(output);
            if (type.hasFront()) output.store("shown", BuiltInRegistries.FLUID.byNameCodec(), windowFluid());
            return output.buildResult();
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player) && mayConfigure(player);
    }
}
