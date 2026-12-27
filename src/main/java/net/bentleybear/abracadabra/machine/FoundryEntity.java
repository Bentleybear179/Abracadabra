package net.bentleybear.abracadabra.machine;

import net.bentleybear.abracadabra.casting.CastingEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.neoforge.transfer.fluid.FluidResource;

import org.jspecify.annotations.Nullable;

/** Melts metal into its tank, see {@link Foundry}, and pours it into the casting tables and basins next to and under it. */
class FoundryEntity extends ProcessingEntity {

    static final int INPUT = 0;

    /** Millibuckets per tick into each table or basin. */
    private static final int POUR = 10;

    /** What it is working on. */
    private record Job(Item item, Fluid fluid) {
    }

    /** Null after loading, when it carries on with what it finds. */
    private @Nullable Job job;

    FoundryEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected boolean acceptsFluid(FluidResource resource) {
        return Foundry.metal(resource.getFluid()) != null;
    }

    @Override
    protected void process(ServerLevel level) {
        // Before melting, as that ends a redstone pulse.
        if (isActive()) pour(level);
        melt(level);
    }

    private void pour(ServerLevel level) {
        for (Direction side : Direction.values()) {
            if (side == Direction.UP || tank.getAmountAsInt(0) == 0) continue;
            if (level.getBlockEntity(worldPosition.relative(side)) instanceof CastingEntity casting) casting.pour(tank, POUR, side.getOpposite());
        }
    }

    private void melt(ServerLevel level) {
        Foundry.Melting melting = Foundry.melting(getItem(INPUT));
        // The same metal from another mod is fine to add to.
        int stored = tank.getAmountAsInt(0);
        Fluid fluid = stored > 0 ? tank.getResource(0).getFluid() : melting == null ? null : melting.metal().fluids().getFirst();
        if (melting == null || !melting.metal().fluids().contains(fluid)) {
            stop();
            return;
        }
        Foundry.Form form = melting.form();
        Job next = new Job(getItem(INPUT).getItem(), fluid);
        if (job != null && !job.equals(next) || progress >= form.time) progress = 0;
        job = next;
        time = form.time;
        if (!isActive() || stored + form.amount > TANK_CAPACITY || !advance(form.energy())) return;
        getItem(INPUT).shrink(1);
        tank.set(0, stored > 0 ? tank.getResource(0) : FluidResource.of(fluid), stored + form.amount);
        level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.3F, 1.2F);
    }
}
