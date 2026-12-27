package net.bentleybear.abracadabra.casting;

import net.bentleybear.abracadabra.block.Wrenchable;
import net.bentleybear.abracadabra.machine.Foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import org.jspecify.annotations.Nullable;

/** Fills up with exactly the metal for one thing, which then cools. */
public class CastingEntity extends BaseContainerBlockEntity implements WorldlyContainer, Wrenchable {

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    private static final int[] SLOTS = {INPUT, OUTPUT};

    /** What a fluid becomes in here, how much of it that takes and how long it cools. */
    private record Cast(ItemStack result, int amount, int time) {
    }

    private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    /** Ticks it has cooled, once full. */
    private int cooling;
    /** Where metal is pouring in from, for the client to draw. */
    private @Nullable Direction pouring;
    private long lastPour;
    private boolean unsent;
    /** The client only knows these from the server. */
    private int amount;
    private int time;

    final FluidStacksResourceHandler tank = new FluidStacksResourceHandler(1, CastingRecipe.MAX_AMOUNT) {
        @Override
        public boolean isValid(int index, FluidResource resource) {
            return cast(resource.getFluid()) != null;
        }

        @Override
        protected int getCapacity(int index, FluidResource resource) {
            Cast cast = resource.isEmpty() ? null : cast(resource.getFluid());
            return cast == null ? 0 : cast.amount;
        }

        /** Once in, it stays. */
        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        protected void onContentsChanged(int index, FluidStack previous) {
            changed();
        }
    };

    public CastingEntity(BlockPos pos, BlockState state) {
        super(Casting.ENTITY.get(), pos, state);
    }

    private boolean isBasin() {
        return ((CastingBlock) getBlockState().getBlock()).basin;
    }

    /** What a fluid would become now, or null if it isn't for here. */
    private @Nullable Cast cast(Fluid fluid) {
        return getItem(OUTPUT).isEmpty() ? cast(fluid, getItem(INPUT)) : null;
    }

    private @Nullable Cast cast(Fluid fluid, ItemStack input) {
        if (!input.isEmpty()) {
            if (!(level instanceof ServerLevel server)) return null;
            return server.recipeAccess().getRecipeFor(Casting.RECIPE.get(), new CastingRecipe.Input(input, fluid), server)
                    .map(holder -> new Cast(holder.value().result().create(), holder.value().amount(), holder.value().time())).orElse(null);
        }
        if (isBasin() && getBlockState().getValue(CastingBlock.ALTERNATE)) return null;
        Foundry.Metal metal = Foundry.metal(fluid);
        if (metal == null) return null;
        Foundry.Form form = isBasin() ? Foundry.Form.BLOCK : CastingBlock.cast(getBlockState()).form(metal);
        if (form == null || metal.items().get(form).isEmpty()) return null;
        return new Cast(new ItemStack(metal.items().get(form).getFirst()), metal.amount(form), form.time);
    }

    /** Takes what it can of a Foundry's metal in a tick: the one at the bottom, or more of what is in here already. False if that was nothing. */
    boolean pour(ResourceHandler<FluidResource> from, int most, Direction side) {
        FluidResource metal = tank.getResource(0).isEmpty() ? from.getResource(0) : tank.getResource(0);
        if (ResourceHandlerUtil.move(from, tank, metal::equals, most, null) == 0) return false;
        lastPour = level.getGameTime();
        if (pouring != side) {
            pouring = side;
            changed();
        }
        return true;
    }

    /** Has some metal, but not enough. */
    boolean isHalfFull() {
        FluidStack stored = stored();
        Cast cast = stored.isEmpty() ? null : cast(stored.getFluid());
        return cast != null && stored.getAmount() < cast.amount;
    }

    static void tick(Level level, BlockPos pos, BlockState state, CastingEntity casting) {
        if (!(level instanceof ServerLevel server)) {
            if (casting.cooling > 0 && casting.cooling < casting.time) casting.cooling++;
            return;
        }
        casting.serverTick(server);
    }

    private void serverTick(ServerLevel level) {
        FluidStack stored = stored();
        Cast cast = stored.isEmpty() ? null : cast(stored.getFluid());
        boolean send = false;
        if (cast == null || stored.getAmount() < cast.amount) {
            cooling = 0;
        } else if (++cooling >= cast.time) {
            // More comes in only after this, so the input is still the one it was poured over.
            items.set(INPUT, ItemStack.EMPTY);
            items.set(OUTPUT, cast.result);
            tank.set(0, FluidResource.EMPTY, 0);
            cooling = 0;
            send = true;
            level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.25F, 1.5F);
        } else {
            setChanged();
            send = cooling == 1;
        }
        if (pouring != null && level.getGameTime() - lastPour > 2) {
            pouring = null;
            send = true;
        }
        // Not every tick while it fills up.
        if (send || unsent && level.getGameTime() % 3 == 0) {
            unsent = false;
            amount = cast == null ? 0 : cast.amount;
            time = cast == null ? 0 : cast.time;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** An item is in or out, or metal. */
    private void changed() {
        unsent = true;
        setChanged();
    }

    // --------------------------------------------------
    // ITEMS
    // --------------------------------------------------

    /** What it made, or an item that has nothing poured over it yet. */
    ItemStack takeOut() {
        ItemStack taken = getItem(OUTPUT).isEmpty() && stored().isEmpty() ? removeItem(INPUT, 1) : removeItemNoUpdate(OUTPUT);
        if (!taken.isEmpty()) changed();
        return taken;
    }

    /** An item for a basin, also after a Foundry began to fill it if that metal goes over it. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot != INPUT || !isBasin() || stack.isEmpty() || !isEmpty() || !(level instanceof ServerLevel server)) return false;
        FluidStack stored = stored();
        if (!stored.isEmpty()) {
            Cast cast = cooling > 0 ? null : cast(stored.getFluid(), stack);
            return cast != null && cast.amount >= stored.getAmount();
        }
        return server.recipeAccess().recipeMap().byType(Casting.RECIPE.get()).stream()
                .anyMatch(holder -> holder.value().ingredient().test(stack) && !holder.value().fluids().isEmpty());
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        super.setItem(slot, stack);
        changed();
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack removed = super.removeItem(slot, count);
        if (!removed.isEmpty()) changed();
        return removed;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public int getContainerSize() {
        return 2;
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
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUT;
    }

    // --------------------------------------------------
    // FOR THE RENDERER AND JADE
    // --------------------------------------------------

    public FluidStack stored() {
        return tank.getResource(0).toStack(tank.getAmountAsInt(0));
    }

    /** How full it is, from 0 to 1. */
    public float filled() {
        return amount == 0 ? 0 : Math.min(1, (float) tank.getAmountAsInt(0) / amount);
    }

    /** How much it has cooled, from 0 to 1. */
    public float cooled() {
        return time == 0 ? 0 : Math.min(1, (float) cooling / time);
    }

    /** How much it takes for what it makes, in millibuckets. 0 while it is empty. */
    public int needed() {
        return amount;
    }

    /** Ticks until it is done, or 0 if it isn't cooling. */
    public int coolingLeft() {
        return cooling == 0 ? 0 : Math.max(0, time - cooling);
    }

    public @Nullable Direction pouring() {
        return pouring;
    }

    // --------------------------------------------------
    // SAVING AND SYNCING
    // --------------------------------------------------

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    /** It has no screen. */
    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        throw new UnsupportedOperationException();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        tank.serialize(output.child("tank"));
        output.putInt("cooling", cooling);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(2, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        input.child("tank").ifPresent(tank::deserialize);
        cooling = input.getIntOr("cooling", 0);
        // Only from getUpdateTag. A server works them out in its first tick.
        amount = input.getIntOr("amount", 0);
        time = input.getIntOr("time", 0);
        int side = input.getIntOr("pouring", -1);
        pouring = side < 0 ? null : Direction.values()[side];
        unsent = true;
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        tag.putInt("amount", amount);
        tag.putInt("time", time);
        if (pouring != null) tag.putInt("pouring", pouring.ordinal());
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Keep what it is set to make. */
    @Override
    public void wrenched(ItemStack stack, CompoundTag data) {
        if (getBlockState() != getBlockState().getBlock().defaultBlockState()) {
            stack.set(DataComponents.BLOCK_STATE, isBasin() ? BlockItemStateProperties.EMPTY.with(CastingBlock.ALTERNATE, getBlockState())
                    : BlockItemStateProperties.EMPTY.with(CastingBlock.CAST, getBlockState()));
        }
    }
}
