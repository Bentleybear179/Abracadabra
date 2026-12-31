
package net.bentleybear.abracadabra.data.tags;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import net.bentleybear.abracadabra.furnace.FurnaceTier;
import net.bentleybear.abracadabra.furnace.Furnaces;
import net.bentleybear.abracadabra.machine.MachineType;
import net.bentleybear.abracadabra.machine.Machines;
import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModCrystals;
import net.bentleybear.abracadabra.registry.ModCompressedBlocks;
import net.bentleybear.abracadabra.registry.ModTweaks;
import net.bentleybear.abracadabra.registry.ModWoodFamilies;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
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
        super(output, lookupProvider);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {

        addCompressedTags();
        addCommonTags();
        ModTweaks.BLOCKS.forEach(block -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(block.get())));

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

                tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(block));

                switch (material.toolRequirement()) {

                    case STONE ->
                            tag(BlockTags.NEEDS_STONE_TOOL).add(key(block));

                    case IRON ->
                            tag(BlockTags.NEEDS_IRON_TOOL).add(key(block));

                    case DIAMOND ->
                            tag(BlockTags.NEEDS_DIAMOND_TOOL).add(key(block));

                    case NONE -> {
                    }
                }
            }
        }

        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(ModBlocks.getMaterialBlock("teleport_pad").get()));
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(ModAbilities.UPGRADE_STATION.get()));
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(ModBlocks.PLANT_POT.get()));
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(net.bentleybear.abracadabra.casting.Casting.SEARED_STEEL_BRICKS.get())).add(key(net.bentleybear.abracadabra.casting.Casting.SPOUT.get()));
        for (Block block : net.bentleybear.abracadabra.casting.Casting.blocks()) tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(block));
        ModCrystals.ITEMS.forEach(item -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(item.get().getBlock())));
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(net.bentleybear.abracadabra.spawner.Spawners.BLOCK.get()));
        for (MachineType type : MachineType.values()) tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(Machines.block(type)));
        for (FurnaceTier tier : FurnaceTier.values()) tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(Furnaces.block(tier)));

        // The manually registered ores and decorative blocks are outside Materials.ALL.
        ModBlocks.MATERIAL_BLOCKS.forEach((name, entry) -> {
            Block block = entry.get();
            if (name.contains("allthemodium") || name.contains("vibranium") || name.contains("unobtainium")
                    || name.contains("ancient_stone") || name.equals("piglich_heart_block")) {
                tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(block));
            }
            if (name.endsWith("_ore") && (name.contains("allthemodium") || name.contains("vibranium") || name.contains("unobtainium"))) {
                tag(BlockTags.NEEDS_DIAMOND_TOOL).add(key(block));
            }
            if (name.endsWith("_wall")) {
                tag(BlockTags.WALLS).add(key(block));
            }
            if (name.equals("ancient_dirt") || name.equals("ancient_grass") || name.equals("ancient_podzol")) {
                tag(BlockTags.MINEABLE_WITH_SHOVEL).add(key(block));
            }
        });
        for (String family : ModWoodFamilies.FAMILIES) {
            ModWoodFamilies.vanillaTags(family).forEach((name, blocks) -> {
                var key = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("minecraft", name));
                for (String blockName : blocks) tag(key).add(key(ModBlocks.getMaterialBlock(blockName).get()));
            });
            var logs = TagKey.create(Registries.BLOCK,
                    Identifier.fromNamespaceAndPath(Abracadabra.MODID, family + "_logs"));
            for (String name : ModWoodFamilies.logs(family)) tag(logs).add(key(ModBlocks.getMaterialBlock(name).get()));
            for (String name : ModWoodFamilies.blocks(family)) {
                Block block = ModBlocks.getMaterialBlock(name).get();
                if (name.equals(family + "_leaves")) tag(BlockTags.MINEABLE_WITH_HOE).add(key(block));
                else if (!name.endsWith("_sapling")) tag(BlockTags.MINEABLE_WITH_AXE).add(key(block));
            }
            tag(BlockTags.ENCHANTMENT_POWER_PROVIDER).add(key(ModBlocks.getMaterialBlock(family + "_bookshelf").get()));
        }
        for (String name : java.util.List.of("ancient_dirt", "ancient_grass", "ancient_podzol")) {
            Block soil = ModBlocks.getMaterialBlock(name).get();
            tag(BlockTags.DIRT).add(key(soil));
            tag(BlockTags.SUPPORTS_VEGETATION).add(key(soil));
            tag(BlockTags.CANNOT_REPLACE_BELOW_TREE_TRUNK).add(key(soil));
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
                case PICKAXE -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(key(block));
                case AXE -> tag(BlockTags.MINEABLE_WITH_AXE).add(key(block));
                case SHOVEL -> tag(BlockTags.MINEABLE_WITH_SHOVEL).add(key(block));
                case HOE -> tag(BlockTags.MINEABLE_WITH_HOE).add(key(block));
                case NONE -> {
                }
            }
            switch (family.needs()) {
                case STONE -> tag(BlockTags.NEEDS_STONE_TOOL).add(key(block));
                case IRON -> tag(BlockTags.NEEDS_IRON_TOOL).add(key(block));
                case DIAMOND -> tag(BlockTags.NEEDS_DIAMOND_TOOL).add(key(block));
                case NONE -> {
                }
            }
            String base = family.base().getPath();
            if (ModCompressedBlocks.BEACON_BASES.contains(base)) tag(BlockTags.BEACON_BASE_BLOCKS).add(key(block));
            if (ModCompressedBlocks.SOUL_FIRE_BASES.contains(base)) tag(BlockTags.SOUL_FIRE_BASE_BLOCKS).add(key(block));
        }
    }

    /**
     * Common c: block tags: every ore variant in c:ores/<material> and storage blocks in
     * c:storage_blocks/<material>, each also added to c:ores or c:storage_blocks, so the Ore
     * Scanner, Ore X-ray, vein mining and other mods recognise them.
     */
    private void addCommonTags() {
        for (MaterialDefinition material : Materials.ITEM_MATERIALS) {
            if (material.vanilla()) continue;
            String id = material.id();
            for (String prefix : List.of("", "deepslate_", "nether_", "end_", "other_")) {
                addCommon("ores", id, prefix + id + "_ore");
            }
            addCommon("storage_blocks", id, id + "_block");
            addCommon("storage_blocks", "raw_" + id, "raw_" + id + "_block");
        }
        // Only registered with Applied Energistics 2.
        for (String name : ModBlocks.CERTUS_ORES) {
            ResourceKey<Block> ore = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Abracadabra.MODID, name));
            TagKey<Block> ores = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/certus_quartz"));
            tag(ores).addOptional(ore);
            tag(BlockTags.MINEABLE_WITH_PICKAXE).addOptional(ore);
            tag(BlockTags.NEEDS_STONE_TOOL).addOptional(ore);
            tag(TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"))).addTag(ores);
        }
    }

    private void addCommon(String group, String material, String blockName) {
        DeferredBlock<Block> block = ModBlocks.getMaterialBlock(blockName);
        if (block == null) return;
        TagKey<Block> key = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", group + "/" + material));
        tag(key).add(key(block.get()));
        tag(TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", group))).addTag(key);
    }

    private static ResourceKey<Block> key(Block value) {
        return BuiltInRegistries.BLOCK.getResourceKey(value).orElseThrow();
    }

    private static List<ResourceKey<Block>> keys(Block... values) {
        return java.util.Arrays.stream(values).map(ModBlockTagsProvider::key).toList();
    }
}
