
package net.bentleybear.abracadabra.registry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.block.AncientCaveVinesBodyBlock;
import net.bentleybear.abracadabra.block.AncientCaveVinesHeadBlock;
import net.bentleybear.abracadabra.block.AncientFernBlock;
import net.bentleybear.abracadabra.block.ModBrushableBlock;
import net.bentleybear.abracadabra.block.entity.ModBrushableBlockEntity;
import net.bentleybear.abracadabra.block.AncientGrassBlock;
import net.bentleybear.abracadabra.block.OtherHerbBlock;
import net.bentleybear.abracadabra.block.ProtectedOtherBlock;
import net.bentleybear.abracadabra.block.ProtectedOtherSlabBlock;
import net.bentleybear.abracadabra.block.ProtectedOtherStairBlock;
import net.bentleybear.abracadabra.block.ProtectedOtherWallBlock;
import net.bentleybear.abracadabra.block.SpecialOreBlock;
import net.bentleybear.abracadabra.block.TeleportPadBlock;
import net.bentleybear.abracadabra.data.worldgen.ModWoodWorldgen;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;

import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.bentleybear.abracadabra.block.PlantPotBlock;
import net.bentleybear.abracadabra.block.entity.PlantPotBlockEntity;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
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
     * Ancient cave vines. No block items: soul berries place them, like glow berries.
     */
    public static final DeferredBlock<Block> ANCIENT_CAVE_VINES = BLOCKS.registerBlock(
            "ancient_cave_vines", AncientCaveVinesHeadBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT));

    public static final DeferredBlock<Block> ANCIENT_CAVE_VINES_PLANT = BLOCKS.registerBlock(
            "ancient_cave_vines_plant", AncientCaveVinesBodyBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT));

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

    /** Only registered with Applied Energistics 2. Their loot tables are in src/main/resources, with the same condition. */
    public static final List<String> CERTUS_ORES = List.of("certus_quartz_ore", "deepslate_certus_quartz_ore");

    /*
     * Register all non-vanilla material blocks.
     */
    private static void registerAllMaterialBlocks() {

        for (MaterialDefinition material : Materials.ALL) {
            registerMaterial(material);
        }

        // Applied Energistics 2 no longer has these ores of its own. They drop its crystals, so they only exist
        // with it installed, and their data files have the same condition.
        if (ModList.get().isLoaded("ae2")) {
            registerOre("certus_quartz_ore", MapColor.STONE, 3.0F, 3.0F);
            registerOre("deepslate_certus_quartz_ore", MapColor.DEEPSLATE, 4.5F, 3.0F);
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
                        .sound(BlockSoundSets.ANCIENT_DEBRIS)
                        .strength(-1.0F, 1500.0F)
        );

        registerSpecialOreBlock(
                "deepslate_allthemodium_ore",
                UniformInt.of(15, 35),
                BlockBehaviour.Properties.of()
                        .sound(BlockSoundSets.ANCIENT_DEBRIS)
                        .strength(-1.0F, 1500.0F)
        );

        registerSpecialOreBlock(
                "other_allthemodium_ore",
                UniformInt.of(15, 35),
                BlockBehaviour.Properties.of()
                        .sound(BlockSoundSets.ANCIENT_DEBRIS)
                        .strength(-1.0F, 1500.0F)
        );

        registerSpecialOreBlock(
                "vibranium_ore",
                UniformInt.of(20, 40),
                BlockBehaviour.Properties.of()
                        .sound(BlockSoundSets.NETHER_ORE)
                        .strength(-1.0F, 2500.0F)
        );

        registerSpecialOreBlock(
                "other_vibranium_ore",
                UniformInt.of(25, 45),
                BlockBehaviour.Properties.of()
                        .sound(BlockSoundSets.NETHER_ORE)
                        .strength(-1.0F, 2500.0F)
        );

        registerSpecialOreBlock(
                "unobtainium_ore",
                UniformInt.of(30, 50),
                BlockBehaviour.Properties.of()
                        .sound(BlockSoundSets.NETHER_GOLD_ORE)
                        .strength(-1.0F, 5000.0F)
        );

        // --------------------------------------------------
        // RAW MATERIAL BLOCKS
        // --------------------------------------------------

        registerMaterialBlock(
                "raw_allthemodium_block",
                BlockBehaviour.Properties.of()
                        .strength(3.0F)
                        .sound(BlockSoundSets.STONE)
        );

        registerMaterialBlock(
                "raw_vibranium_block",
                BlockBehaviour.Properties.of()
                        .strength(3.0F)
                        .sound(BlockSoundSets.STONE)
        );

        registerMaterialBlock(
                "raw_unobtainium_block",
                BlockBehaviour.Properties.of()
                        .strength(3.0F)
                        .sound(BlockSoundSets.STONE)
        );

        // --------------------------------------------------
        // STORAGE BLOCKS
        // --------------------------------------------------

        registerMaterialBlock(
                "allthemodium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(BlockSoundSets.METAL)
        );

        registerMaterialBlock(
                "vibranium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(BlockSoundSets.METAL)
        );

        registerMaterialBlock(
                "unobtainium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(BlockSoundSets.METAL)
        );

        // --------------------------------------------------
        // COMBINATION STORAGE BLOCKS
        // --------------------------------------------------

        registerMaterialBlock(
                "unobtainium_allthemodium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(BlockSoundSets.METAL)
        );

        registerMaterialBlock(
                "unobtainium_vibranium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(BlockSoundSets.METAL)
        );

        registerMaterialBlock(
                "vibranium_allthemodium_block",
                BlockBehaviour.Properties.of()
                        .strength(7.0F)
                        .sound(BlockSoundSets.METAL)
        );

        // --------------------------------------------------
        // SPECIAL BLOCKS
        // --------------------------------------------------

        registerMaterialBlock(
                "piglich_heart_block",
                BlockBehaviour.Properties.of()
                        .sound(BlockSoundSets.AMETHYST_BLOCK)
        );

        // --------------------------------------------------
        // ANCIENT TERRAIN
        // --------------------------------------------------

        registerCustomBlock(
                "ancient_dirt",
                Block::new,
                BlockBehaviour.Properties.of()
                        .sound(BlockSoundSets.WET_GRASS)
                        .strength(0.6F)
        );

        registerCustomBlock(
                "ancient_grass",
                AncientGrassBlock::new,
                BlockBehaviour.Properties.of()
                        .randomTicks()
                        .sound(BlockSoundSets.MOSS)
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
                        .sound(BlockSoundSets.WET_GRASS)
                        .instabreak()
                        .noCollision()
        );

        registerCustomBlock(
                "soul_herb",
                OtherHerbBlock::new,
                BlockBehaviour.Properties.of()
                        .sound(BlockSoundSets.WET_GRASS)
                        .instabreak()
                        .noCollision()
        );

        registerCustomBlock(
                "demonic_herb",
                OtherHerbBlock::new,
                BlockBehaviour.Properties.of()
                        .sound(BlockSoundSets.WET_GRASS)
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
                        .sound(BlockSoundSets.STONE)
                        .isRedstoneConductor((state, level, pos) -> false)
                        .strength(1.5F)
        );

        registerCustomBlock(
                "smooth_ancient_stone",
                Block::new,
                BlockBehaviour.Properties.of()
                        .requiresCorrectToolForDrops()
                        .sound(BlockSoundSets.STONE)
                        .isRedstoneConductor((state, level, pos) -> false)
                        .strength(2.25F)
        );

        registerCustomBlock(
                "mossy_ancient_stone",
                Block::new,
                BlockBehaviour.Properties.of()
                        .sound(BlockSoundSets.MOSS_CARPET)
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
    // ANCIENT AND SOUL WOOD FAMILIES
    // --------------------------------------------------

    private static void registerWoodFamilies() {
        for (String family : ModWoodFamilies.FAMILIES) {
            boolean soul = ModWoodFamilies.nether(family);
            BlockSetType blockSet = soul ? BlockSetType.CRIMSON : BlockSetType.DEFAULT_WOOD;
            WoodType woodType = soul ? WoodType.CRIMSON : WoodType.OAK;
            Block log = soul ? Blocks.CRIMSON_STEM : Blocks.OAK_LOG;
            Block planks = soul ? Blocks.CRIMSON_PLANKS : Blocks.OAK_PLANKS;
            Block stairs = soul ? Blocks.CRIMSON_STAIRS : Blocks.OAK_STAIRS;
            Block slab = soul ? Blocks.CRIMSON_SLAB : Blocks.OAK_SLAB;
            Block fence = soul ? Blocks.CRIMSON_FENCE : Blocks.OAK_FENCE;
            Block gate = soul ? Blocks.CRIMSON_FENCE_GATE : Blocks.OAK_FENCE_GATE;
            Block door = soul ? Blocks.CRIMSON_DOOR : Blocks.OAK_DOOR;
            Block trapdoor = soul ? Blocks.CRIMSON_TRAPDOOR : Blocks.OAK_TRAPDOOR;

            for (String name : ModWoodFamilies.logs(family)) {
                registerCustomBlock(name, RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(log));
            }
            for (String name : ModWoodFamilies.leaves(family)) {
                registerCustomBlock(name,
                        properties -> new UntintedParticleLeavesBlock(0.015F,
                                family.equals("demonic") ? ParticleTypes.CRIMSON_SPORE
                                        : soul ? ParticleTypes.SOUL : ParticleTypes.PALE_OAK_LEAVES, Optional.empty(), properties),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
            }
            TreeGrower grower = new TreeGrower(WeightedList.of(ModWoodWorldgen.configuredKey(family)),
                    WeightedList.of(), WeightedList.of(), null);
            registerCustomBlock(family + "_sapling", properties -> new SaplingBlock(grower, properties),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));
            registerMaterialBlock(family + "_planks", BlockBehaviour.Properties.ofFullCopy(planks));
            registerCustomBlockLazy(family + "_stairs",
                    properties -> new StairBlock(MATERIAL_BLOCKS.get(family + "_planks").get().defaultBlockState(), properties),
                    () -> BlockBehaviour.Properties.ofFullCopy(stairs));
            registerCustomBlock(family + "_slab", SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(slab));
            registerCustomBlock(family + "_fence", FenceBlock::new, BlockBehaviour.Properties.ofFullCopy(fence));
            registerCustomBlock(family + "_fence_gate", properties -> new FenceGateBlock(woodType, properties),
                    BlockBehaviour.Properties.ofFullCopy(gate));
            registerCustomBlock(family + "_door", properties -> new DoorBlock(blockSet, properties),
                    BlockBehaviour.Properties.ofFullCopy(door));
            registerCustomBlock(family + "_trapdoor", properties -> new TrapDoorBlock(blockSet, properties),
                    BlockBehaviour.Properties.ofFullCopy(trapdoor));
            registerMaterialBlock(family + "_bookshelf", BlockBehaviour.Properties.ofFullCopy(planks));
        }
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

        registerWoodFamilies();

        registerCustomBlock("teleport_pad", TeleportPadBlock::new,
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.COLOR_PURPLE)
                        .strength(4.0F, 12.0F)
                        .sound(BlockSoundSets.METAL)
                        .requiresCorrectToolForDrops()
                        .noOcclusion()
                        .lightLevel(state -> 7));
    }

    // --------------------------------------------------
    // BLOCK LOOKUPS
    // --------------------------------------------------

    public static DeferredBlock<Block> getMaterialBlock(String name) {
        return MATERIAL_BLOCKS.get(name);
    }

    // --------------------------------------------------
    // SUSPICIOUS BLOCKS (archaeology)
    // --------------------------------------------------

    private static BlockBehaviour.Properties suspicious() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.SAND)
                .instrument(NoteBlockInstrument.SNARE)
                .strength(0.25F)
                .sound(BlockSoundSets.SUSPICIOUS_SAND)
                .pushReaction(PushReaction.POPPED);
    }

    public static final DeferredBlock<Block> SUSPICIOUS_CLAY = registerCustomBlock(
            "suspicious_clay",
            properties -> new ModBrushableBlock(Blocks.CLAY,
                    SoundEvents.BRUSH_SAND, SoundEvents.BRUSH_SAND_COMPLETED, properties),
            suspicious());

    public static final DeferredBlock<Block> SUSPICIOUS_SOUL_SAND = registerCustomBlock(
            "suspicious_soul_sand",
            properties -> new ModBrushableBlock(Blocks.SOUL_SAND,
                    SoundEvents.BRUSH_SAND, SoundEvents.BRUSH_SAND_COMPLETED, properties),
            suspicious());

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Abracadabra.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ModBrushableBlockEntity>> BRUSHABLE_BLOCK =
            BLOCK_ENTITIES.register("brushable_block", () -> new BlockEntityType<>(
                    ModBrushableBlockEntity::new, SUSPICIOUS_CLAY.get(), SUSPICIOUS_SOUL_SAND.get()));

    /** A Botany Pots style pot that grows crops, saplings, cactus, sugar cane and more. */
    public static final DeferredBlock<Block> PLANT_POT = BLOCKS.registerBlock("plant_pot", PlantPotBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.25F)
                    .sound(BlockSoundSets.DECORATED_POT).noOcclusion());
    public static final DeferredItem<BlockItem> PLANT_POT_ITEM = ModItems.ITEMS.registerSimpleBlockItem("plant_pot", PLANT_POT);
    /** Plant pot growth upgrades, up to four of one kind; see PlantPotBlockEntity.growthBonus. */
    public static final DeferredItem<Item> GROWTH_UPGRADE = ModItems.ITEMS.registerSimpleItem("upgrade_growth");
    public static final DeferredItem<Item> ALLTHEMODIUM_GROWTH_UPGRADE = ModItems.ITEMS.registerSimpleItem("upgrade_growth_allthemodium");
    public static final DeferredItem<Item> VIBRANIUM_GROWTH_UPGRADE = ModItems.ITEMS.registerSimpleItem("upgrade_growth_vibranium");
    public static final DeferredItem<Item> UNOBTAINIUM_GROWTH_UPGRADE = ModItems.ITEMS.registerSimpleItem("upgrade_growth_unobtainium");
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PlantPotBlockEntity>> PLANT_POT_ENTITY =
            BLOCK_ENTITIES.register("plant_pot", () -> new BlockEntityType<>(PlantPotBlockEntity::new, PLANT_POT.get()));

    public static DeferredItem<BlockItem> getMaterialBlockItem(String name) {
        return MATERIAL_BLOCK_ITEMS.get(name);
    }
}
