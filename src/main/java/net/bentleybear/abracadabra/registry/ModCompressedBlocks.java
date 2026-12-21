package net.bentleybear.abracadabra.registry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.bentleybear.abracadabra.item.CompressedBlockItem;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * Compressed blocks, from AllTheCompressed: nine levels of each base block,
 * named {@code <base>_1x} to {@code <base>_9x}. Each level is nine of the one
 * below (so a 9x block holds 387,420,489 base blocks) and copies the base
 * block's properties. Models add a darker overlay per level.
 *
 * Recipes, loot tables and mining tags come from the data generators
 * (ModRecipeProvider, ModBlockLootTableProvider, ModBlockTagsProvider).
 */
public final class ModCompressedBlocks {

    private ModCompressedBlocks() {
    }

    public static final int LEVELS = 9;

    public enum Tool { PICKAXE, AXE, SHOVEL, HOE, NONE }

    public enum Needs { NONE, STONE, IRON, DIAMOND }

    public record Family(Identifier base, Tool tool, Needs needs) {
        public String name(int level) {
            return base.getPath() + "_" + level + "x";
        }
    }

    /** One compressed block. {@code previous} is the block nine of which make this one. */
    public record Compressed(Family family, int level, DeferredBlock<Block> block, Identifier previous) {
    }

    public static final List<Family> FAMILIES = new ArrayList<>();

    /** Every compressed block by name, in registration order (used by the creative tab). */
    public static final Map<String, Compressed> ALL = new LinkedHashMap<>();

    /** Compressed blocks that also work as beacon bases or soul fire bases, like their base block. */
    public static final Set<String> BEACON_BASES = Set.of("allthemodium_block", "diamond_block", "emerald_block",
            "gold_block", "iron_block", "netherite_block", "unobtainium_block", "vibranium_block");
    public static final Set<String> SOUL_FIRE_BASES = Set.of("ancient_log_0", "soul_sand", "soul_soil");

    private static void add(Tool tool, Needs needs, String... bases) {
        for (String base : bases) {
            FAMILIES.add(new Family(Identifier.parse(base), tool, needs));
        }
    }

    private static void families() {
        // Ids without a namespace are vanilla blocks.
        add(Tool.AXE, Needs.NONE,
                "acacia_log", "acacia_planks", "abracadabra:ancient_log_0", "birch_log", "birch_planks",
                "cherry_log", "cherry_planks", "dark_oak_log", "dark_oak_planks", "jungle_log",
                "jungle_planks", "mangrove_log", "mangrove_planks", "melon", "oak_log", "oak_planks",
                "pumpkin", "spruce_log", "spruce_planks");
        add(Tool.PICKAXE, Needs.NONE,
                "abracadabra:allthemodium_block", "amethyst_block", "abracadabra:ancient_stone", "andesite",
                "basalt", "black_concrete", "blackstone", "blue_concrete", "blue_ice", "bone_block",
                "abracadabra:brass_block", "bricks", "abracadabra:bronze_block", "brown_concrete",
                "calcite", "coal_block", "cobbled_deepslate", "cobblestone", "abracadabra:constantan_block",
                "cyan_concrete", "deepslate", "diorite", "dripstone_block", "abracadabra:electrum_block",
                "end_stone", "abracadabra:enderium_block", "granite", "gray_concrete", "green_concrete",
                "abracadabra:invar_block", "light_blue_concrete", "light_gray_concrete", "lime_concrete",
                "abracadabra:lumium_block", "magenta_concrete", "magma_block", "netherrack",
                "orange_concrete", "packed_mud", "abracadabra:piglich_heart_block", "pink_concrete",
                "purple_concrete", "quartz_block", "abracadabra:raw_allthemodium_block",
                "abracadabra:raw_unobtainium_block", "abracadabra:raw_vibranium_block", "red_concrete",
                "redstone_block", "abracadabra:signalum_block", "smooth_stone", "abracadabra:steel_block",
                "stone", "terracotta", "tuff", "abracadabra:unobtainium_allthemodium_block",
                "abracadabra:unobtainium_block", "abracadabra:unobtainium_vibranium_block",
                "abracadabra:vibranium_allthemodium_block", "abracadabra:vibranium_block", "white_concrete",
                "yellow_concrete");
        add(Tool.PICKAXE, Needs.STONE,
                "abracadabra:aluminum_block", "copper_block", "iron_block", "lapis_block",
                "abracadabra:lead_block", "abracadabra:peridot_block", "abracadabra:raw_aluminum_block",
                "raw_copper_block", "raw_iron_block", "abracadabra:raw_lead_block",
                "abracadabra:raw_silver_block", "abracadabra:raw_tin_block", "abracadabra:raw_zinc_block",
                "abracadabra:ruby_block", "abracadabra:salt_block", "abracadabra:sapphire_block",
                "abracadabra:silver_block", "abracadabra:tin_block", "abracadabra:zinc_block");
        add(Tool.NONE, Needs.NONE,
                "abracadabra:atm_star_block", "abracadabra:blaze_rod_block",
                "abracadabra:ender_pearl_block", "abracadabra:flint_block", "glass", "glowstone",
                "abracadabra:greg_star_block", "honey_block", "honeycomb_block",
                "abracadabra:nether_star_block");
        add(Tool.PICKAXE, Needs.IRON,
                "abracadabra:cinnabar_block", "diamond_block", "emerald_block",
                "abracadabra:fluorite_block", "gold_block", "abracadabra:nickel_block", "raw_gold_block",
                "abracadabra:raw_nickel_block", "abracadabra:raw_uranium_block", "abracadabra:sulfur_block",
                "abracadabra:uranium_block");
        add(Tool.SHOVEL, Needs.NONE,
                "clay", "dirt", "grass_block", "gravel", "mud", "mycelium", "podzol", "red_sand", "sand",
                "snow_block", "soul_sand", "soul_soil");
        add(Tool.HOE, Needs.NONE,
                "dried_kelp_block", "hay_block", "moss_block", "nether_wart_block", "sponge",
                "warped_wart_block");
        add(Tool.PICKAXE, Needs.DIAMOND,
                "abracadabra:iridium_block", "netherite_block", "obsidian", "abracadabra:osmium_block",
                "abracadabra:platinum_block", "abracadabra:raw_iridium_block",
                "abracadabra:raw_osmium_block", "abracadabra:raw_platinum_block");
    }

    /**
     * Logs, hay, basalt and the like are pillars whose copied properties read the block's axis
     * (logs take their map colour from it), so their compressed versions are pillars too.
     */
    private static Block create(Family family, BlockBehaviour.Properties properties) {
        return BuiltInRegistries.BLOCK.getValue(family.base()) instanceof RotatedPillarBlock
                ? new RotatedPillarBlock(properties)
                : new Block(properties);
    }

    /** Called once from the Abracadabra constructor, after every base block is registered so its properties can be copied. */
    public static void register() {
        families();
        for (Family family : FAMILIES) {
            Identifier previous = family.base();
            for (int level = 1; level <= LEVELS; level++) {
                String name = family.name(level);
                int tier = level;
                DeferredBlock<Block> block = ModBlocks.BLOCKS.registerBlock(name, properties -> create(family, properties),
                        () -> BlockBehaviour.Properties.ofFullCopy(BuiltInRegistries.BLOCK.getValue(family.base())));
                ModItems.ITEMS.registerItem(name, properties ->
                        new CompressedBlockItem(block.get(), properties.useBlockDescriptionPrefix(), tier));
                ALL.put(name, new Compressed(family, level, block, previous));
                previous = block.getId();
            }
        }
    }
}
