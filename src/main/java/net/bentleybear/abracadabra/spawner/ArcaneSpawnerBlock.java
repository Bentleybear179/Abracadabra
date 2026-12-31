package net.bentleybear.abracadabra.spawner;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Spawner;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import org.jspecify.annotations.Nullable;

/** What vanilla's spawner becomes when it is mined with Silk Touch or changed with an item. It keeps its mob, can be moved, and is changed with items, see {@link SpawnerModifier}. */
public class ArcaneSpawnerBlock extends BaseEntityBlock {

    /** Whether it is at work: a mob is in it, a player is near and so on. Its eyes glow then. */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public ArcaneSpawnerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArcaneSpawnerEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Spawners.ENTITY.get(), level.isClientSide() ? ArcaneSpawnerEntity::clientTick : ArcaneSpawnerEntity::serverTick);
    }

    /** Tells which mob is in it, and what has been changed. */
    static class Item extends BlockItem {
        Item(Block block, Properties properties) {
            super(block, properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, display, tooltip, flag);
            var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
            Spawner.appendHoverText(data, tooltip, "SpawnData");
            if (data != null) SpawnerModifier.describe(data.copyTagWithoutId(), tooltip);
        }
    }
}
