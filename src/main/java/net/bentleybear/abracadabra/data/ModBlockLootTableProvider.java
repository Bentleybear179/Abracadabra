
package net.bentleybear.abracadabra.data;

import net.minecraft.tags.ItemTags;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import java.util.Set;

import net.bentleybear.abracadabra.furnace.FurnaceTier;
import net.bentleybear.abracadabra.furnace.Furnaces;
import net.bentleybear.abracadabra.machine.MachineType;
import net.bentleybear.abracadabra.machine.Machines;
import net.bentleybear.abracadabra.block.TeleportPadBlock;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModCrystals;
import net.bentleybear.abracadabra.registry.ModCompressedBlocks;
import net.bentleybear.abracadabra.registry.ModTweaks;
import net.bentleybear.abracadabra.spawner.KeepSpawner;
import net.bentleybear.abracadabra.spawner.Spawners;
import net.bentleybear.abracadabra.registry.ModItems;
import net.bentleybear.abracadabra.registry.ModWoodFamilies;
import net.bentleybear.abracadabra.material.MaterialDefinition;
import net.bentleybear.abracadabra.material.Materials;

import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;

public class ModBlockLootTableProvider extends BlockLootSubProvider {

    public ModBlockLootTableProvider(
            LootTableSubProvider.Context context
    ) {
        super(
                Set.of(),
                FeatureFlags.REGISTRY.allFlags(),
                context
        );
    }

    @Override
    protected void generate() {

        // --------------------------------------------------
        // DYNAMIC MATERIAL BLOCKS
        // --------------------------------------------------

        for (MaterialDefinition material : Materials.ALL) {

            if (material.vanilla()) {
                continue;
            }

            String id = material.id();

            if (material.parts().contains(MaterialDefinition.Part.BLOCK)) {
                dropSelf(
                        ModBlocks.getMaterialBlock(id + "_block").get()
                );
            }

            if (material.parts().contains(MaterialDefinition.Part.RAW_BLOCK)) {
                dropSelf(
                        ModBlocks.getMaterialBlock("raw_" + id + "_block").get()
                );
            }

            Item oreDrop = getOreDropItem(material);

            if (oreDrop == null) {
                continue;
            }

            if (material.parts().contains(MaterialDefinition.Part.STONE_ORE)) {
                addOreDrop(id + "_ore", oreDrop);
            }

            if (material.parts().contains(MaterialDefinition.Part.DEEPSLATE_ORE)) {
                addOreDrop("deepslate_" + id + "_ore", oreDrop);
            }

            if (material.parts().contains(MaterialDefinition.Part.NETHER_ORE)) {
                addOreDrop("nether_" + id + "_ore", oreDrop);
            }

            if (material.parts().contains(MaterialDefinition.Part.END_ORE)) {
                addOreDrop("end_" + id + "_ore", oreDrop);
            }

            if (material.parts().contains(MaterialDefinition.Part.OTHER_ORE)) {
                addOreDrop("other_" + id + "_ore", oreDrop);
            }
        }

        // --------------------------------------------------
        // SPECIAL ORES
        // --------------------------------------------------

        addSpecialOreLootTables();

        // --------------------------------------------------
        // SPECIAL STORAGE, TERRAIN AND DECORATIVE BLOCKS
        // --------------------------------------------------

        addSpecialStorageBlockLootTables();
        addWoodLootTables();
        addCaveVineLootTables();
        // Suspicious blocks drop nothing when broken, like suspicious sand.
        add(ModBlocks.SUSPICIOUS_CLAY.get(), noDrop());
        add(ModBlocks.SUSPICIOUS_SOUL_SAND.get(), noDrop());
        addTeleportPadLootTable();

        ModTweaks.BLOCKS.forEach(block -> dropSelf(block.get()));
        dropSelf(ModAbilities.UPGRADE_STATION.get());
        dropSelf(ModBlocks.PLANT_POT.get());
        net.bentleybear.abracadabra.casting.Casting.blocks().forEach(this::dropSelf);
        dropSelf(net.bentleybear.abracadabra.casting.Casting.SEARED_STEEL_BRICKS.get());
        dropSelf(net.bentleybear.abracadabra.casting.Casting.SPOUT.get());
        // It keeps its mob, and any pickaxe will do. Vanilla's own needs Silk Touch, see loot_table/spawner_silk_touch.
        add(Spawners.BLOCK.get(), LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(Spawners.BLOCK.get()).apply(KeepSpawner.keepSpawner()))));
        dropSelf(ModCrystals.TIME_CRYSTAL_BLOCK.get());
        // Forging a budding block is expensive, so unlike budding amethyst it can be moved with Silk Touch.
        dropWhenSilkTouch(ModCrystals.BUDDING_TIME_CRYSTAL.get());
        for (int i = 0; i < 3; i++) dropWhenSilkTouch(ModCrystals.GROWTH.get(i).get());
        // Four shards with a pickaxe, more with Fortune, and two otherwise, like amethyst.
        add(ModCrystals.GROWTH.getLast().get(), cluster -> createSilkTouchDispatchTable(cluster, LootItem.lootTableItem(ModCrystals.TIME_SHARD.get())
                .apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(4)))
                .apply(ApplyBonusCount.addOreBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE)))
                .when(MatchTool.toolMatches(ItemPredicate.Builder.item().of(items, ItemTags.CLUSTER_MAX_HARVESTABLES)))
                .otherwise(applyExplosionDecay(cluster, LootItem.lootTableItem(ModCrystals.TIME_SHARD.get())
                        .apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(2)))))));
        for (FurnaceTier tier : FurnaceTier.values()) dropSelf(Furnaces.block(tier));
        for (MachineType type : MachineType.values()) {
            Block machine = Machines.block(type);
            // An Experience Holder keeps its experience.
            if (type != MachineType.EXPERIENCE_HOLDER) dropSelf(machine);
            else add(machine, LootTable.lootTable().withPool(applyExplosionCondition(machine, LootPool.lootPool()
                    .setRolls(ContextIntProviders.exactly(1))
                    .add(LootItem.lootTableItem(machine).apply(CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
                            .include(Machines.STORED_EXPERIENCE.get()))))));
        }
        ModCompressedBlocks.ALL.values().forEach(compressed -> dropSelf(compressed.block().get()));
    }

    private void addTeleportPadLootTable() {
        Block pad = ModBlocks.getMaterialBlock("teleport_pad").get();
        // Only the outgoing pad drops; the return pad it creates is free.
        add(pad, LootTable.lootTable().withPool(applyExplosionCondition(pad,
                LootPool.lootPool()
                        .setRolls(ContextIntProviders.exactly(1))
                        .add(LootItem.lootTableItem(pad))
                        .when(MatchBlock.blockMatches(this.blocks, pad, StatePropertiesPredicate.Builder.properties()
                                .hasProperty(TeleportPadBlock.RETURN_PAD, false))))));
    }

    // --------------------------------------------------
    // MATERIAL ORE DROP ITEM
    // --------------------------------------------------

    private Item getOreDropItem(MaterialDefinition material) {

        String itemName;

        switch (material.category()) {

            case METAL:
                itemName = "raw_" + material.id();
                break;

            case GEM:
                itemName = material.id();
                break;

            case MINERAL:
                itemName = material.id() + "_dust";
                break;

            default:
                return null;
        }

        var item = ModItems.getMaterialItem(itemName);

        return item == null ? null : item.get();
    }

    // --------------------------------------------------
    // STANDARD MATERIAL ORE LOOT TABLES
    // --------------------------------------------------

    private void addOreDrop(String blockName, Item dropItem) {

        var deferredBlock = ModBlocks.getMaterialBlock(blockName);

        if (deferredBlock == null) {
            return;
        }

        Block block = deferredBlock.get();

        add(block, ore -> createOreDrop(ore, dropItem));
    }

    // --------------------------------------------------
    // SPECIAL ORE LOOT TABLES
    // --------------------------------------------------

    private void addSpecialOreLootTables() {

        // Allthemodium

        addSpecialOreDrop(
                "allthemodium_ore",
                "raw_allthemodium"
        );

        addSpecialOreDrop(
                "deepslate_allthemodium_ore",
                "raw_allthemodium"
        );

        addSpecialOreDrop(
                "other_allthemodium_ore",
                "raw_allthemodium"
        );

        // Vibranium

        addSpecialOreDrop(
                "vibranium_ore",
                "raw_vibranium"
        );

        addSpecialOreDrop(
                "other_vibranium_ore",
                "raw_vibranium"
        );

        // Unobtainium

        addSpecialOreDrop(
                "unobtainium_ore",
                "raw_unobtainium"
        );
    }

    private void addSpecialOreDrop(
            String blockName,
            String itemName
    ) {

        var deferredBlock = ModBlocks.getMaterialBlock(blockName);
        var deferredItem = ModItems.getMaterialItem(itemName);

        if (deferredBlock == null) {
            throw new IllegalStateException(
                    "Missing special ore block: " + blockName
            );
        }

        if (deferredItem == null) {
            throw new IllegalStateException(
                    "Missing special ore drop item: " + itemName
            );
        }

        add(
                deferredBlock.get(),
                ore -> createOreDrop(ore, deferredItem.get())
        );
    }

    // --------------------------------------------------
    // SPECIAL STORAGE BLOCKS
    // --------------------------------------------------

    private void addSpecialStorageBlockLootTables() {

        // Raw material storage blocks

        dropSelf(ModBlocks.getMaterialBlock("raw_allthemodium_block").get());
        dropSelf(ModBlocks.getMaterialBlock("raw_vibranium_block").get());
        dropSelf(ModBlocks.getMaterialBlock("raw_unobtainium_block").get());

        // Material storage blocks

        dropSelf(ModBlocks.getMaterialBlock("allthemodium_block").get());
        dropSelf(ModBlocks.getMaterialBlock("vibranium_block").get());
        dropSelf(ModBlocks.getMaterialBlock("unobtainium_block").get());

        // Combined material storage blocks

        dropSelf(ModBlocks.getMaterialBlock("unobtainium_allthemodium_block").get());
        dropSelf(ModBlocks.getMaterialBlock("unobtainium_vibranium_block").get());
        dropSelf(ModBlocks.getMaterialBlock("vibranium_allthemodium_block").get());

        // Piglich Heart

        dropSelf(ModBlocks.getMaterialBlock("piglich_heart_block").get());

        // Ancient terrain

        dropSelf(ModBlocks.getMaterialBlock("ancient_dirt").get());
        dropSelf(ModBlocks.getMaterialBlock("ancient_grass").get());
        dropSelf(ModBlocks.getMaterialBlock("ancient_podzol").get());

        // Ancient vegetation

        dropSelf(ModBlocks.getMaterialBlock("ancient_fern").get());
        dropSelf(ModBlocks.getMaterialBlock("ancient_herb").get());
        dropSelf(ModBlocks.getMaterialBlock("soul_herb").get());
        dropSelf(ModBlocks.getMaterialBlock("demonic_herb").get());

        // Ancient stone blocks

        dropSelf(ModBlocks.getMaterialBlock("ancient_stone").get());
        dropSelf(ModBlocks.getMaterialBlock("smooth_ancient_stone").get());
        dropSelf(ModBlocks.getMaterialBlock("mossy_ancient_stone").get());

        dropSelf(ModBlocks.getMaterialBlock("ancient_stone_bricks").get());
        dropSelf(ModBlocks.getMaterialBlock("chiseled_ancient_stone_bricks").get());
        dropSelf(ModBlocks.getMaterialBlock("cracked_ancient_stone_bricks").get());
        dropSelf(ModBlocks.getMaterialBlock("polished_ancient_stone").get());

        // Ancient stone walls

        dropSelf(ModBlocks.getMaterialBlock("ancient_stone_wall").get());
        dropSelf(ModBlocks.getMaterialBlock("smooth_ancient_stone_wall").get());
        dropSelf(ModBlocks.getMaterialBlock("mossy_ancient_stone_wall").get());

        dropSelf(ModBlocks.getMaterialBlock("ancient_stone_brick_wall").get());
        dropSelf(ModBlocks.getMaterialBlock("chiseled_ancient_stone_brick_wall").get());
        dropSelf(ModBlocks.getMaterialBlock("cracked_ancient_stone_brick_wall").get());
        dropSelf(ModBlocks.getMaterialBlock("polished_ancient_stone_wall").get());

        // Ancient stone stairs

        dropSelf(ModBlocks.getMaterialBlock("ancient_stone_stairs").get());
        dropSelf(ModBlocks.getMaterialBlock("smooth_ancient_stone_stairs").get());
        dropSelf(ModBlocks.getMaterialBlock("mossy_ancient_stone_stairs").get());

        dropSelf(ModBlocks.getMaterialBlock("ancient_stone_brick_stairs").get());
        dropSelf(ModBlocks.getMaterialBlock("chiseled_ancient_stone_brick_stairs").get());
        dropSelf(ModBlocks.getMaterialBlock("cracked_ancient_stone_brick_stairs").get());
        dropSelf(ModBlocks.getMaterialBlock("polished_ancient_stone_stairs").get());

        // Ancient stone slabs

        add(
                ModBlocks.getMaterialBlock("ancient_stone_slab").get(),
                this::createSlabItemTable
        );

        add(
                ModBlocks.getMaterialBlock("smooth_ancient_stone_slab").get(),
                this::createSlabItemTable
        );

        add(
                ModBlocks.getMaterialBlock("mossy_ancient_stone_slab").get(),
                this::createSlabItemTable
        );

        add(
                ModBlocks.getMaterialBlock("ancient_stone_brick_slab").get(),
                this::createSlabItemTable
        );

        add(
                ModBlocks.getMaterialBlock("chiseled_ancient_stone_brick_slab").get(),
                this::createSlabItemTable
        );

        add(
                ModBlocks.getMaterialBlock("cracked_ancient_stone_brick_slab").get(),
                this::createSlabItemTable
        );

        add(
                ModBlocks.getMaterialBlock("polished_ancient_stone_slab").get(),
                this::createSlabItemTable
        );
    }
    /** Cave vines drop soul berries only while they carry them. */
    private void addCaveVineLootTables() {
        for (var vine : java.util.List.of(ModBlocks.ANCIENT_CAVE_VINES, ModBlocks.ANCIENT_CAVE_VINES_PLANT)) {
            Block block = vine.get();
            add(block, LootTable.lootTable().withPool(LootPool.lootPool()
                    .add(LootItem.lootTableItem(ModItems.SOUL_BERRIES.get()))
                    .when(MatchBlock.blockMatches(this.blocks, block, StatePropertiesPredicate.Builder.properties()
                            .hasProperty(BlockStateProperties.BERRIES, true)))));
        }
    }
    private void addWoodLootTables() {
        for (String family : ModWoodFamilies.FAMILIES) {
            Block sapling = ModBlocks.getMaterialBlock(family + "_sapling").get();
            for (String name : ModWoodFamilies.blocks(family)) {
                Block block = ModBlocks.getMaterialBlock(name).get();
                if (name.equals(family + "_leaves")) {
                    add(block, leaves -> createLeavesDrops(leaves, sapling, NORMAL_LEAVES_SAPLING_CHANCES));
                } else if (name.equals(family + "_door")) {
                    add(block, this::createDoorTable);
                } else if (name.equals(family + "_slab")) {
                    add(block, this::createSlabItemTable);
                } else {
                    dropSelf(block);
                }
            }
        }
    }

    // --------------------------------------------------
    // ALL REGISTERED BLOCKS
    // --------------------------------------------------

    @Override
    protected Iterable<Block> getKnownBlocks() {

        return ModBlocks.BLOCKS.getEntries()
                .stream()
                .filter(entry -> !ModBlocks.CERTUS_ORES.contains(entry.getId().getPath()))
                .map(entry -> (Block) entry.value())
                .toList();
    }
}
