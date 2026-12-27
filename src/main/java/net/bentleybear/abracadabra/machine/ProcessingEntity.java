package net.bentleybear.abracadabra.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;

/** A machine that turns things into other things with power over some time, all of it in {@link #tick}. */
abstract class ProcessingEntity extends MachineBlockEntity {

    protected int progress;
    /** The ticks what it is making takes, or 0 if it isn't making anything. */
    protected int time;
    /** Power used in the last tick; 0 if it stood still. */
    private int using;

    ProcessingEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected int status() {
        return progress << 16 | time;
    }

    @Override
    protected int power() {
        return Math.min(using, 0xFFFF);
    }

    /** What it works with stays in; only what it makes comes out. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return (slot == type.outputSlot() || slot >= type.chargeSlot()) && super.canTakeItemThroughFace(slot, stack, side);
    }

    @Override
    protected final void tick(ServerLevel level) {
        using = 0;
        process(level);
    }

    protected abstract void process(ServerLevel level);

    /** There is nothing to make. */
    protected final void stop() {
        if (progress > 0) setChanged();
        progress = time = 0;
        finishRound();
    }

    /** Works for a tick if there is power for it, with the power spread evenly down to the last FE. True if that finished it. */
    protected final boolean advance(int total) {
        int cost = (int) ((long) total * (progress + 1) / time - (long) total * progress / time);
        if (energy.getAmountAsInt() < cost) return false;
        energy.set(energy.getAmountAsInt() - cost);
        using = cost;
        progress++;
        setChanged();
        if (progress < time) return false;
        progress = 0;
        finishRound();
        return true;
    }

    protected final boolean fits(ItemStack made) {
        ItemStack output = getItem(type.outputSlot());
        return output.isEmpty() || ItemStack.isSameItemSameComponents(output, made) && output.getCount() + made.getCount() <= output.getMaxStackSize();
    }

    protected final void putOut(ItemStack made) {
        ItemStack output = getItem(type.outputSlot());
        if (output.isEmpty()) setItem(type.outputSlot(), made);
        else output.grow(made.getCount());
    }

    protected static FluidStack stored(FluidStacksResourceHandler tank) {
        return tank.getResource(0).toStack(tank.getAmountAsInt(0));
    }

    protected static void use(FluidStacksResourceHandler tank, int amount) {
        int left = tank.getAmountAsInt(0) - amount;
        tank.set(0, left == 0 ? FluidResource.EMPTY : tank.getResource(0), left);
    }

    /** A redstone pulse lasts until something is finished. */
    @Override
    protected int run(ServerLevel level) {
        return 0;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        progress = input.getIntOr("progress", 0);
    }
}
