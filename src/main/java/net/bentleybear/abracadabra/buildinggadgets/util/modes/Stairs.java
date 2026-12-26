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

public class Stairs extends BaseMode {
    public Stairs() {
        super(false);
    }

    @Override
    public Identifier getId() {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "stairs");
    }

    @Override
    public ArrayList<StatePos> collectWorld(Direction hitSide, Player player, BlockPos start, BlockState state) {
        ItemStack gadget = BaseGadget.getGadget(player);
        ArrayList<StatePos> coordinates = new ArrayList<>();
        boolean placeOnTop = GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.PLACE_ON_TOP.getName());
        Direction side = hitSide;
        if (hitSide.getAxis() == Axis.Y) {
            side = player.getDirection().getOpposite();
        }

        int range = GadgetNBT.getToolRange(gadget);

        for (int i = 0; i < range; i++) {
            int shiftAxis = (i + 1) * (hitSide != Direction.EAST && hitSide != Direction.SOUTH ? -1 : 1);
            if (start.getY() < player.getY() && hitSide.getAxis().isHorizontal()) {
                boolean mutateXAxis = hitSide.getAxis() == Axis.X;
                boolean mutateZAxis = hitSide.getAxis() == Axis.Z;
                BlockPos coord = start.offset(mutateXAxis ? shiftAxis : 0, placeOnTop ? -i : -(i + 1), mutateZAxis ? shiftAxis : 0);
                if (this.isPosValid(player.level(), player, coord, state)) {
                    coordinates.add(new StatePos(state, coord.subtract(start)));
                }
            } else {
                shiftAxis = i * (side != Direction.EAST && side != Direction.SOUTH ? 1 : -1);
                if (start.getY() < player.getY() - 2.0) {
                    shiftAxis *= -1;
                }

                BlockPos coord = start.offset(
                    side.getAxis() == Axis.X ? shiftAxis : 0,
                    (start.getY() > player.getY() + 1.0 ? i * -1 : i) + (placeOnTop ? 1 : 0),
                    side.getAxis() == Axis.Z ? shiftAxis : 0
                );
                if (this.isPosValid(player.level(), player, coord, state)) {
                    coordinates.add(new StatePos(state, coord.subtract(start)));
                }
            }
        }

        return coordinates;
    }
}
