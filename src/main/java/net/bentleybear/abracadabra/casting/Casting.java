package net.bentleybear.abracadabra.casting;

import java.util.List;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;

/** The Casting Table and the Casting Basin, which a Foundry next to them pours molten metal into. */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class Casting {

    private Casting() {
    }

    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Abracadabra.MODID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Abracadabra.MODID);

    /** What the basin makes from an item with something poured over it. */
    public static final DeferredHolder<RecipeType<?>, RecipeType<CastingRecipe>> RECIPE = RECIPE_TYPES.register("casting", RecipeType::simple);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CastingRecipe>> SERIALIZER =
            RECIPE_SERIALIZERS.register("casting", () -> new RecipeSerializer<>(CastingRecipe.CODEC, CastingRecipe.STREAM_CODEC));

    public static final DeferredBlock<CastingBlock> TABLE = block("casting_table", false);
    public static final DeferredBlock<CastingBlock> BASIN = block("casting_basin", true);

    /** Smelted from steel. The Foundry, table and basin are made of it. */
    public static final DeferredItem<Item> SEARED_STEEL = ModItems.ITEMS.registerItem("seared_steel", Item::new);
    public static final DeferredBlock<Block> SEARED_STEEL_BRICKS = ModBlocks.BLOCKS.registerBlock("seared_steel_bricks", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(BlockSoundSets.DEEPSLATE_BRICKS));
    public static final DeferredItem<BlockItem> SEARED_STEEL_BRICKS_ITEM = ModItems.ITEMS.registerSimpleBlockItem("seared_steel_bricks", SEARED_STEEL_BRICKS);

    /** Goes on a Casting Table, which can turn it into any cast. */
    public static final DeferredItem<Item> BLANK_CAST = ModItems.ITEMS.registerItem("blank_cast", Item::new);

    public static final DeferredBlock<SpoutBlock> SPOUT = ModBlocks.BLOCKS.registerBlock("spout", SpoutBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.0F).sound(BlockSoundSets.DEEPSLATE_BRICKS).noOcclusion());
    public static final DeferredItem<BlockItem> SPOUT_ITEM = ModItems.ITEMS.registerSimpleBlockItem("spout", SPOUT);

    public static final DeferredItem<BlockItem> TABLE_ITEM = ModItems.ITEMS.registerSimpleBlockItem("casting_table", TABLE);
    public static final DeferredItem<BlockItem> BASIN_ITEM = ModItems.ITEMS.registerSimpleBlockItem("casting_basin", BASIN);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CastingEntity>> ENTITY =
            ModBlocks.BLOCK_ENTITIES.register("casting", () -> new BlockEntityType<>(CastingEntity::new, TABLE.get(), BASIN.get()));

    private static DeferredBlock<CastingBlock> block(String name, boolean basin) {
        return ModBlocks.BLOCKS.registerBlock(name, properties -> basin ? new CastingBlock(true, properties) : new CastingBlock.Table(properties),
                () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F).sound(BlockSoundSets.DEEPSLATE_BRICKS).noOcclusion());
    }

    public static List<CastingBlock> blocks() {
        return List.of(TABLE.get(), BASIN.get());
    }

    /** Called once from the Abracadabra constructor, before the item and block registers. */
    public static void register(IEventBus modEventBus) {
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
    }

    /** For JEI. */
    @SubscribeEvent
    static void onDatapackSync(OnDatapackSyncEvent event) {
        event.sendRecipes(RECIPE.get());
    }

    /** Lets hoppers and pipes use them, too. */
    @SubscribeEvent
    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, ENTITY.get(), WorldlyContainerWrapper::new);
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ENTITY.get(), (casting, side) -> casting.tank);
    }
}
