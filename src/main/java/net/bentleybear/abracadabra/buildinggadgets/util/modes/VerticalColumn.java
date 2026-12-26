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

public class VerticalColumn extends BaseMode {
    public VerticalColumn(boolean exchange) {
        super(exchange);
    }

    @Override
    public Identifier getId() {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "vertical_column");
    }

    @Override
    public ArrayList<StatePos> collectWorld(Direction hitSide, Player player, BlockPos start, BlockState state) {
        ItemStack gadget = BaseGadget.getGadget(player);
        int range = GadgetNBT.getToolRange(gadget);
        ArrayList<StatePos> coordinates = new ArrayList<>();
        int halfRange = range / 2;
        if (hitSide.getAxis().equals(Axis.Y)) {
            if (this.isExchanging) {
                Direction playerFacing = player.getDirection();

                for (int i = -halfRange; i <= halfRange; i++) {
                    if (this.isPosValid(player.level(), player, start.relative(playerFacing, i), state)) {
                        coordinates.add(new StatePos(state, BlockPos.ZERO.relative(playerFacing, i)));
                    }
                }
            } else {
                for (int i = 1; i < range + 1; i++) {
                    if (this.isPosValid(player.level(), player, start.relative(hitSide, i), state)) {
                        coordinates.add(new StatePos(state, BlockPos.ZERO.relative(hitSide, i)));
                    }
                }
            }
        } else {
            for (int i = -halfRange; i <= halfRange; i++) {
                if (this.isPosValid(player.level(), player, start.relative(Direction.UP, i), state)) {
                    coordinates.add(new StatePos(state, BlockPos.ZERO.relative(Direction.UP, i)));
                }
            }
        }

        boolean connected = GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.CONNECTED_AREA.getName());
        return this.isExchanging && connected ? this.removeUnConnected(player.level(), player, start.subtract(start), coordinates, hitSide) : coordinates;
    }
}
