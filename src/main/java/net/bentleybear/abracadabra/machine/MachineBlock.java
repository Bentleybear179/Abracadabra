package net.bentleybear.abracadabra.machine;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.neoforge.transfer.fluid.FluidUtil;

import org.jspecify.annotations.Nullable;

/** Any of the machines. What it does is up to its MachineBlockEntity. */
public class MachineBlock extends Block implements EntityBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    /** Collectors and experience holders are small and sit on the block they face. */
    private static final VoxelShape[] ATTACHED = new VoxelShape[] {
            Block.box(3, 0, 3, 13, 11, 13), Block.box(3, 5, 3, 13, 16, 13),
            Block.box(3, 3, 0, 13, 13, 11), Block.box(3, 3, 5, 13, 13, 16),
            Block.box(0, 3, 3, 11, 13, 13), Block.box(5, 3, 3, 16, 13, 13)};

    public final MachineType type;

    public MachineBlock(MachineType type, Properties properties) {
        super(properties);
        this.type = type;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (type.isGenerator() || type == MachineType.PLAYER_ACCESSOR) return defaultBlockState();
        return defaultBlockState().setValue(FACING,
                type.isAttached() ? context.getClickedFace().getOpposite() : context.getNearestLookingDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return type.isAttached() ? ATTACHED[state.getValue(FACING).ordinal()] : super.getShape(state, level, pos, context);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine) machine.placed(by);
    }

    /** Buckets fill and empty the tank, and generators charge the item; anything else opens the screen. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (type.hasFluid() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine
                && FluidUtil.interactWithFluidHandler(player, hand, pos, machine.tank, null)) {
            return InteractionResult.SUCCESS;
        }
        if (type.isGenerator() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine && charge(machine, player, hand)) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** Move as much power as fits into the held item. The client can't tell how much there is, so it only checks the item. */
    private static boolean charge(MachineBlockEntity machine, Player player, InteractionHand hand) {
        int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
        EnergyHandler item = ItemAccess.forPlayerSlot(player, slot).getCapability(Capabilities.Energy.ITEM);
        if (item == null || item.getAmountAsInt() >= item.getCapacityAsInt()) return false;
        if (player.level().isClientSide()) return true;
        int moved = EnergyHandlerUtil.move(machine.energy, item, Integer.MAX_VALUE, null);
        player.sendOverlayMessage(Component.translatable(moved > 0 ? "message.abracadabra.charged" : "message.abracadabra.generator_empty",
                String.format("%,d", item.getAmountAsInt()), String.format("%,d", item.getCapacityAsInt())));
        if (moved > 0) machine.getLevel().playSound(null, machine.getBlockPos(), SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.3F, 1.8F);
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            if (machine instanceof BlockSwapperEntity swapper && player.isSecondaryUseActive()) {
                swapper.link(player);
            } else if (machine.mayConfigure(player)) {
                player.openMenu(machine);
            } else {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.abracadabra.machine_not_owner"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    // Redstone: every machine can be switched by it, and sensors give it off.

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            machine.setSignal(level.hasNeighborSignal(pos));
        }
    }

    private boolean isSensor() {
        return type == MachineType.SIMPLE_SENSOR || type == MachineType.ADVANCED_SENSOR;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return isSensor();
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return isSensor() && level.getBlockEntity(pos) instanceof SensorEntity sensor && sensor.isOn() ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return isSensor() && level.getBlockEntity(pos) instanceof SensorEntity sensor && sensor.isOn()
                && sensor.isSet(MachineSetting.STRONG_SIGNAL) ? 15 : 0;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (isSensor()) SensorEntity.updateNeighbors(level, pos, this);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return type.factory.create(type, pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> entityType) {
        if (level.isClientSide() || entityType != Machines.ENTITY.get()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<MachineBlockEntity>) (tickLevel, pos, tickState, machine) ->
                machine.serverTick((ServerLevel) tickLevel);
    }
}
