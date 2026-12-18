package net.bentleybear.abracadabra.item;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * Pickaxe, axe, shovel and hoe in one. Right-click strips, scrapes and
 * un-waxes like an axe, or flattens a path like a shovel.
 */
public class PaxelItem extends Item {

    private static final List<ItemAbility> USE_ACTIONS = List.of(
            ItemAbilities.AXE_STRIP,
            ItemAbilities.AXE_SCRAPE,
            ItemAbilities.AXE_WAX_OFF,
            ItemAbilities.SHOVEL_FLATTEN
    );

    public PaxelItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);

        for (ItemAbility ability : USE_ACTIONS) {
            if (ability == ItemAbilities.SHOVEL_FLATTEN
                    && (context.getClickedFace() == Direction.DOWN || !level.getBlockState(pos.above()).isAir())) {
                continue;
            }
            BlockState modified = state.getToolModifiedState(context, ability, false);
            if (modified == null) {
                continue;
            }
            SoundEvent sound = ability == ItemAbilities.SHOVEL_FLATTEN ? SoundEvents.SHOVEL_FLATTEN
                    : ability == ItemAbilities.AXE_STRIP ? SoundEvents.AXE_STRIP
                    : ability == ItemAbilities.AXE_SCRAPE ? SoundEvents.AXE_SCRAPE
                    : SoundEvents.AXE_WAX_OFF;
            level.playSound(context.getPlayer(), pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (!level.isClientSide()) {
                level.setBlock(pos, modified, 11);
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(context.getPlayer(), modified));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean canPerformAction(ItemInstance stack, ItemAbility ability) {
        return ItemAbilities.DEFAULT_AXE_ACTIONS.contains(ability)
                || ItemAbilities.DEFAULT_SHOVEL_ACTIONS.contains(ability);
    }
}
