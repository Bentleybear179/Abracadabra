package net.bentleybear.abracadabra.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import net.bentleybear.abracadabra.block.MiniPortalBlock;
import net.bentleybear.abracadabra.item.WitherCompassItem;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * AllTheTweaks' blocks and items, and AllTheCompressed's flint and blaze rod
 * blocks. Recipes are in data/abracadabra/recipe/tweaks.
 */
public final class ModTweaks {

    private ModTweaks() {
    }

    /** Every block, in registration order (used by the data generators). */
    public static final List<DeferredBlock<Block>> BLOCKS = new ArrayList<>();

    /** Every block item and item, in registration order (used by the creative tab). */
    public static final List<DeferredItem<?>> ITEMS = new ArrayList<>();

    public static DeferredItem<Item> ATM_STAR;

    private static void block(String name, Function<BlockBehaviour.Properties, Block> factory,
                              BlockBehaviour.Properties properties) {
        DeferredBlock<Block> block = ModBlocks.BLOCKS.registerBlock(name, factory, () -> properties);
        BLOCKS.add(block);
        ITEMS.add(ModItems.ITEMS.registerSimpleBlockItem(name, block));
    }

    private static DeferredItem<Item> item(String name, Function<Item.Properties, Item> factory,
                                           UnaryOperator<Item.Properties> properties) {
        DeferredItem<Item> item = ModItems.ITEMS.registerItem(name, p -> factory.apply(properties.apply(p)));
        ITEMS.add(item);
        return item;
    }

    /** Shiny like an enchanted item. */
    private static Item.Properties shiny(Item.Properties properties) {
        return properties.rarity(Rarity.EPIC).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    private static BlockBehaviour.Properties storage(ResourceKey<BlockSoundSet> sound) {
        return BlockBehaviour.Properties.of().strength(0.85F, 1.0F).sound(sound);
    }

    private static BlockBehaviour.Properties decoration(ResourceKey<BlockSoundSet> sound) {
        return BlockBehaviour.Properties.of().strength(0.75F).sound(sound).noOcclusion();
    }

    /** Called once from the Abracadabra constructor, before ModCompressedBlocks (which compresses some of these). */
    public static void register() {
        // Storage blocks
        block("ender_pearl_block", Block::new, storage(BlockSoundSets.GLASS).mapColor(MapColor.COLOR_CYAN));
        block("nether_star_block", Block::new, storage(BlockSoundSets.GLASS).mapColor(MapColor.SNOW));
        block("atm_star_block", Block::new, storage(BlockSoundSets.METAL).mapColor(MapColor.COLOR_PURPLE));
        block("greg_star_block", Block::new, storage(BlockSoundSets.METAL).mapColor(MapColor.COLOR_LIGHT_BLUE));
        block("flint_block", Block::new, BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE).strength(1.5F, 6.0F).sound(BlockSoundSets.STONE));
        block("blaze_rod_block", Block::new, BlockBehaviour.Properties.of()
                .mapColor(MapColor.GOLD).strength(1.5F, 6.0F).sound(BlockSoundSets.METAL).lightLevel(state -> 8));

        // Decorations
        block("mini_nether", MiniPortalBlock::new, decoration(BlockSoundSets.NETHERRACK));
        block("mini_end", MiniPortalBlock::new, decoration(BlockSoundSets.STONE));
        block("mini_exit", MiniPortalBlock::new, decoration(BlockSoundSets.STONE));
        block("trophy_atm", Block::new, decoration(BlockSoundSets.NETHERRACK));

        // Crafting components
        ATM_STAR = item("atm_star", Item::new, ModTweaks::shiny);
        item("greg_star", Item::new, ModTweaks::shiny);
        item("atm_star_shard", Item::new, ModTweaks::shiny);
        item("allthecatalystium", Item::new, ModTweaks::shiny);
        for (String name : List.of("dimensional_seed", "dragon_soul", "improbable_probability_device",
                "nexium_emitter", "oblivion_shard", "patrick_star", "philosophers_fuel", "pulsating_black_hole")) {
            item(name, Item::new, p -> p.rarity(Rarity.RARE));
        }
        item("withers_compass", WitherCompassItem::new, p -> p.stacksTo(1).rarity(Rarity.RARE));
    }
}
