package net.bentleybear.abracadabra.buildinggadgets.util.modes;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class HorizontalRow extends BaseMode {
    public HorizontalRow(boolean exchanging) {
        super(exchanging);
    }

    @Override
    public Identifier getId() {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "horizontal_row");
    }

    @Override
    public ArrayList<StatePos> collectWorld(Direction hitSide, Player player, BlockPos start, BlockState state) {
        ItemStack gadget = BaseGadget.getGadget(player);
        ArrayList<StatePos> coordinates = new ArrayList<>();
        int range = GadgetNBT.getToolRange(gadget);
        boolean placeontop = GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.PLACE_ON_TOP.getName());
        BlockPos startAt = placeontop ? start.above() : start;
        Direction side = hitSide.getAxis() == Axis.Y ? player.getDirection() : hitSide.getOpposite();
        if (!this.isExchanging) {
            for (int i = 0; i < range; i++) {
                if (this.isPosValid(player.level(), player, startAt.relative(side, i), state)) {
                    coordinates.add(new StatePos(state, startAt.relative(side, i).subtract(start)));
                }
            }
        } else {
            side = side.getClockWise();
            int halfRange = range / 2;

            for (int i = -halfRange; i <= halfRange; i++) {
                if (this.isPosValid(player.level(), player, startAt.relative(side, i), state)) {
                    coordinates.add(new StatePos(state, startAt.relative(side, i).subtract(start)));
                }
            }
        }

        boolean connected = GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.CONNECTED_AREA.getName());
        return this.isExchanging && connected ? this.removeUnConnected(player.level(), player, startAt.subtract(start), coordinates, hitSide) : coordinates;
    }
}
