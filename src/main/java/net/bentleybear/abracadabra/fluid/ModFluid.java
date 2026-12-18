package net.bentleybear.abracadabra.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

import net.neoforged.neoforge.fluids.FluidType;

/**
 * A molten fluid that never forms new sources (like lava in the Overworld).
 * All four Abracadabra fluids share this class; {@link ModFluids.Definition}
 * supplies the per-fluid parts.
 */
public abstract class ModFluid extends FlowingFluid {

    private final ModFluids.Definition definition;

    protected ModFluid(ModFluids.Definition definition) {
        this.definition = definition;
    }

    @Override
    public Fluid getFlowing() {
        return definition.flowing().get();
    }

    @Override
    public Fluid getSource() {
        return definition.source().get();
    }

    @Override
    public Item getBucket() {
        return definition.bucket().get();
    }

    @Override
    public FluidType getFluidType() {
        return definition.type().get();
    }

    @Override
    public boolean isSame(Fluid fluid) {
        return fluid == definition.source().get() || fluid == definition.flowing().get();
    }

    @Override
    public ParticleOptions getDripParticle() {
        return definition.drip();
    }

    @Override
    public boolean canConvertToSource(ServerLevel level) {
        return false;
    }

    @Override
    public void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        Block.dropResources(state, level, pos, blockEntity);
    }

    @Override
    public int getSlopeFindDistance(LevelReader level) {
        return 4;
    }

    @Override
    public int getDropOff(LevelReader level) {
        return 1;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return definition.tickDelay();
    }

    @Override
    public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid,
                                     Direction direction) {
        return false;
    }

    @Override
    public float getExplosionResistance() {
        return 100.0F;
    }

    @Override
    public BlockState createLegacyBlock(FluidState state) {
        return definition.block().get().defaultBlockState()
                .setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    public static class Source extends ModFluid {
        public Source(ModFluids.Definition definition) {
            super(definition);
        }

        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }
    }

    public static class Flowing extends ModFluid {
        public Flowing(ModFluids.Definition definition) {
            super(definition);
        }

        @Override
        public void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }
    }
}
