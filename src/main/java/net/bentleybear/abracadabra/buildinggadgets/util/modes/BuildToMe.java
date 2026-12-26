package net.bentleybear.abracadabra.buildinggadgets.util.modes;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class BuildToMe extends BaseMode {
    public BuildToMe() {
        super(false);
    }

    @Override
    public Identifier getId() {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "build_to_me");
    }

    @Override
    public ArrayList<StatePos> collectWorld(Direction hitSide, Player player, BlockPos start, BlockState state) {
        ArrayList<StatePos> coordinates = new ArrayList<>();
        ItemStack gadget = BaseGadget.getGadget(player);
        boolean placeontop = GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.PLACE_ON_TOP.getName());
        int startCoord = hitSide.getAxis().choose(start.getX(), start.getY(), start.getZ());
        double yPos = placeontop ? player.getEyeY() : player.getBlockY();
        int playerCoord = hitSide.getAxis().choose(player.blockPosition().getX(), (int)yPos, player.blockPosition().getZ());
        double difference = Math.max(0, Math.min(32, Math.abs(startCoord - playerCoord)));

        for (int i = 1; i < difference; i++) {
            if (this.isPosValid(player.level(), player, start.relative(hitSide, i), state)) {
                coordinates.add(new StatePos(state, BlockPos.ZERO.relative(hitSide, i)));
            }
        }

        return coordinates;
    }
}
