
package net.bentleybear.abracadabra.registry;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.block.AncientFernBlock;
import net.bentleybear.abracadabra.block.AncientGrassBlock;
import net.bentleybear.abracadabra.block.OtherHerbBlock;
import net.bentleybear.abracadabra.block.ProtectedOtherBlock;
import net.bentleybear.abracadabra.block.ProtectedOtherSlabBlock;
import net.bentleybear.abracadabra.block.ProtectedOtherStairBlock;
import net.bentleybear.abracadabra.block.ProtectedOtherWallBlock;
import net.bentleybear.abracadabra.block.SpecialOreBlock;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;

import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;

import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(Abracadabra.MODID);

    /*
     * Stores all registered material blocks by registry name.
     */
    public static final Map<String, DeferredBlock<Block>> MATERIAL_BLOCKS =
            new LinkedHashMap<>();

    /*
     * Stores the corresponding block items.
     */
    public static final Map<String, DeferredItem<BlockItem>> MATERIAL_BLOCK_ITEMS =
            new LinkedHashMap<>();

    // --------------------------------------------------
    // STANDARD BLOCK REGISTRATION
    // --------------------------------------------------

    /*
     * Register a normal block and its corresponding block item.
     */
    private static DeferredBlock<Block> registerMaterialBlock(
            String name,
            BlockBehaviour.Properties properties
    ) {

        DeferredBlock<Block> block = BLOCKS.registerBlock(
                name,
                Block::new,
                () -> properties
        );

        DeferredItem<BlockItem> blockItem =
                ModItems.ITEMS.registerSimpleBlockItem(name, block);

        MATERIAL_BLOCKS.put(name, block);
        MATERIAL_BLOCK_ITEMS.put(name, blockItem);

        return block;
    }

    /*
     * Register a custom block class and its corresponding block item.
     */
    private static DeferredBlock<Block> registerCustomBlock(
            String name,
            Function<BlockBehaviour.Properties, Block> factory,
            BlockBehaviour.Properties properties
    ) {

        DeferredBlock<Block> block = BLOCKS.registerBlock(
                name,
                factory,
                () -> properties
        );

        DeferredItem<BlockItem> blockItem =
                ModItems.ITEMS.registerSimpleBlockItem(name, block);

        MATERIAL_BLOCKS.put(name, block);
        MATERIAL_BLOCK_ITEMS.put(name, blockItem);

        return block;
    }

    /*
     * Register a custom block with lazily evaluated properties.
     * Used for stairs, slabs and walls that copy another block's properties.
     */
    private static DeferredBlock<Block> registerCustomBlockLazy(
            String name,
            Function<BlockBehaviour.Properties, Block> factory,
            Supplier<BlockBehaviour.Properties> properties
    ) {

        DeferredBlock<Block> block = BLOCKS.registerBlock(
                name,
                factory,
                properties
        );

        DeferredItem<BlockItem> blockItem =
                ModItems.ITEMS.registerSimpleBlockItem(name, block);

        MATERIAL_BLOCKS.put(name, block);
        MATERIAL_BLOCK_ITEMS.put(name, blockItem);

        return block;
    }

    // --------------------------------------------------
    // MATERIAL BLOCK REGISTRATION
    // --------------------------------------------------

    private static void registerMaterial(MaterialDefinition material) {

        // Do not duplicate vanilla Minecraft blocks.
        if (material.vanilla()) {
            return;
        }

        String id = material.id();

        for (MaterialDefinition.Part part : material.parts()) {

            switch (part) {

                case BLOCK -> registerMaterialBlock(
                        id + "_block",
                        BlockBehaviour.Properties.of()
                                .mapColor(MapColor.METAL)
                                .strength(5.0F, 6.0F)
                                .requiresCorrectToolForDrops()
                );

                case RAW_BLOCK -> registerMaterialBlock(
                        "raw_" + id + "_block",
                        BlockBehaviour.Properties.of()
                                .mapColor(MapColor.METAL)
                                .strength(5.0F, 6.0F)
                                .requiresCorrectToolForDrops()
                );

                case STONE_ORE -> registerOre(
                        id + "_ore",
                        MapColor.STONE,
                        3.0F,
                        3.0F
                );

                case DEEPSLATE_ORE -> registerOre(
                        "deepslate_" + id + "_ore",
                        MapColor.DEEPSLATE,
                        4.5F,
                        3.0F
                );

                case NETHER_ORE -> registerOre(
                        "nether_" + id + "_ore",
                        MapColor.NETHER,
                        3.0F,
                        3.0F
                );

                case END_ORE -> registerOre(
                        "end_" + id + "_ore",
                        MapColor.STONE,
                        3.0F,
                        3.0F
                );

                case OTHER_ORE -> registerOre(
                        "other_" + id + "_ore",
                        MapColor.STONE,
                        3.0F,
                        3.0F
                );

                // These parts are registered in ModItems.
                case NUGGET,
                     RAW,
                     INGOT,
                     GEM,
                     DUST,
                     GEAR,
                     PLATE,
                     ROD -> {
                }
            }
        }
    }

    /*
     * Standard material ore registration.
     */
    private static void registerOre(
            String name,
            MapColor mapColor,
            float hardness,
            float resistance
    ) {

        registerMaterialBlock(
                name,
                BlockBehaviour.Properties.of()
                        .mapColor(mapColor)
                        .strength(hardness, resistance)
                        .requiresCorrectToolForDrops()
        );
    }

    /*
     * Register all non-vanilla material blocks.
     */
    private static void registerAllMaterialBlocks() {

        for (MaterialDefinition material : Materials.ALL) {
            registerMaterial(material);
        }
    }

    // --------------------------------------------------
    // SPECIAL ORE REGISTRATION
    // --------------------------------------------------

    private static DeferredBlock<Block> registerSpecialOreBlock(
            String name,
            UniformInt xp,
            BlockBehaviour.Properties properties
    ) {

        DeferredBlock<Block> block = BLOCKS.registerBlock(
                name,
                p -> new SpecialOreBlock(xp, p),
                () -> properties
        );

        DeferredItem<BlockItem> blockItem =
                ModItems.ITEMS.registerSimpleBlockItem(name, block);

        MATERIAL_BLOCKS.put(name, block);
        MATERIAL_BLOCK_ITEMS.put(name, blockItem);

        return block;
    }

    // --------------------------------------------------
    // SPECIAL BLOCKS AND ANCIENT TERRAIN
    // --------------------------------------------------

    private static void registerSpecialBlocks() {

        // --------------------------------------------------
        // SPECIAL ORES
        // --------------------------------------------------

        registerSpecialOreBlock(
                "allthemodium_ore",
                UniformInt.of(10, 30),
                BlockBehaviour.Properties.of()
                        .sound(SoundType.ANCIENT_DEBRIS)
                        .strength(-1.0F, 1500.0F)
        );

        registerSpecialOreBlock(
                "deepslate_allthemodium_ore",
                UniformInt.of(15, 35),
                BlockBehaviour.Properties.of()
                        .sound(SoundType.ANCIENT_DEBRIS)
                        .strength(-1.0F, 1500.0F)
        );

        registerSpecialOreBlock(
                "other_allthemodium_ore",
                UniformInt.of(15, 35),
                BlockBehaviour.Properties.of()
                        .sound(SoundType.ANCIENT_DEBRIS)
                        .strength(-1.0F, 1500.0F)
        );

        registerSpecialOreBlock(
                "vibranium_ore",
                UniformInt.of(20, 40),
                BlockBehaviour.Properties.of()
                        .sound(SoundType.NETHER_ORE)
                        .strength(-1.0F, 2500.0F)
        );

        registerSpecialOreBlock(
                "other_vibranium_ore",
                UniformInt.of(25, 45),
                BlockBehaviour.Properties.of()
                        .sound(SoundType.NETHER_ORE)
                        .strength(-1.0F, 2500.0F)
        );

        registerSpecialOreBlock(
                "unobtainium_ore",
                UniformInt.of(30, 50),
                BlockBehaviour.Properties.of()
                        .sound(SoundType.NETHER_GOLD_ORE)
                        .strength(-1.0F, 5000.0F)
        );

        // --------------------------------------------------
        // RAW MATERIAL BLOCKS
        // --------------------------------------------------

        registerMaterialBlock(
                "raw_allthemodium_block",
                BlockBehaviour.Properties.of()
                        .strength(3.0F)
                        .sound(SoundType.STONE)
        );

        registerMaterialBlock(
                "raw_vibranium_block",
                BlockBehaviour.Properties.of()
                        .strength(3.0F)
                        .sound(SoundType.STONE)
        );

        registerMaterialBlock(
                "raw_unobtainium_block",
                BlockBehaviour.Properties.of()
                        .strength(3.0F)
                        .sound(SoundType.STONE)
        );

        // --------------------------------------------------
        // STORAGE BLOCKS
        // --------------------------------------------------

        registerMaterialBlock(
                "allthemodium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(SoundType.METAL)
        );

        registerMaterialBlock(
                "vibranium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(SoundType.METAL)
        );

        registerMaterialBlock(
                "unobtainium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(SoundType.METAL)
        );

        // --------------------------------------------------
        // COMBINATION STORAGE BLOCKS
        // --------------------------------------------------

        registerMaterialBlock(
                "unobtainium_allthemodium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(SoundType.METAL)
        );

        registerMaterialBlock(
                "unobtainium_vibranium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(SoundType.METAL)
        );

        registerMaterialBlock(
                "vibranium_allthemodium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(SoundType.METAL)
        );

        // --------------------------------------------------
        // SPECIAL BLOCKS
        // --------------------------------------------------

        registerMaterialBlock(
                "piglich_heart_block",
                BlockBehaviour.Properties.of()
                        .sound(SoundType.AMETHYST)
        );

        // --------------------------------------------------
        // ANCIENT TERRAIN
        // --------------------------------------------------

        registerCustomBlock(
                "ancient_dirt",
                Block::new,
                BlockBehaviour.Properties.of()
                        .sound(SoundType.WET_GRASS)
                        .strength(0.6F)
        );

        registerCustomBlock(
                "ancient_grass",
                AncientGrassBlock::new,
                BlockBehaviour.Properties.of()
                        .randomTicks()
                        .sound(SoundType.MOSS)
                        .strength(0.6F)
        );

        registerCustomBlock(
                "ancient_podzol",
                Block::new,
                BlockBehaviour.Properties.ofFullCopy(Blocks.PODZOL)
        );

        // --------------------------------------------------
        // ANCIENT VEGETATION
        // --------------------------------------------------

        registerCustomBlock(
                "ancient_fern",
                AncientFernBlock::new,
                BlockBehaviour.Properties.ofFullCopy(Blocks.FERN)
        );

        registerCustomBlock(
                "ancient_herb",
                OtherHerbBlock::new,
                BlockBehaviour.Properties.of()
                        .sound(SoundType.WET_GRASS)
                        .instabreak()
                        .noCollision()
        );

        registerCustomBlock(
                "soul_herb",
                OtherHerbBlock::new,
                BlockBehaviour.Properties.of()
                        .sound(SoundType.WET_GRASS)
                        .instabreak()
                        .noCollision()
        );
    }

    // --------------------------------------------------
    // ANCIENT STONE BLOCK FAMILY
    // --------------------------------------------------

    private static void registerAncientStoneBlocks() {

        // --------------------------------------------------
        // MAIN ANCIENT STONE BLOCKS
        // --------------------------------------------------

        registerCustomBlock(
                "ancient_stone",
                Block::new,
                BlockBehaviour.Properties.of()
                        .sound(SoundType.STONE)
                        .isRedstoneConductor((state, level, pos) -> false)
                        .strength(1.5F)
        );

        registerCustomBlock(
                "smooth_ancient_stone",
                Block::new,
                BlockBehaviour.Properties.of()
                        .requiresCorrectToolForDrops()
                        .sound(SoundType.STONE)
                        .isRedstoneConductor((state, level, pos) -> false)
                        .strength(2.25F)
        );

        registerCustomBlock(
                "mossy_ancient_stone",
                Block::new,
                BlockBehaviour.Properties.of()
                        .sound(SoundType.MOSS_CARPET)
                        .isRedstoneConductor((state, level, pos) -> false)
                        .strength(1.5F)
        );

        // --------------------------------------------------
        // DECORATIVE ANCIENT STONE BLOCKS
        // --------------------------------------------------

        registerCustomBlock(
                "ancient_stone_bricks",
                ProtectedOtherBlock::new,
                BlockBehaviour.Properties.of()
        );

        registerCustomBlock(
                "chiseled_ancient_stone_bricks",
                ProtectedOtherBlock::new,
                BlockBehaviour.Properties.of()
        );

        registerCustomBlock(
                "cracked_ancient_stone_bricks",
                ProtectedOtherBlock::new,
                BlockBehaviour.Properties.of()
        );

        registerCustomBlock(
                "polished_ancient_stone",
                ProtectedOtherBlock::new,
                BlockBehaviour.Properties.of()
        );

        // --------------------------------------------------
        // WALLS
        // --------------------------------------------------

        registerCustomBlockLazy(
                "ancient_stone_wall",
                WallBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("ancient_stone").get()
                )
        );

        registerCustomBlockLazy(
                "smooth_ancient_stone_wall",
                WallBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("smooth_ancient_stone").get()
                )
        );

        registerCustomBlockLazy(
                "mossy_ancient_stone_wall",
                WallBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("mossy_ancient_stone").get()
                )
        );

        registerCustomBlockLazy(
                "ancient_stone_brick_wall",
                ProtectedOtherWallBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("ancient_stone_bricks").get()
                )
        );

        registerCustomBlockLazy(
                "chiseled_ancient_stone_brick_wall",
                ProtectedOtherWallBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("chiseled_ancient_stone_bricks").get()
                )
        );

        registerCustomBlockLazy(
                "cracked_ancient_stone_brick_wall",
                ProtectedOtherWallBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("cracked_ancient_stone_bricks").get()
                )
        );

        registerCustomBlockLazy(
                "polished_ancient_stone_wall",
                ProtectedOtherWallBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("polished_ancient_stone").get()
                )
        );

        // --------------------------------------------------
        // STAIRS
        // --------------------------------------------------

        registerCustomBlockLazy(
                "ancient_stone_stairs",
                p -> new StairBlock(
                        MATERIAL_BLOCKS.get("ancient_stone").get()
                                .defaultBlockState(), p
                ),
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("ancient_stone").get()
                )
        );

        registerCustomBlockLazy(
                "smooth_ancient_stone_stairs",
                p -> new StairBlock(
                        MATERIAL_BLOCKS.get("smooth_ancient_stone").get()
                                .defaultBlockState(), p
                ),
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("smooth_ancient_stone").get()
                )
        );

        registerCustomBlockLazy(
                "mossy_ancient_stone_stairs",
                p -> new StairBlock(
                        MATERIAL_BLOCKS.get("mossy_ancient_stone").get()
                                .defaultBlockState(), p
                ),
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("mossy_ancient_stone").get()
                )
        );

        registerCustomBlockLazy(
                "ancient_stone_brick_stairs",
                p -> new ProtectedOtherStairBlock(
                        MATERIAL_BLOCKS.get("ancient_stone_bricks").get()
                                .defaultBlockState(), p
                ),
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("ancient_stone_bricks").get()
                )
        );

        registerCustomBlockLazy(
                "chiseled_ancient_stone_brick_stairs",
                p -> new ProtectedOtherStairBlock(
                        MATERIAL_BLOCKS.get("chiseled_ancient_stone_bricks").get()
                                .defaultBlockState(), p
                ),
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("chiseled_ancient_stone_bricks").get()
                )
        );

        registerCustomBlockLazy(
                "cracked_ancient_stone_brick_stairs",
                p -> new ProtectedOtherStairBlock(
                        MATERIAL_BLOCKS.get("cracked_ancient_stone_bricks").get()
                                .defaultBlockState(), p
                ),
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("cracked_ancient_stone_bricks").get()
                )
        );

        registerCustomBlockLazy(
                "polished_ancient_stone_stairs",
                p -> new ProtectedOtherStairBlock(
                        MATERIAL_BLOCKS.get("polished_ancient_stone").get()
                                .defaultBlockState(), p
                ),
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("polished_ancient_stone").get()
                )
        );

        // --------------------------------------------------
        // SLABS
        // --------------------------------------------------

        registerCustomBlockLazy(
                "ancient_stone_slab",
                SlabBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("ancient_stone").get()
                )
        );

        registerCustomBlockLazy(
                "smooth_ancient_stone_slab",
                SlabBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("smooth_ancient_stone").get()
                )
        );

        registerCustomBlockLazy(
                "mossy_ancient_stone_slab",
                SlabBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("mossy_ancient_stone").get()
                )
        );

        registerCustomBlockLazy(
                "ancient_stone_brick_slab",
                ProtectedOtherSlabBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("ancient_stone_bricks").get()
                )
        );

        registerCustomBlockLazy(
                "chiseled_ancient_stone_brick_slab",
                ProtectedOtherSlabBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("chiseled_ancient_stone_bricks").get()
                )
        );

        registerCustomBlockLazy(
                "cracked_ancient_stone_brick_slab",
                ProtectedOtherSlabBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("cracked_ancient_stone_bricks").get()
                )
        );

        registerCustomBlockLazy(
                "polished_ancient_stone_slab",
                ProtectedOtherSlabBlock::new,
                () -> BlockBehaviour.Properties.ofFullCopy(
                        MATERIAL_BLOCKS.get("polished_ancient_stone").get()
                )
        );
    }

    // --------------------------------------------------
    // MAIN REGISTRATION
    // --------------------------------------------------

    /*
     * Called once from the Abracadabra constructor.
     */
    public static void register() {

        registerAllMaterialBlocks();

        registerSpecialBlocks();

        registerAncientStoneBlocks();
    }

    // --------------------------------------------------
    // BLOCK LOOKUPS
    // --------------------------------------------------

    public static DeferredBlock<Block> getMaterialBlock(String name) {
        return MATERIAL_BLOCKS.get(name);
    }

    public static DeferredItem<BlockItem> getMaterialBlockItem(String name) {
        return MATERIAL_BLOCK_ITEMS.get(name);
    }
}
