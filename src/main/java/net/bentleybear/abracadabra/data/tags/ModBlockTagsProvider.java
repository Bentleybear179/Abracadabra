
package net.bentleybear.abracadabra.data.tags;

import java.util.concurrent.CompletableFuture;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;
import net.bentleybear.abracadabra.registry.ModBlocks;

import net.minecraft.core.HolderLookup;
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
}
