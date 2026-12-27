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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jspecify.annotations.Nullable;

/**
 * The Casting Table, which makes what the cast on it is for, or the Casting Basin, which makes blocks and pours metal over
 * items. Right-click to put an item in or take one out. A sneaking right-click on an empty table changes its cast, and a
 * right-click with an empty hand on an empty basin what that makes.
 */
public class CastingBlock extends Block implements EntityBlock {

    /** Only the basin's: it makes nothing unless there is an item in it. */
    public static final BooleanProperty ALTERNATE = BooleanProperty.create("alternate");
    /** Only the table's. */
    public static final EnumProperty<CastShape> CAST = EnumProperty.create("cast", CastShape.class);

    private static final VoxelShape TABLE_SHAPE = Shapes.or(Block.box(0, 10, 0, 16, 16, 16), Block.box(0, 0, 0, 4, 10, 4), Block.box(12, 0, 0, 16, 10, 4),
            Block.box(0, 0, 12, 4, 10, 16), Block.box(12, 0, 12, 16, 10, 16));
    private static final VoxelShape BASIN_SHAPE = Shapes.join(Block.box(0, 0, 0, 16, 16, 16), Block.box(2, 4, 2, 14, 16, 14), BooleanOp.ONLY_FIRST);

    public final boolean basin;

    CastingBlock(boolean basin, Properties properties) {
        super(properties);
        this.basin = basin;
        registerDefaultState(basin ? defaultBlockState().setValue(ALTERNATE, false) : defaultBlockState().setValue(CAST, CastShape.BLANK));
    }

    /** What the table has on it. A basin has none. */
    public static CastShape cast(BlockState state) {
        return state.getValueOrElse(CAST, CastShape.BLANK);
    }

    /** The table has its own. The constructor of Block calls this, so {@link #basin} isn't set yet. */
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
            if (!basin && !player.isSecondaryUseActive()) {
                player.sendOverlayMessage(Component.translatable("message.abracadabra.casting_table.change", cast(state).description()));
                return InteractionResult.SUCCESS;
            }
            BlockState next = basin ? state.cycle(ALTERNATE) : state.cycle(CAST);
            level.setBlockAndUpdate(pos, next);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.8F, 1);
            player.sendOverlayMessage(basin ? Component.translatable("message.abracadabra.casting_basin." + (next.getValue(ALTERNATE) ? 1 : 0)) : cast(next).description());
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

    static class Table extends CastingBlock {

        Table(Properties properties) {
            super(false, properties);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(CAST);
        }
    }
}
