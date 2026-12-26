package net.bentleybear.abracadabra.gadget;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/** Remembers the block an Eclipsegate Wand took away and puts it back. */
public class EclipseGateBlockEntity extends BlockEntity {

    private static final int OPEN_TICKS = 100;

    private BlockState hidden = Blocks.AIR.defaultBlockState();
    private int age;

    public EclipseGateBlockEntity(BlockPos pos, BlockState state) {
        super(Gadgets.ECLIPSE_GATE_ENTITY.get(), pos, state);
    }

    void setHidden(BlockState state) {
        hidden = state;
        setChanged();
    }

    void tick() {
        setChanged();
        if (++age < OPEN_TICKS) return;
        // Wait for anyone still inside instead of burying them.
        if (!hidden.getCollisionShape(level, worldPosition).isEmpty()
                && !level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition)).isEmpty()) return;
        level.setBlock(worldPosition, hidden, EclipsegateWandItem.QUIET);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        hidden = input.read("hidden", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
        age = input.getIntOr("age", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("hidden", BlockState.CODEC, hidden);
        output.putInt("age", age);
    }
}
