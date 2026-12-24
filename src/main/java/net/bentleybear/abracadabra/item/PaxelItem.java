package net.bentleybear.abracadabra.item;

import java.util.List;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.item.context.UseOnContext;

import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * Pickaxe, axe, shovel and hoe in one. Right-click strips, scrapes and un-waxes like an
 * axe, or flattens a path like a shovel, using the vanilla block transformers.
 */
public class PaxelItem extends Item {

    private static final List<ResourceKey<BlockTransformer>> TRANSFORMERS = List.of(BlockTransformers.AXE, BlockTransformers.SHOVEL);
    private static final Set<ItemAbility> ACTIONS = Set.of(
            ItemAbilities.PICKAXE_DIG, ItemAbilities.AXE_DIG, ItemAbilities.SHOVEL_DIG, ItemAbilities.HOE_DIG);

    public PaxelItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var registry = context.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK_TRANSFORMER);
        for (ResourceKey<BlockTransformer> key : TRANSFORMERS) {
            Holder<BlockTransformer> transformer = registry.get(key).orElse(null);
            if (transformer == null) continue;
            InteractionResult result = transformer.value().transformBlock(context, transformer);
            if (result != InteractionResult.PASS) return result;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean canPerformAction(ItemInstance stack, ItemAbility ability) {
        return ACTIONS.contains(ability);
    }
}
