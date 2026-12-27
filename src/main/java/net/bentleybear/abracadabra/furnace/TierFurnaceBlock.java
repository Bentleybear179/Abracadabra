package net.bentleybear.abracadabra.furnace;

import java.util.Locale;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

import org.jspecify.annotations.Nullable;

public class TierFurnaceBlock extends Block implements EntityBlock {

    /** Looks like the furnace whose recipes it uses. */
    public enum Kind implements StringRepresentable {
        NORMAL, SMOKING, BLASTING;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Skin implements StringRepresentable {
        NONE, SPOOKY, FESTIVE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final EnumProperty<Kind> KIND = EnumProperty.create("kind", Kind.class);
    public static final EnumProperty<Skin> SKIN = EnumProperty.create("skin", Skin.class);

    public final FurnaceTier tier;

    public TierFurnaceBlock(FurnaceTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, false)
                .setValue(KIND, Kind.NORMAL).setValue(SKIN, Skin.NONE));
    }

    static TierFurnaceBlock create(FurnaceTier tier, Properties properties) {
        return switch (tier) {
            case CRYSTAL -> new Crystal(properties);
            case RAINBOW -> new Rainbow(properties);
            default -> new TierFurnaceBlock(tier, properties);
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, KIND, SKIN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (by instanceof Player player && level.getBlockEntity(pos) instanceof TierFurnaceEntity furnace) furnace.setOwner(player);
    }

    /** Sneaking with empty hands takes a skin off again. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive() && state.getValue(SKIN) != Skin.NONE && player.getMainHandItem().isEmpty()) {
            level.setBlockAndUpdate(pos, state.setValue(SKIN, Skin.NONE));
        } else if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TierFurnaceEntity furnace) {
            player.openMenu(furnace);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TierFurnaceEntity furnace) {
            furnace.setSignal(level.hasNeighborSignal(pos));
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof TierFurnaceEntity furnace ? furnace.comparatorSignal() : 0;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        Containers.updateNeighboursAfterDestroy(state, level, pos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TierFurnaceEntity(pos, state);
    }

    /** An upgraded furnace keeps everything in it. */
    @Override
    public boolean shouldChangedStateKeepBlockEntity(BlockState oldState) {
        return oldState.getBlock() instanceof TierFurnaceBlock;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != Furnaces.ENTITY.get()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<TierFurnaceEntity>) (tickLevel, pos, tickState, furnace) ->
                furnace.serverTick((ServerLevel) tickLevel);
    }

    /** The same smoke, flames and crackling as the game's furnace, smoker and blast furnace. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        Kind kind = state.getValue(KIND);
        double x = pos.getX() + 0.5;
        double y = pos.getY();
        double z = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.1) {
            level.playLocalSound(x, y, z, switch (kind) {
                case NORMAL -> SoundEvents.FURNACE_FIRE_CRACKLE;
                case SMOKING -> SoundEvents.SMOKER_SMOKE;
                case BLASTING -> SoundEvents.BLASTFURNACE_FIRE_CRACKLE;
            }, SoundSource.BLOCKS, 1.0F, 1.0F, false);
        }
        if (kind == Kind.SMOKING) {
            level.addParticle(ParticleTypes.SMOKE, x, y + 1.1, z, 0, 0, 0);
            return;
        }
        Direction front = state.getValue(FACING);
        double aside = random.nextDouble() * 0.6 - 0.3;
        x += front.getAxis() == Direction.Axis.X ? front.getStepX() * 0.52 : aside;
        z += front.getAxis() == Direction.Axis.Z ? front.getStepZ() * 0.52 : aside;
        y += random.nextDouble() * (kind == Kind.BLASTING ? 9 : 6) / 16;
        level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0, 0);
        if (kind == Kind.NORMAL) level.addParticle(ParticleTypes.FLAME, x, y, z, 0, 0, 0);
    }

    /** See-through, so it can stand in water. */
    private static class Crystal extends TierFurnaceBlock implements SimpleWaterloggedBlock {

        private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

        Crystal(Properties properties) {
            super(FurnaceTier.CRYSTAL, properties);
            registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(WATERLOGGED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return super.getStateForPlacement(context).setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
        }

        @Override
        protected FluidState getFluidState(BlockState state) {
            return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos next,
                                         BlockState nextState, RandomSource random) {
            if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            return super.updateShape(state, level, ticks, pos, side, next, nextState, random);
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state) {
            return true;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            Direction front = state.getValue(FACING);
            double aside = random.nextDouble() * 0.6 - 0.3;
            level.addParticle(ParticleTypes.PORTAL, pos.getX() + 0.5 + (front.getStepX() == 0 ? aside : front.getStepX() * 0.52),
                    pos.getY() + random.nextDouble() * 6 / 16 - 0.5, pos.getZ() + 0.5 + (front.getStepZ() == 0 ? aside : front.getStepZ() * 0.52), 0, 0, 0);
            super.animateTick(state, level, pos, random);
        }
    }

    /** Sparkles while it makes its special power, and turns into Rainbow Coal when it is blown up. */
    static class Rainbow extends TierFurnaceBlock {

        static final BooleanProperty RAINBOW_POWER = BooleanProperty.create("rainbow_power");

        Rainbow(Properties properties) {
            super(FurnaceTier.RAINBOW, properties);
            registerDefaultState(defaultBlockState().setValue(RAINBOW_POWER, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(RAINBOW_POWER);
        }

        @Override
        protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
            if (explosion.getBlockInteraction() == Explosion.BlockInteraction.TRIGGER_BLOCK) return;
            onHit.accept(new ItemStack(Furnaces.RAINBOW_COAL.get()), pos);
            state.onBlockExploded(level, pos, explosion);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            super.animateTick(state, level, pos, random);
            if (!state.getValue(RAINBOW_POWER)) return;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                double aside = random.nextDouble() * 0.6 - 0.3;
                double x = pos.getX() + 0.5 + (side.getStepX() == 0 ? aside : side.getStepX() * 0.52);
                double z = pos.getZ() + 0.5 + (side.getStepZ() == 0 ? aside : side.getStepZ() * 0.52);
                for (int i = 0; i < 5; i++) {
                    level.addParticle(ParticleTypes.CRIT, x, pos.getY() + random.nextDouble() * 6 / 16, z, random.nextGaussian() * 0.05, 0, random.nextGaussian() * 0.05);
                }
            }
        }
    }
}
