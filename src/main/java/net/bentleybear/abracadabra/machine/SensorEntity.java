package net.bentleybear.abracadabra.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Counts blocks, mobs or items and gives a redstone signal if there are enough, or few enough. */
class SensorEntity extends MachineBlockEntity {

    private boolean on;
    private int found;

    SensorEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    boolean isOn() {
        return on;
    }

    @Override
    protected int status() {
        return found * 2 + (on ? 1 : 0);
    }

    @Override
    protected int run(ServerLevel level) {
        found = count(level);
        int amount = get(MachineSetting.SENSE_AMOUNT);
        boolean now = switch (get(MachineSetting.COMPARE)) {
            case 1 -> found < amount;
            case 2 -> found == amount;
            default -> found > amount;
        };
        if (now != on) {
            on = now;
            updateNeighbors(level, worldPosition, getBlockState().getBlock());
        }
        return 1;
    }

    private int count(ServerLevel level) {
        MachineTarget target = MachineTarget.SENSOR.get(get(MachineSetting.SENSE_TARGET));
        if (target.isEntity()) {
            int count = 0;
            for (Entity entity : level.getEntitiesOfClass(Entity.class, area(), entity -> target.matches(entity) && allows(entity))) {
                // Items are counted one by one, not in stacks.
                if (!(entity instanceof ItemEntity item)) count++;
                else if (target == MachineTarget.ITEM) count += item.getItem().getCount();
            }
            return count;
        }
        int count = 0;
        for (int i = 0, size = areaSize(); i < size; i++) {
            BlockPos pos = areaPos(i);
            if (pos.equals(worldPosition) || !level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isAir() == (target == MachineTarget.AIR) && (state.isAir() || allows(state))) count++;
        }
        return count;
    }

    @Override
    protected void settingChanged(MachineSetting setting) {
        if (setting == MachineSetting.STRONG_SIGNAL && level instanceof ServerLevel) {
            updateNeighbors(level, worldPosition, getBlockState().getBlock());
        }
    }

    /** Tell the blocks around the sensor, and around those for strong signals, that the signal changed. */
    static void updateNeighbors(Level level, BlockPos pos, Block block) {
        level.updateNeighborsAt(pos, block);
        for (Direction side : Direction.values()) level.updateNeighborsAt(pos.relative(side), block);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("on", on);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        on = input.getBooleanOr("on", false);
    }
}
