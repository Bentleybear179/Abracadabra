package net.bentleybear.abracadabra.machine;

import java.util.function.Predicate;

import net.minecraft.core.NonNullList;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * The metals in a Foundry, on top of each other. They share the room, and the first is at the bottom: that is the one
 * that is poured.
 */
class FoundryTank extends FluidStacksResourceHandler {

    static final int LAYERS = 8;

    private final Predicate<FluidResource> accepts;
    private final Runnable changed;

    FoundryTank(int capacity, Predicate<FluidResource> accepts, Runnable changed) {
        super(LAYERS, capacity);
        this.accepts = accepts;
        this.changed = changed;
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return accepts.test(resource);
    }

    /** One tank for whoever asks how much goes in, and not eight. */
    @Override
    protected int getCapacity(int index, FluidResource resource) {
        return index > 0 && resource.isEmpty() ? 0 : super.getCapacity(index, resource);
    }

    int room() {
        int room = capacity;
        for (int i = 0; i < size(); i++) room -= getAmountAsInt(i);
        return Math.max(0, room);
    }

    /** The layer that takes a fluid: the one it is in already, or a new one on top. -1 if there are too many. */
    private int layerFor(FluidResource resource) {
        int top = 0;
        for (int i = 0; i < size(); i++) {
            if (getAmountAsInt(i) == 0) continue;
            if (getResource(i).equals(resource)) return i;
            top = i + 1;
        }
        return top < size() ? top : -1;
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
        int most = Math.min(amount, room());
        return most <= 0 || index != layerFor(resource) ? 0 : super.insert(index, resource, most, transaction);
    }

    /** Adds what has melted, to the same metal from another mod if that is what is in here. False if it doesn't fit. */
    boolean add(Foundry.Metal metal, int amount, boolean simulate) {
        if (amount > room()) return false;
        FluidResource resource = FluidResource.of(metal.fluids().getFirst());
        for (int i = 0; i < size(); i++) {
            if (getAmountAsInt(i) > 0 && metal.fluids().contains(getResource(i).getFluid())) resource = getResource(i);
        }
        int layer = layerFor(resource);
        if (layer < 0) return false;
        if (!simulate) set(layer, resource, getAmountAsInt(layer) + amount);
        return true;
    }

    /** Moves a metal to the bottom, and the ones that were under it up. */
    void toBottom(Fluid fluid) {
        for (int i = 1; i < size(); i++) {
            if (getAmountAsInt(i) == 0 || getResource(i).getFluid() != fluid) continue;
            FluidResource resource = getResource(i);
            int amount = getAmountAsInt(i);
            for (int j = i; j > 0; j--) set(j, getResource(j - 1), getAmountAsInt(j - 1));
            set(0, resource, amount);
            return;
        }
    }

    /** Lets the layers above one that has run out sink. */
    void settle() {
        int bottom = 0;
        for (int i = 0; i < size(); i++) {
            int amount = getAmountAsInt(i);
            if (amount == 0) continue;
            if (i != bottom) {
                set(bottom, getResource(i), amount);
                set(i, FluidResource.EMPTY, 0);
            }
            bottom++;
        }
    }

    @Override
    protected void onContentsChanged(int index, FluidStack previous) {
        changed.run();
    }

    /** Has all its layers again, however many were saved. */
    @Override
    public void deserialize(ValueInput input) {
        super.deserialize(input);
        NonNullList<FluidStack> layers = NonNullList.withSize(LAYERS, FluidStack.EMPTY);
        for (int i = 0; i < Math.min(LAYERS, stacks.size()); i++) layers.set(i, stacks.get(i));
        setStacks(layers);
    }
}
