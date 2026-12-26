package net.bentleybear.abracadabra.buildinggadgets.util.modes;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.MagicHelpers;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class HorizontalWall extends BaseMode {
    public HorizontalWall() {
        super(false);
    }

    @Override
    public Identifier getId() {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "horizontal_wall");
    }

    @Override
    public ArrayList<StatePos> collectWorld(Direction hitSide, Player player, BlockPos start, BlockState state) {
        ItemStack gadget = BaseGadget.getGadget(player);
        int range = GadgetNBT.getToolRange(gadget);
        int halfRange = range / 2;
        ArrayList<StatePos> coordinates = new ArrayList<>();
        boolean placeontop = GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.PLACE_ON_TOP.getName());
        if (hitSide.getAxis() == Axis.Y) {
            for (int i = -halfRange; i <= halfRange; i++) {
                for (int j = -halfRange; j <= halfRange; j++) {
                    BlockPos coord = new BlockPos(start.getX() - i, start.getY() + (placeontop ? 1 : 0), start.getZ() + j);
                    if (this.isPosValid(player.level(), player, coord, state)) {
                        coordinates.add(new StatePos(state, coord.subtract(start)));
                    }
                }
            }

            return coordinates;
        } else {
            Axis axis = hitSide.getAxis();

            for (int i = 1; i < range + 1; i++) {
                for (int j = -halfRange; j <= halfRange; j++) {
                    int value = MagicHelpers.invertOnFace(hitSide, i);
                    if (this.isPosValid(player.level(), player, start.relative(hitSide, i), state)) {
                        BlockPos coord = axis == Axis.X
                            ? new BlockPos(start.getX() + value, start.getY(), start.getZ() + j)
                            : new BlockPos(start.getX() + j, start.getY(), start.getZ() + value);
                        if (this.isPosValid(player.level(), player, coord, state)) {
                            coordinates.add(new StatePos(state, coord.subtract(start)));
                        }
                    }
                }
            }

            return coordinates;
        }
    }
}
