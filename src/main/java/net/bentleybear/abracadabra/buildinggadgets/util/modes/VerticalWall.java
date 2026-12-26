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
import net.minecraft.world.phys.AABB;

public class VerticalWall extends BaseMode {
    public VerticalWall() {
        super(false);
    }

    @Override
    public Identifier getId() {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "vertical_wall");
    }

    @Override
    public ArrayList<StatePos> collectWorld(Direction hitSide, Player player, BlockPos start, BlockState state) {
        ItemStack gadget = BaseGadget.getGadget(player);
        int range = GadgetNBT.getToolRange(gadget);
        int size = range / 2;
        ArrayList<StatePos> coordinates = new ArrayList<>();
        Axis side = hitSide.getAxis() == Axis.Y ? player.getDirection().getOpposite().getAxis() : hitSide.getAxis();
        int startY = hitSide.getAxis() == Axis.Y ? start.getY() + 1 : start.getY() - size;
        int endY = hitSide.getAxis() == Axis.Y ? start.getY() + (range - 1) * (hitSide == Direction.DOWN ? -1 : 1) + 1 : start.getY() + size;
        AABB box = new AABB(
            start.getX() - (side == Axis.Z ? size : 0),
            startY,
            start.getZ() - (side == Axis.X ? size : 0),
            start.getX() + (side == Axis.Z ? size : 0),
            endY,
            start.getZ() + (side == Axis.X ? size : 0)
        );
        BlockPos.betweenClosedStream(box).map(BlockPos::immutable).forEach(pos -> {
            if (this.isPosValid(player.level(), player, pos, state)) {
                coordinates.add(new StatePos(state, pos.subtract(start)));
            }
        });
        return coordinates;
    }
}
