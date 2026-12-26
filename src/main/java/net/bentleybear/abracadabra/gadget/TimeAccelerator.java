package net.bentleybear.abracadabra.gadget;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Sits in a block sped up by the Time Wand and gives it extra ticks until its time runs out. */
public class TimeAccelerator extends Entity {

    /** The highest speed, as a power of two: 256 times. */
    public static final int MAX_STEP = 8;
    private static final int DURATION = 600;
    /** A block gets a random tick about once in this many ticks. */
    private static final int RANDOM_TICK_INTERVAL = 1365;

    private static final EntityDataAccessor<Integer> STEP = SynchedEntityData.defineId(TimeAccelerator.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TICKS_LEFT = SynchedEntityData.defineId(TimeAccelerator.class, EntityDataSerializers.INT);

    public TimeAccelerator(EntityType<? extends TimeAccelerator> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public TimeAccelerator(Level level, BlockPos pos) {
        this(Gadgets.TIME_ACCELERATOR.get(), level);
        setPos(Vec3.atCenterOf(pos));
    }

    /** Whether extra ticks would do anything: the block ticks at random, or has a block entity that ticks. */
    public static boolean canSpeedUp(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Gadgets.TIME_WAND_DENY)) return false;
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return state.isRandomlyTicking() || blockEntity != null && ticker(level, blockEntity) != null;
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> BlockEntityTicker<T> ticker(ServerLevel level, T blockEntity) {
        return blockEntity.getBlockState().getTicker(level, (BlockEntityType<T>) blockEntity.getType());
    }

    public int step() {
        return entityData.get(STEP);
    }

    public int ticksLeft() {
        return entityData.get(TICKS_LEFT);
    }

    public void speedUp() {
        entityData.set(STEP, Math.min(MAX_STEP, step() + 1));
        // Half of the time that has passed is added back.
        entityData.set(TICKS_LEFT, ticksLeft() + Math.max(0, DURATION - ticksLeft()) / 2);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        BlockPos pos = blockPosition();
        if (ticksLeft() <= 0 || !canSpeedUp(level, pos)) {
            discard();
            return;
        }
        entityData.set(TICKS_LEFT, ticksLeft() - 1);
        for (int i = (1 << step()) - 1; i > 0; i--) {
            // Read again each time: the block may have grown or changed.
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity != null && !blockEntity.isRemoved()) tick(level, pos, blockEntity);
            BlockState state = level.getBlockState(pos);
            if (state.isRandomlyTicking() && random.nextInt(RANDOM_TICK_INTERVAL) == 0) state.randomTick(level, pos, random);
        }
    }

    private static <T extends BlockEntity> void tick(ServerLevel level, BlockPos pos, T blockEntity) {
        BlockEntityTicker<T> ticker = ticker(level, blockEntity);
        if (ticker != null) ticker.tick(level, pos, blockEntity.getBlockState(), blockEntity);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STEP, 1);
        builder.define(TICKS_LEFT, DURATION);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        entityData.set(STEP, Math.clamp(input.getIntOr("step", 1), 1, MAX_STEP));
        entityData.set(TICKS_LEFT, input.getIntOr("ticks_left", 0));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("step", step());
        output.putInt("ticks_left", ticksLeft());
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }
}
