package net.bentleybear.abracadabra.buildinggadgets.util.modes;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.common.blocks.RenderBlock;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCopyPaste;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.VecHelpers;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.util.ArrayList;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class Copy extends BaseMode {
    public Copy() {
        super(false);
    }

    @Override
    public Identifier getId() {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "copy");
    }

    @Override
    public ArrayList<StatePos> collectWorld(Direction hitSide, Player player, BlockPos start, BlockState state) {
        ArrayList<StatePos> coordinates = new ArrayList<>();
        ItemStack heldItem = BaseGadget.getGadget(player);
        if (!(heldItem.getItem() instanceof GadgetCopyPaste)) {
            return coordinates;
        }

        Level level = player.level();
        BlockPos copyStart = GadgetNBT.getCopyStartPos(heldItem);
        BlockPos copyEnd = GadgetNBT.getCopyEndPos(heldItem);
        if (!copyStart.equals(GadgetNBT.nullPos) && !copyEnd.equals(GadgetNBT.nullPos)) {
            AABB area = VecHelpers.aabbFromBlockPos(copyStart, copyEnd);
            int maxAxis = 500;
            if (area.getXsize() > maxAxis) {
                player.sendSystemMessage(Component.translatable("building_gadgets.abracadabra.messages.axistoolarge", "x", maxAxis, area.getXsize()));
                return coordinates;
            } else if (area.getYsize() > maxAxis) {
                player.sendSystemMessage(Component.translatable("building_gadgets.abracadabra.messages.axistoolarge", "y", maxAxis, area.getYsize()));
                return coordinates;
            } else if (area.getZsize() > maxAxis) {
                player.sendSystemMessage(Component.translatable("building_gadgets.abracadabra.messages.axistoolarge", "z", maxAxis, area.getZsize()));
                return coordinates;
            } else {
                Stream<BlockPos> areaStream = BlockPos.betweenClosedStream(area);
                long size = areaStream.count();
                int maxSize = 100000;
                if (size > maxSize) {
                    player.sendSystemMessage(Component.translatable("building_gadgets.abracadabra.messages.areatoolarge", maxSize, size));
                    return coordinates;
                } else {
                    BlockPos.betweenClosedStream(area).map(BlockPos::immutable).forEach(pos -> {
                        if (GadgetUtils.isValidBlockState(level.getBlockState(pos), level, pos) && !(level.getBlockState(pos).getBlock() instanceof RenderBlock)) {
                            coordinates.add(new StatePos(GadgetUtils.cleanBlockState(level.getBlockState(pos)), pos.subtract(copyStart)));
                        } else {
                            coordinates.add(new StatePos(Blocks.AIR.defaultBlockState(), pos.subtract(copyStart)));
                        }
                    });
                    return coordinates;
                }
            }
        } else {
            return coordinates;
        }
    }
}
