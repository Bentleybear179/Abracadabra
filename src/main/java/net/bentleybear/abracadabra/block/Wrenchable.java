package net.bentleybear.abracadabra.block;

import com.mojang.logging.LogUtils;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** A block entity that sneak-right-clicking with any mod's wrench picks up with everything in it. */
public interface Wrenchable {

    /** Whether a player may take it. */
    default boolean mayWrench(Player player) {
        return true;
    }

    /** Last changes to the item and the block entity's data that goes in it. Also gets called for an untouched block entity, to compare with. */
    default void wrenched(ItemStack stack, CompoundTag data) {
    }

    /** The block's item with everything in it. An untouched block gives a plain item, which stacks. */
    private static ItemStack pack(ServerLevel level, BaseContainerBlockEntity entity) {
        BlockState state = entity.getBlockState();
        ItemStack stack = new ItemStack(state.getBlock());
        CompoundTag data = data(level, entity, stack);
        BlockEntity untouched = ((EntityBlock) state.getBlock()).newBlockEntity(entity.getBlockPos(), state);
        if (!data.equals(data(level, untouched, stack.copy()))) {
            stack.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(entity.getType(), data));
        }
        stack.applyComponents(entity.collectComponents());
        if (ItemContainerContents.EMPTY.equals(stack.get(DataComponents.CONTAINER))) stack.remove(DataComponents.CONTAINER);
        return stack;
    }

    private static CompoundTag data(ServerLevel level, BlockEntity entity, ItemStack stack) {
        try (var problems = new ProblemReporter.ScopedCollector(entity.problemPath(), LogUtils.getLogger())) {
            TagValueOutput output = TagValueOutput.createWithContext(problems, level.registryAccess());
            entity.saveCustomOnly(output);
            // Items and the name go in components of their own.
            entity.removeComponentsFromTag(output);
            CompoundTag data = output.buildResult();
            ((Wrenchable) entity).wrenched(stack, data);
            return data;
        }
    }

    /** Before the wrench or the block get to do anything else with the click. */
    @EventBusSubscriber(modid = Abracadabra.MODID)
    final class Handler {

        private Handler() {
        }

        @SubscribeEvent
        static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
            Player player = event.getEntity();
            if (!player.isSecondaryUseActive() || !player.mayBuild() || !event.getItemStack().is(Tags.Items.TOOLS_WRENCH)
                    || !(event.getLevel().getBlockEntity(event.getPos()) instanceof BaseContainerBlockEntity entity)
                    || !(entity instanceof Wrenchable wrenchable)) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (!(event.getLevel() instanceof ServerLevel level)) return;
            if (!wrenchable.mayWrench(player)) {
                player.sendOverlayMessage(Component.translatable("message.abracadabra.machine_not_owner"));
                return;
            }
            ItemStack stack = pack(level, entity);
            // Everything is in the item now, so nothing may drop from the block.
            entity.clearContent();
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, event.getPos(), Block.getId(entity.getBlockState()));
            level.removeBlock(event.getPos(), false);
            Block.popResource(level, event.getPos(), stack);
        }
    }
}
