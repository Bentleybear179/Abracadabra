package net.bentleybear.abracadabra.registry;

import net.minecraft.world.item.Item;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.bentleybear.abracadabra.block.BuddingTimeCrystalBlock;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.AmethystBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/** Time crystals as blocks: the storage block, the budding block the Forger makes, and what grows on it and drops. */
public final class ModCrystals {

    private ModCrystals() {
    }

    /** In creative tab order. */
    public static final List<DeferredItem<BlockItem>> ITEMS = new ArrayList<>();

    public static final DeferredBlock<Block> TIME_CRYSTAL_BLOCK = block("time_crystal_block", AmethystBlock::new, Blocks.AMETHYST_BLOCK);
    public static final DeferredBlock<Block> BUDDING_TIME_CRYSTAL = block("budding_time_crystal", BuddingTimeCrystalBlock::new, Blocks.BUDDING_AMETHYST);

    /** From the first bud to the full cluster, with the sizes of the amethyst ones. */
    public static final List<DeferredBlock<Block>> GROWTH = List.of(
            block("small_time_crystal_bud", properties -> new AmethystClusterBlock(3, 8, properties), Blocks.SMALL_AMETHYST_BUD),
            block("medium_time_crystal_bud", properties -> new AmethystClusterBlock(4, 10, properties), Blocks.MEDIUM_AMETHYST_BUD),
            block("large_time_crystal_bud", properties -> new AmethystClusterBlock(5, 10, properties), Blocks.LARGE_AMETHYST_BUD),
            block("time_crystal_cluster", properties -> new AmethystClusterBlock(7, 10, properties), Blocks.AMETHYST_CLUSTER));

    /** What clusters drop. Four make a Time Crystal. */
    public static final DeferredItem<Item> TIME_SHARD = ModItems.ITEMS.registerItem("time_shard", Item::new);

    private static DeferredBlock<Block> block(String name, Function<BlockBehaviour.Properties, Block> factory, Block like) {
        DeferredBlock<Block> block = ModBlocks.BLOCKS.registerBlock(name, factory,
                () -> BlockBehaviour.Properties.ofFullCopy(like).mapColor(MapColor.COLOR_LIGHT_GREEN));
        ITEMS.add(ModItems.ITEMS.registerSimpleBlockItem(name, block));
        return block;
    }

    /** Loads this class. Called once from the Abracadabra constructor, before the block register. */
    public static void register() {
    }
}
