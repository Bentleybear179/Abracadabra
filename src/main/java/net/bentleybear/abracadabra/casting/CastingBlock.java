package net.bentleybear.abracadabra.casting;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jspecify.annotations.Nullable;

/**
 * The Casting Table, which makes ingots or nuggets, or the Casting Basin, which makes blocks and pours metal over items.
 * Right-click to put an item in or take one out, or with an empty hand on an empty one to change what it makes.
 */
public class CastingBlock extends Block implements EntityBlock {

    /** The second choice: nuggets on the table, and in the basin nothing unless there is an item in it. */
    public static final BooleanProperty ALTERNATE = BooleanProperty.create("alternate");

    private static final VoxelShape TABLE_SHAPE = Shapes.or(Block.box(0, 10, 0, 16, 16, 16), Block.box(1, 0, 1, 4, 10, 4), Block.box(12, 0, 1, 15, 10, 4),
            Block.box(1, 0, 12, 4, 10, 15), Block.box(12, 0, 12, 15, 10, 15));
    private static final VoxelShape BASIN_SHAPE = Shapes.join(Block.box(0, 0, 0, 16, 13, 16), Block.box(2, 2, 2, 14, 13, 14), BooleanOp.ONLY_FIRST);

    public final boolean basin;

    CastingBlock(boolean basin, Properties properties) {
        super(properties);
        this.basin = basin;
        registerDefaultState(defaultBlockState().setValue(ALTERNATE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ALTERNATE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return basin ? BASIN_SHAPE : TABLE_SHAPE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof CastingEntity casting) || !casting.canPlaceItem(CastingEntity.INPUT, stack)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        casting.setItem(CastingEntity.INPUT, stack.consumeAndReturn(1, player));
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof CastingEntity casting)) return InteractionResult.SUCCESS;
        ItemStack taken = casting.takeOut();
        if (!taken.isEmpty()) {
            player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F, 2);
        } else if (casting.isEmpty() && casting.stored().isEmpty() && player.getMainHandItem().isEmpty()) {
            BlockState next = state.cycle(ALTERNATE);
            level.setBlockAndUpdate(pos, next);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.8F, 1);
            player.sendOverlayMessage(Component.translatable("message.abracadabra." + (basin ? "casting_basin." : "casting_table.") + (next.getValue(ALTERNATE) ? 1 : 0)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CastingEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == Casting.ENTITY.get() ? (BlockEntityTicker<T>) (BlockEntityTicker<CastingEntity>) CastingEntity::tick : null;
    }
}
