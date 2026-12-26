package net.bentleybear.abracadabra.buildinggadgets.util.modes;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.common.blocks.RenderBlock;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.VectorHelper;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

public abstract class BaseMode implements Comparable<BaseMode> {
    public boolean isExchanging;

    public BaseMode(boolean isExchanging) {
        this.isExchanging = isExchanging;
    }

    public final ArrayList<StatePos> collect(Direction hitSide, Player player, BlockPos start, BlockState state) {
        ItemStack gadget = BaseGadget.getGadget(player);
        ArrayList<StatePos> buildList = new ArrayList<>();
        if (!player.mayBuild()) {
            return buildList;
        }

        List<BlockPos> anchorList = GadgetNBT.getAnchorList(gadget);
        if (anchorList.isEmpty()) {
            buildList.addAll(this.collectWorld(hitSide, player, start, state));
        } else {
            List<BlockPos> posList = GadgetNBT.getAnchorList(gadget);
            posList.forEach(e -> buildList.add(new StatePos(state, e)));
        }

        return buildList;
    }

    public abstract ArrayList<StatePos> collectWorld(Direction var1, Player var2, BlockPos var3, BlockState var4);

    public abstract Identifier getId();

    public String i18n() {
        return "building_gadgets.abracadabra.modes." + this.getId().getPath();
    }

    public Identifier icon() {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/building_gadgets/mode/" + this.getId().getPath() + ".png");
    }

    public boolean isPosValid(Level level, Player player, BlockPos blockPos, BlockState blockState) {
        ItemStack gadget = BaseGadget.getGadget(player);
        if (!this.isExchangingValid(level, player, blockPos, gadget)) {
            return false;
        } else if (blockPos.getY() >= level.getMaxY() || blockPos.getY() < level.getMinY()) {
            return false;
        } else if (!blockState.canSurvive(level, blockPos)) {
            return false;
        } else {
            return !level.mayInteract(player, blockPos) ? false : this.isExchanging || level.getBlockState(blockPos).canBeReplaced();
        }
    }

    public ArrayList<StatePos> removeUnConnected(Level level, Player player, BlockPos startAt, ArrayList<StatePos> coordinates, Direction hitSide) {
        if (coordinates.isEmpty()) {
            return coordinates;
        }

        Map<BlockPos, BlockState> coordinatesPositions = coordinates.stream().collect(Collectors.toMap(e -> e.pos, e -> e.state));
        Set<StatePos> visitedBlocks = new HashSet<>();
        Queue<BlockPos> blocksToVisit = new LinkedList<>();
        blocksToVisit.offer(startAt);

        while (!blocksToVisit.isEmpty()) {
            BlockPos currentPos = blocksToVisit.poll();
            if (!visitedBlocks.contains(new StatePos(coordinatesPositions.get(currentPos), currentPos)) && coordinatesPositions.containsKey(currentPos)) {
                visitedBlocks.add(new StatePos(coordinatesPositions.get(currentPos), currentPos));

                for (Direction direction : Direction.stream().filter(e -> !e.getAxis().equals(hitSide.getAxis())).toList()) {
                    BlockPos nextPos = currentPos.relative(direction);
                    if (coordinatesPositions.containsKey(nextPos)) {
                        blocksToVisit.offer(nextPos);
                    }
                }
            }
        }

        return new ArrayList<>(visitedBlocks);
    }

    public boolean isExchangingValid(Level level, Player player, BlockPos pos, ItemStack gadget) {
        if (!this.isExchanging) {
            return true;
        }

        if (level.getBlockState(pos).isAir()) {
            return false;
        }

        if (!GadgetUtils.isValidBlockState(level.getBlockState(pos), level, pos)) {
            return false;
        }

        boolean fuzzy = GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.FUZZY.getName());
        BlockState oldState = level.getBlockState(pos);
        if (oldState.hasBlockEntity() && !GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.AFFECT_TILES.getName())) {
            return false;
        }

        if (fuzzy) {
            if (oldState.isAir()) {
                return false;
            }

            if (oldState.equals(GadgetNBT.getGadgetBlockState(gadget))) {
                return false;
            }

            if (oldState.getBlock() instanceof RenderBlock) {
                return false;
            }
        } else {
            BlockHitResult lookingAt = VectorHelper.getLookingAt(player, gadget);
            BlockState compareState = level.getBlockState(lookingAt.getBlockPos());
            if (!oldState.equals(compareState)) {
                return false;
            }
        }

        return true;
    }

    public int compareTo(@NotNull BaseMode o) {
        return this.getId().compareTo(o.getId());
    }
}
