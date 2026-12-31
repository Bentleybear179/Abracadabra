package net.bentleybear.abracadabra.machine;

import net.bentleybear.abracadabra.fluid.ModFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

/**
 * Makes power from furnace fuel, or much faster from lava, and sends it to the blocks next to it.
 */
class GeneratorEntity extends MachineBlockEntity {

    /** Power per tick. */
    static final int FUEL_POWER = 60;
    static final int LAVA_POWER = 400;
    /** How many times as fast as in a furnace fuel burns: a piece of coal lasts 20 seconds. */
    private static final int FUEL_SPEED = 4;
    /** Soul lava makes eight times as much power per tick as lava, and burns four times as long. */
    static final int SOUL_LAVA_POWER = 8 * LAVA_POWER;
    private static final int MILLIBUCKETS_PER_STEP = 1;
    private static final int TICKS_PER_STEP = 2;
    private static final int SOUL_TICKS_PER_STEP = 4 * TICKS_PER_STEP;

    private int burnTime;
    /** How long the fuel that is burning lasts in all, for the flame on the screen. */
    private int fullBurnTime;
    /** Soul lava is burning, or was the last to burn. */
    private boolean soulLava;
    /** Made power in the last tick. */
    private boolean running;

    GeneratorEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private static boolean isSoulLava(FluidResource resource) {
        return resource.is(ModFluids.SOUL_LAVA.fluid().get());
    }

    @Override
    protected int power() {
        return type != MachineType.LAVA_GENERATOR ? FUEL_POWER : soulLava ? SOUL_LAVA_POWER : LAVA_POWER;
    }

    @Override
    protected int status() {
        return (running ? 1 << 31 : 0) | Math.min(fullBurnTime, 0x7FFF) << 16 | Math.min(burnTime, 0xFFFF);
    }

    /** Hoppers can take empty buckets and full batteries out, but not the fuel. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (type == MachineType.FUEL_GENERATOR && slot == 0) return !canPlaceItem(slot, stack);
        return super.canTakeItemThroughFace(slot, stack, side);
    }

    @Override
    protected boolean acceptsFluid(FluidResource resource) {
        return resource.getFluid().defaultFluidState().is(Tags.Fluids.LAVA) || isSoulLava(resource);
    }

    @Override
    protected void tick(ServerLevel level) {
        int room = type.energyCapacity() - energy.getAmountAsInt();
        if (burnTime == 0 && tank != null && !tank.getResource(0).isEmpty()) soulLava = isSoulLava(tank.getResource(0));
        if (burnTime == 0 && isActive() && room >= power()) burnTime = fullBurnTime = consumeFuel(level);
        running = burnTime > 0 && room >= power();
        if (running) {
            burnTime--;
            energy.set(energy.getAmountAsInt() + power());
        }
        if (energy.getAmountAsInt() == 0) return;
        for (Direction side : Direction.values()) {
            BlockPos next = worldPosition.relative(side);
            if (!level.isLoaded(next)) continue;
            EnergyHandler target = level.getCapability(Capabilities.Energy.BLOCK, next, side.getOpposite());
            if (target != null) EnergyHandlerUtil.move(energy, target, POWER_OUTPUT, null);
        }
    }

    /** Use up some fuel and return how many ticks it burns. */
    private int consumeFuel(ServerLevel level) {
        if (type == MachineType.LAVA_GENERATOR) {
            int amount = tank.getAmountAsInt(0);
            if (amount < MILLIBUCKETS_PER_STEP) return 0;
            FluidResource lava = tank.getResource(0);
            tank.set(0, amount == MILLIBUCKETS_PER_STEP ? FluidResource.EMPTY : lava, amount - MILLIBUCKETS_PER_STEP);
            return isSoulLava(lava) ? SOUL_TICKS_PER_STEP : TICKS_PER_STEP;
        }
        ItemStack fuel = getItem(0);
        if (fuel.isEmpty()) return 0;
        int time = ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, getLootContext(level, fuel), 0);
        if (time <= 0) return 0;
        ItemStackTemplate remainder = fuel.getCraftingRemainder();
        fuel.shrink(1);
        if (remainder != null) {
            if (fuel.isEmpty()) {
                setItem(0, remainder.create());
            } else {
                dropItem(level, net.minecraft.world.phys.Vec3.atCenterOf(worldPosition.above()), net.minecraft.world.phys.Vec3.ZERO, remainder.create());
            }
        }
        setChanged();
        return Math.ceilDiv(time, FUEL_SPEED);
    }

    @Override
    protected int run(ServerLevel level) {
        finishRound();
        return 0;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("burn_time", burnTime);
        output.putInt("full_burn_time", fullBurnTime);
        output.putBoolean("soul_lava", soulLava);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        burnTime = input.getIntOr("burn_time", 0);
        fullBurnTime = input.getIntOr("full_burn_time", burnTime);
        soulLava = input.getBooleanOr("soul_lava", false);
    }
}
