package net.bentleybear.abracadabra.buildinggadgets.util.modes;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class Surface extends BaseMode {
    public Surface(boolean isExchanging) {
        super(isExchanging);
    }

    @Override
    public Identifier getId() {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "surface");
    }

    @Override
    public ArrayList<StatePos> collectWorld(Direction hitSide, Player player, BlockPos start, BlockState state) {
        ItemStack gadget = BaseGadget.getGadget(player);
        int range = GadgetNBT.getToolRange(gadget);
        int bound = range / 2;
        Level level = player.level();
        ArrayList<StatePos> coordinates = new ArrayList<>();
        BlockState lookingAtState = level.getBlockState(start);
        BlockPos startAt = this.isExchanging ? start : start.relative(hitSide);
        AABB box = GadgetUtils.getSquareArea(startAt, hitSide, bound);
        BlockPos.betweenClosedStream(box).map(BlockPos::immutable).forEach(pos -> {
            if (this.isPosValid(level, player, pos, state) && this.isPosValidCustom(level, pos, lookingAtState, gadget, hitSide)) {
                coordinates.add(new StatePos(state, pos.subtract(start)));
            }
        });
        boolean connected = GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.CONNECTED_AREA.getName());
        return this.isExchanging && connected ? this.removeUnConnected(level, player, startAt.subtract(start), coordinates, hitSide) : coordinates;
    }

    public boolean isPosValidCustom(Level level, BlockPos pos, BlockState compareState, ItemStack gadget, Direction hitSide) {
        if (this.isExchanging) {
            return true;
        }

        boolean fuzzy = GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.FUZZY.getName());
        BlockState belowState = level.getBlockState(pos.relative(hitSide.getOpposite()));
        if (fuzzy) {
            if (belowState.isAir()) {
                return false;
            }
        } else if (!belowState.equals(compareState)) {
            return false;
        }

        return true;
    }
}
