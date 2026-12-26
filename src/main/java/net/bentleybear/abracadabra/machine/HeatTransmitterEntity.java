package net.bentleybear.abracadabra.machine;

import net.bentleybear.abracadabra.furnace.HeatReceiverItem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Heats furnaces from afar, through receivers in their fuel slots. A receiver in its slot gets linked to it. */
public class HeatTransmitterEntity extends MachineBlockEntity {

    HeatTransmitterEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    static boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof HeatReceiverItem;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return accepts(stack);
    }

    /** Hoppers wait until the receiver is linked. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return HeatReceiverItem.isLinked(stack, GlobalPos.of(level.dimension(), worldPosition));
    }

    /** Use some power, if there is enough. */
    public boolean take(int power) {
        if (energy.getAmountAsInt() < power) return false;
        energy.set(energy.getAmountAsInt() - power);
        return true;
    }

    @Override
    protected void tick(ServerLevel level) {
        GlobalPos here = GlobalPos.of(level.dimension(), worldPosition);
        ItemStack receiver = getItem(0);
        if (receiver.isEmpty() || HeatReceiverItem.isLinked(receiver, here)) return;
        HeatReceiverItem.link(receiver, here);
        setChanged();
    }

    @Override
    protected int run(ServerLevel level) {
        finishRound();
        return 0;
    }
}
