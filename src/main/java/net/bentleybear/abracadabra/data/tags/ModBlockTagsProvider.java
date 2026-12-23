
package net.bentleybear.abracadabra.data.tags;

import java.util.concurrent.CompletableFuture;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModCompressedBlocks;
import net.bentleybear.abracadabra.registry.ModTweaks;
import net.bentleybear.abracadabra.registry.ModWoodFamilies;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;

import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.registries.DeferredBlock;

public class ModBlockTagsProvider extends BlockTagsProvider {

    public ModBlockTagsProvider(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider
    ) {
        super(output, lookupProvider, Abracadabra.MODID);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {

        addCompressedTags();
        ModTweaks.BLOCKS.forEach(block -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block.get()));

        for (MaterialDefinition material : Materials.ALL) {

            if (material.vanilla()) {
                continue;
            }

            for (MaterialDefinition.Part part : material.parts()) {

                String blockName = getBlockName(material.id(), part);

                if (blockName == null) {
                    continue;
                }

                DeferredBlock<Block> deferredBlock =
                        ModBlocks.getMaterialBlock(blockName);

                if (deferredBlock == null) {
                    continue;
                }

                Block block = deferredBlock.get();

                tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block);

                switch (material.toolRequirement()) {

                    case STONE ->
                            tag(BlockTags.NEEDS_STONE_TOOL).add(block);

                    case IRON ->
                            tag(BlockTags.NEEDS_IRON_TOOL).add(block);

                    case DIAMOND ->
                            tag(BlockTags.NEEDS_DIAMOND_TOOL).add(block);

                    case NONE -> {
                    }
                }
            }
        }

        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ModBlocks.getMaterialBlock("teleport_pad").get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ModAbilities.UPGRADE_STATION.get());

        // The manually registered ores and decorative blocks are outside Materials.ALL.
        ModBlocks.MATERIAL_BLOCKS.forEach((name, entry) -> {
            Block block = entry.get();
            if (name.contains("allthemodium") || name.contains("vibranium") || name.contains("unobtainium")
                    || name.contains("ancient_stone") || name.equals("piglich_heart_block")) {
                tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block);
            }
            if (name.endsWith("_ore") && (name.contains("allthemodium") || name.contains("vibranium") || name.contains("unobtainium"))) {
                tag(BlockTags.NEEDS_DIAMOND_TOOL).add(block);
            }
            if (name.endsWith("_wall")) {
                tag(BlockTags.WALLS).add(block);
            }
            if (name.equals("ancient_dirt") || name.equals("ancient_grass") || name.equals("ancient_podzol")) {
                tag(BlockTags.MINEABLE_WITH_SHOVEL).add(block);
            }
        });
        for (String family : ModWoodFamilies.FAMILIES) {
            ModWoodFamilies.vanillaTags(family).forEach((name, blocks) -> {
                var key = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("minecraft", name));
                for (String blockName : blocks) tag(key).add(ModBlocks.getMaterialBlock(blockName).get());
            });
            var logs = TagKey.create(Registries.BLOCK,
                    Identifier.fromNamespaceAndPath(Abracadabra.MODID, family + "_logs"));
            for (String name : ModWoodFamilies.logs(family)) tag(logs).add(ModBlocks.getMaterialBlock(name).get());
            for (String name : ModWoodFamilies.blocks(family)) {
                Block block = ModBlocks.getMaterialBlock(name).get();
                if (ModWoodFamilies.leaves(family).contains(name)) tag(BlockTags.MINEABLE_WITH_HOE).add(block);
                else if (!name.endsWith("_sapling")) tag(BlockTags.MINEABLE_WITH_AXE).add(block);
            }
            tag(BlockTags.ENCHANTMENT_POWER_PROVIDER).add(ModBlocks.getMaterialBlock(family + "_bookshelf").get());
        }
        for (String name : java.util.List.of("ancient_dirt", "ancient_grass", "ancient_podzol")) {
            Block soil = ModBlocks.getMaterialBlock(name).get();
            tag(BlockTags.DIRT).add(soil);
            tag(BlockTags.SUPPORTS_VEGETATION).add(soil);
            tag(BlockTags.CANNOT_REPLACE_BELOW_TREE_TRUNK).add(soil);
        }
    }

    private static String getBlockName(
            String materialId,
            MaterialDefinition.Part part
    ) {
        return switch (part) {

            case BLOCK -> materialId + "_block";
            case RAW_BLOCK -> "raw_" + materialId + "_block";
            case STONE_ORE -> materialId + "_ore";
            case DEEPSLATE_ORE -> "deepslate_" + materialId + "_ore";
            case NETHER_ORE -> "nether_" + materialId + "_ore";
            case END_ORE -> "end_" + materialId + "_ore";
            case OTHER_ORE -> "other_" + materialId + "_ore";

            default -> null;
        };
    }

    /** Compressed blocks are mined like their base block. */
    private void addCompressedTags() {
        for (ModCompressedBlocks.Compressed compressed : ModCompressedBlocks.ALL.values()) {
            Block block = compressed.block().get();
            ModCompressedBlocks.Family family = compressed.family();
            switch (family.tool()) {
                case PICKAXE -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block);
                case AXE -> tag(BlockTags.MINEABLE_WITH_AXE).add(block);
                case SHOVEL -> tag(BlockTags.MINEABLE_WITH_SHOVEL).add(block);
                case HOE -> tag(BlockTags.MINEABLE_WITH_HOE).add(block);
                case NONE -> {
                }
            }
            switch (family.needs()) {
                case STONE -> tag(BlockTags.NEEDS_STONE_TOOL).add(block);
                case IRON -> tag(BlockTags.NEEDS_IRON_TOOL).add(block);
                case DIAMOND -> tag(BlockTags.NEEDS_DIAMOND_TOOL).add(block);
                case NONE -> {
                }
            }
            String base = family.base().getPath();
            if (ModCompressedBlocks.BEACON_BASES.contains(base)) tag(BlockTags.BEACON_BASE_BLOCKS).add(block);
            if (ModCompressedBlocks.SOUL_FIRE_BASES.contains(base)) tag(BlockTags.SOUL_FIRE_BASE_BLOCKS).add(block);
        }
    }
}
