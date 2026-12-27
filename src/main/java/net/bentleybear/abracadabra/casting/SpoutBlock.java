package net.bentleybear.abracadabra.casting;

import net.bentleybear.abracadabra.machine.MachineBlock;
import net.bentleybear.abracadabra.machine.MachineType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jspecify.annotations.Nullable;

/** Goes on the left or right of a Foundry, which pours through it into the Casting Table or Casting Basin under it. */
public class SpoutBlock extends Block {

    /** Away from the Foundry. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    SpoutBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Whether a spout can be on a side of a block. The front of a Foundry has its fire. */
    public static boolean fitsOn(BlockState state, Direction side) {
        if (!(state.getBlock() instanceof MachineBlock machine) || machine.type != MachineType.FOUNDRY || side.getAxis().isVertical()) return false;
        Direction front = state.getValue(MachineBlock.FACING);
        return side.getAxis() != (front.getAxis().isVertical() ? Direction.Axis.Z : front.getAxis());
    }

    /** Whether a Foundry at a place has a spout on a side. */
    public static boolean isAt(BlockGetter level, BlockPos foundry, Direction side) {
        BlockState state = level.getBlockState(foundry.relative(side));
        return state.getBlock() instanceof SpoutBlock && state.getValue(FACING) == side;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return fitsOn(level.getBlockState(pos.relative(facing.getOpposite())), facing);
    }

    /** On the side that was clicked, or else on any Foundry next to it, so it can also be put on top of a basin. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction side : new Direction[] {context.getClickedFace(), Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            if (side.getAxis().isVertical()) continue;
            BlockState state = defaultBlockState().setValue(FACING, side);
            if (state.canSurvive(context.getLevel(), context.getClickedPos())) return state;
        }
        return null;
    }

    /** Falls off with the Foundry. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos next,
                                     BlockState nextState, RandomSource random) {
        return side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, level, ticks, pos, side, next, nextState, random);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(5, 5, 0, 11, 11, 7);
            case WEST -> Block.box(9, 5, 5, 16, 11, 11);
            case EAST -> Block.box(0, 5, 5, 7, 11, 11);
            default -> Block.box(5, 5, 9, 11, 11, 16);
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
