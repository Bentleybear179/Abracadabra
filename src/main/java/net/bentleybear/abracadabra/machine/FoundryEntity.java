package net.bentleybear.abracadabra.machine;

import java.util.Arrays;

import net.bentleybear.abracadabra.casting.CastingEntity;
import net.bentleybear.abracadabra.fluid.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import net.neoforged.neoforge.transfer.fluid.FluidResource;

import org.jspecify.annotations.Nullable;

/**
 * Melts metal with the heat of lava or soul lava, see {@link Foundry}: all its slots at once, into one tank. Its spout
 * pours into the casting table or basin in front of it, one block down.
 */
class FoundryEntity extends MachineBlockEntity {

    static final int INPUTS = 12;

    /** Millibuckets per tick. */
    private static final int POUR = 10;
    /** How long a millibucket of lava burns, as in a generator. Soul lava burns four times as long, too. */
    private static final int LAVA_TICKS = 2;
    private static final int SOUL_LAVA_TICKS = 4 * LAVA_TICKS;

    private int burnTime;
    /** Soul lava is burning. */
    private boolean soulLava;
    /** How far each slot is, in ticks with lava. */
    private final int[] heat = new int[INPUTS];
    /** What was in each slot, as another item starts cold. Null after loading, when they carry on. */
    private final @Nullable Item[] heated = new Item[INPUTS];

    FoundryEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private static boolean isSoulLava(FluidResource resource) {
        return resource.is(ModFluids.SOUL_LAVA.fluid().get());
    }

    static boolean isFuel(FluidResource resource) {
        return isSoulLava(resource) || resource.getFluid().defaultFluidState().is(FluidTags.LAVA);
    }

    @Override
    protected boolean acceptsFluid(FluidResource resource) {
        return isFuel(resource);
    }

    /** Hoppers spread items over the slots, so they melt together. */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if (!canPlaceItem(slot, stack)) return false;
        for (int i = 0; i < INPUTS && slot < INPUTS; i++) {
            ItemStack other = getItem(i);
            if (other.getCount() < getItem(slot).getCount() && (other.isEmpty() || ItemStack.isSameItemSameComponents(other, stack))) return false;
        }
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= INPUTS && super.canTakeItemThroughFace(slot, stack, side);
    }

    /** From 0 to 100. */
    @Override
    protected int heat(int slot) {
        Foundry.Melting melting = slot < INPUTS ? Foundry.melting(getItem(slot)) : null;
        return melting == null ? 0 : Math.min(100, 100 * heat[slot] / melting.form().time);
    }

    @Override
    protected void tick(ServerLevel level) {
        if (isActive()) pour(level);
        boolean any = false;
        boolean melted = false;
        // Found out once a tick, and only if there is something to melt.
        int warmth = -1;
        for (int slot = 0; slot < INPUTS; slot++) {
            Item item = getItem(slot).getItem();
            if (heated[slot] != null && heated[slot] != item) heat[slot] = 0;
            heated[slot] = item;
            Foundry.Melting melting = Foundry.melting(getItem(slot));
            if (melting == null || !fits(melting)) continue;
            any = true;
            if (!isActive()) continue;
            if (warmth < 0) warmth = burn();
            if (warmth == 0) continue;
            heat[slot] += warmth;
            if (heat[slot] < melting.form().time) continue;
            heat[slot] = 0;
            int stored = moltenTank.getAmountAsInt(0);
            // The same metal from another mod is fine to add to.
            moltenTank.set(0, stored > 0 ? moltenTank.getResource(0) : FluidResource.of(melting.metal().fluids().getFirst()), stored + melting.form().amount);
            getItem(slot).shrink(1);
            melted = true;
        }
        if (warmth > 0) setChanged();
        if (melted) level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.3F, 1.2F);
        // A redstone pulse lasts until something has melted.
        if (melted || !any) finishRound();
    }

    /** Whether the tank has no other metal in it, and room. */
    private boolean fits(Foundry.Melting melting) {
        int stored = moltenTank.getAmountAsInt(0);
        Fluid fluid = moltenTank.getResource(0).getFluid();
        return stored == 0 || melting.metal().fluids().contains(fluid) && stored + melting.form().amount <= TANK_CAPACITY;
    }

    /** Burns for a tick and returns how fast that melts: 0 without fuel, 1 with lava and 4 with soul lava. */
    private int burn() {
        if (burnTime == 0) {
            int amount = tank.getAmountAsInt(0);
            if (amount == 0) return 0;
            soulLava = isSoulLava(tank.getResource(0));
            tank.set(0, amount == 1 ? FluidResource.EMPTY : tank.getResource(0), amount - 1);
            burnTime = soulLava ? SOUL_LAVA_TICKS : LAVA_TICKS;
        }
        burnTime--;
        return soulLava ? Foundry.SOUL_LAVA_SPEED : 1;
    }

    private void pour(ServerLevel level) {
        if (moltenTank.getAmountAsInt(0) == 0 || facing().getAxis().isVertical()) return;
        BlockPos front = worldPosition.relative(facing());
        // The metal falls through the space in front.
        if (!level.isLoaded(front) || !(level.getBlockEntity(front.below()) instanceof CastingEntity casting)
                || !level.getBlockState(front).getCollisionShape(level, front).isEmpty()) return;
        casting.pour(moltenTank, POUR, facing().getOpposite());
    }

    /** All its work is in {@link #tick}. */
    @Override
    protected int run(ServerLevel level) {
        return 0;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("burn_time", burnTime);
        output.putBoolean("soul_lava", soulLava);
        output.putIntArray("heat", heat);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        burnTime = input.getIntOr("burn_time", 0);
        soulLava = input.getBooleanOr("soul_lava", false);
        int[] saved = input.getIntArray("heat").orElse(new int[0]);
        for (int slot = 0; slot < INPUTS; slot++) heat[slot] = slot < saved.length ? saved[slot] : 0;
        Arrays.fill(heated, null);
    }
}
