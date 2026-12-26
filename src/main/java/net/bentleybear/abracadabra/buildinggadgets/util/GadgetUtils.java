package net.bentleybear.abracadabra.buildinggadgets.util;

import net.bentleybear.abracadabra.buildinggadgets.common.blocks.RenderBlock;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

public class GadgetUtils {
    private static final ImmutableList<Property<?>> DENY_PROPERTIES = ImmutableList.of(
        BlockStateProperties.AGE_1,
        BlockStateProperties.AGE_2,
        BlockStateProperties.AGE_3,
        BlockStateProperties.AGE_4,
        BlockStateProperties.AGE_5,
        BlockStateProperties.AGE_7,
        BlockStateProperties.AGE_15,
        BlockStateProperties.AGE_25,
        DoublePlantBlock.HALF,
        BlockStateProperties.WATERLOGGED,
        BlockStateProperties.LIT,
        BlockStateProperties.HAS_RECORD,
        BlockStateProperties.HAS_BOOK,
        BlockStateProperties.OPEN,
        BlockStateProperties.STAGE
    );

    public static boolean isValidBlockState(BlockState blockState, Level level, BlockPos blockPos) {
        if (blockState.is(BGTags.BGDENY)) {
            return false;
        } else {
            return blockState.getDestroySpeed(level, blockPos) < 0.0F ? false : blockState.getFluidState().isEmpty() || blockState.getFluidState().isSource();
        }
    }

    public static boolean isValidDestroyBlockState(BlockState blockState, Level level, BlockPos blockPos) {
        if (blockState.isAir()) {
            return false;
        } else {
            return blockState.getDestroySpeed(level, blockPos) < 0.0F ? false : !(blockState.getBlock() instanceof RenderBlock);
        }
    }

    public static boolean setBlockState(ItemStack gadget, BlockState blockState) {
        BlockState placeState = cleanBlockState(blockState);
        GadgetNBT.setGadgetBlockState(gadget, placeState);
        return true;
    }

    public static ItemStack getSimpleItemForBlock(BlockState blockState) {
        return new ItemStack(blockState.getBlock());
    }

    public static ItemStack getItemForBlock(BlockState blockState, Level level, BlockPos blockPos, Player player) {
        return blockState.getCloneItemStack(blockPos, level, false, player);
    }

    public static List<ItemStack> getDropsForBlockState(ServerLevel level, BlockPos blockPos, BlockState blockState, Player player) {
        ItemStack tempStack = new ItemStack(Registration.Exchanging_Gadget.get());
        RegistryLookup<Enchantment> registrylookup = level.getServer().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        tempStack.enchant(registrylookup.getOrThrow(Enchantments.SILK_TOUCH), 1);
        List<ItemStack> drops = new ArrayList<>();

        try {
            drops = new ArrayList<>(getDropsForBlockStateGadget(level, blockPos, blockState, tempStack));
        } catch (Exception var8) {
        }

        ItemStack baseItem;
        if (player != null) {
            baseItem = getItemForBlock(blockState, level, blockPos, player);
        } else {
            baseItem = getSimpleItemForBlock(blockState);
        }

        if (drops.stream().filter(e -> ItemStack.isSameItem(e, baseItem)).toList().isEmpty()) {
            drops = new ArrayList<>();
            if (!baseItem.isEmpty()) {
                drops.add(baseItem);
            }

            return drops;
        } else {
            return drops;
        }
    }

    public static List<ItemStack> getDropsForBlockStateGadget(ServerLevel level, BlockPos blockPos, BlockState blockState, ItemStack gadget) {
        Builder builder = new Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(blockPos)).withParameter(LootContextParams.TOOL, gadget);
        return blockState.getDrops(builder);
    }

    public static BlockState cleanBlockState(BlockState sourceState) {
        BlockState placeState = sourceState.getBlock().defaultBlockState();

        for (Property<?> prop : sourceState.getProperties()) {
            if (!DENY_PROPERTIES.contains(prop)) {
                placeState = applyProperty(placeState, sourceState, prop);
            }
        }

        return placeState;
    }

    public static void addToUndoList(Level level, ItemStack gadget, ArrayList<StatePos> buildList, UUID uuid) {
        GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(level.getServer()).overworld());
        bg2Data.addToUndoList(uuid, buildList, level);
        GadgetNBT.addToUndoList(gadget, uuid, bg2Data);
    }

    public static void addToUndoList(Level level, ItemStack gadget, ArrayList<StatePos> buildList) {
        addToUndoList(level, gadget, buildList, UUID.randomUUID());
    }

    private static <T extends Comparable<T>> BlockState applyProperty(BlockState state, BlockState from, Property<T> prop) {
        return state.setValue(prop, from.getValue(prop));
    }

    public static AABB getSquareArea(BlockPos pos, Direction face, int range) {
        switch (face) {
            case UP:
            case DOWN:
                return new AABB(pos.getX() - range, pos.getY(), pos.getZ() - range, pos.getX() + range, pos.getY(), pos.getZ() + range);
            case NORTH:
            case SOUTH:
                return new AABB(pos.getX() - range, pos.getY() - range, pos.getZ(), pos.getX() + range, pos.getY() + range, pos.getZ());
            case EAST:
            case WEST:
                return new AABB(pos.getX(), pos.getY() - range, pos.getZ() - range, pos.getX(), pos.getY() + range, pos.getZ() + range);
            default:
                throw new IllegalStateException("Unexpected value: " + face);
        }
    }

    public static ArrayList<StatePos> getDestructionArea(Level level, BlockPos pos, Direction face, Player player, ItemStack gadget) {
        int depth = GadgetNBT.getToolValue(gadget, GadgetNBT.IntSettings.DEPTH.getName());
        if (!gadget.isEmpty() && depth != 0 && player.mayBuild()) {
            boolean vertical = face.getAxis().isVertical();
            Direction up = vertical ? player.getDirection() : Direction.UP;
            Direction down = up.getOpposite();
            Direction right = vertical ? up.getClockWise() : face.getCounterClockWise();
            Direction left = right.getOpposite();
            BlockPos first = pos.relative(left, GadgetNBT.getToolValue(gadget, GadgetNBT.IntSettings.LEFT.getName()))
                .relative(up, GadgetNBT.getToolValue(gadget, GadgetNBT.IntSettings.UP.getName()));
            BlockPos second = pos.relative(right, GadgetNBT.getToolValue(gadget, GadgetNBT.IntSettings.RIGHT.getName()))
                .relative(down, GadgetNBT.getToolValue(gadget, GadgetNBT.IntSettings.DOWN.getName()))
                .relative(face.getOpposite(), depth - 1);
            AABB box = VecHelpers.aabbFromBlockPos(first, second);
            ArrayList<StatePos> returnList = new ArrayList<>();
            BlockPos.betweenClosedStream(box).map(BlockPos::immutable).forEach(blockPos -> {
                BlockState blockState = level.getBlockState(blockPos);
                if (!level.isClientSide()) {
                    if (!level.mayInteract(player, blockPos)) {
                        return;
                    }

                    BreakBlockEvent event = new BreakBlockEvent(level, blockPos, level.getBlockState(blockPos), player);
                    if (NeoForge.EVENT_BUS.post(event).isCanceled()) {
                        return;
                    }
                }

                if (!blockState.hasBlockEntity() || GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.AFFECT_TILES.getName())) {
                    if (isValidDestroyBlockState(blockState, level, blockPos)) {
                        returnList.add(new StatePos(blockState, blockPos));
                    }
                }
            });
            return returnList;
        } else {
            return new ArrayList<>();
        }
    }

    public static boolean direContains(AABB aabb, double x, double y, double z) {
        return x >= aabb.minX && x <= aabb.maxX && y >= aabb.minY && y <= aabb.maxY && z >= aabb.minZ && z <= aabb.maxZ;
    }

    public static boolean direContains(AABB aabb, BlockPos pos) {
        return direContains(aabb, pos.getX(), pos.getY(), pos.getZ());
    }
}
