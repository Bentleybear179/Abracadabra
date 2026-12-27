package net.bentleybear.abracadabra.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.neoforge.transfer.fluid.FluidResource;

import org.jspecify.annotations.Nullable;

/** Melts metal into its tank, or casts what is in there, as {@link MachineSetting#FOUNDRY_MODE} says. See {@link Foundry}. */
class FoundryEntity extends ProcessingEntity {

    static final int INPUT = 0;
    static final int OUTPUT = 1;

    /** What it is working on: the item it melts or casts, and the fluid. */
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
        Foundry.Form form = Foundry.Form.cast(get(MachineSetting.FOUNDRY_MODE));
        if (form == null) melt(level);
        else cast(level, form);
    }

    private void melt(ServerLevel level) {
        Foundry.Melting melting = Foundry.melting(getItem(INPUT));
        if (melting == null) {
            stop();
            return;
        }
        // The same metal from another mod is fine to add to.
        int stored = tank.getAmountAsInt(0);
        Fluid fluid = stored > 0 ? tank.getResource(0).getFluid() : melting.metal().fluids().getFirst();
        if (!melting.metal().fluids().contains(fluid)) {
            stop();
            return;
        }
        Foundry.Form form = melting.form();
        start(new Job(getItem(INPUT).getItem(), fluid), form.time);
        if (!isActive() || stored + form.amount > TANK_CAPACITY || !advance(form.energy())) return;
        getItem(INPUT).shrink(1);
        tank.set(0, stored > 0 ? tank.getResource(0) : FluidResource.of(fluid), stored + form.amount);
        level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.3F, 1.2F);
    }

    private void cast(ServerLevel level, Foundry.Form form) {
        int stored = tank.getAmountAsInt(0);
        Foundry.Metal metal = stored < form.amount ? null : Foundry.metal(tank.getResource(0).getFluid());
        if (metal == null || metal.items().get(form).isEmpty()) {
            stop();
            return;
        }
        ItemStack made = new ItemStack(metal.items().get(form).getFirst());
        start(new Job(made.getItem(), tank.getResource(0).getFluid()), form.time);
        if (!isActive() || !fits(made) || !advance(form.energy())) return;
        use(tank, form.amount);
        putOut(made);
        level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.2F, 1.6F);
    }

    private void start(Job next, int ticks) {
        if (job != null && !job.equals(next) || progress >= ticks) progress = 0;
        job = next;
        time = ticks;
    }
}
