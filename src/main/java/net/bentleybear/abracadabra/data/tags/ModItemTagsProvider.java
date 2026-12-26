
package net.bentleybear.abracadabra.data.tags;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import net.bentleybear.abracadabra.registry.ModItems;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModWoodFamilies;
import net.bentleybear.abracadabra.material.Materials;
import net.bentleybear.abracadabra.material.MaterialDefinition;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.data.PackOutput;

import net.neoforged.neoforge.common.data.ItemTagsProvider;

public class ModItemTagsProvider extends ItemTagsProvider {

    public ModItemTagsProvider(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider
    ) {
        super(output, lookupProvider);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {

        // All nine ore hammers.
        tag(ModItemTags.ORE_HAMMERS)
                .addAll(keys(
                        ModItems.NETHERITE_ORE_HAMMER.get(),
                        ModItems.DIAMOND_ORE_HAMMER.get(),
                        ModItems.EMERALD_ORE_HAMMER.get(),
                        ModItems.GOLD_ORE_HAMMER.get(),
                        ModItems.IRON_ORE_HAMMER.get(),
                        ModItems.COPPER_ORE_HAMMER.get(),
                        ModItems.BRONZE_ORE_HAMMER.get(),
                        ModItems.INVAR_ORE_HAMMER.get(),
                        ModItems.PLATINUM_ORE_HAMMER.get(),
                        ModItems.ALLTHEMODIUM_ORE_HAMMER.get(),
                        ModItems.VIBRANIUM_ORE_HAMMER.get(),
                        ModItems.UNOBTAINIUM_ORE_HAMMER.get()
                ));

        // Six standard ore hammers.
        tag(ModItemTags.STANDARD_ORE_HAMMERS)
                .addAll(keys(
                        ModItems.NETHERITE_ORE_HAMMER.get(),
                        ModItems.DIAMOND_ORE_HAMMER.get(),
                        ModItems.EMERALD_ORE_HAMMER.get(),
                        ModItems.GOLD_ORE_HAMMER.get(),
                        ModItems.IRON_ORE_HAMMER.get(),
                        ModItems.COPPER_ORE_HAMMER.get(),
                        ModItems.BRONZE_ORE_HAMMER.get(),
                        ModItems.INVAR_ORE_HAMMER.get(),
                        ModItems.PLATINUM_ORE_HAMMER.get()
                ));
        // Publish local material parts under common interoperability tags.
        ModItems.MATERIAL_ITEMS.forEach((name, entry) -> {
            String group = null;
            String material = null;
            if (name.startsWith("raw_")) {
                group = "raw_materials";
                material = name.substring(4);
            } else {
                for (String part : java.util.List.of("dust", "ingot", "nugget", "gear", "plate", "rod")) {
                    if (name.endsWith("_" + part)) {
                        group = part + "s";
                        material = name.substring(0, name.length() - part.length() - 1);
                        break;
                    }
                }
            }
            if (group == null && Materials.ALL.stream().anyMatch(m ->
                    !m.vanilla() && m.category() == MaterialDefinition.Category.GEM && m.id().equals(name))) {
                group = "gems";
                material = name;
            }
            // The three original extra dust tags already live in main resources.
            if (group == null || name.equals("coal_dust") || name.equals("quartz_dust")
                    || name.equals("ender_pearl_dust")) return;
            tag(common(group, material)).add(key(entry.get()));
        });
        // Publish ore and storage block items using the standard common tags
        // understood by Minecraft modpacks; no external mod is required.
        for (MaterialDefinition material : Materials.ITEM_MATERIALS) {
            if (material.vanilla()) continue;
            String id = material.id();
            for (String prefix : java.util.List.of("", "deepslate_", "nether_", "end_", "other_")) {
                var ore = ModBlocks.getMaterialBlockItem(prefix + id + "_ore");
                if (ore != null) addCommon("ores", id, ore.get());
            }
            var block = ModBlocks.getMaterialBlockItem(id + "_block");
            if (block != null) addCommon("storage_blocks", id, block.get());
            var rawBlock = ModBlocks.getMaterialBlockItem("raw_" + id + "_block");
            if (rawBlock != null) addCommon("storage_blocks", "raw_" + id, rawBlock.get());
        }
        // Only registered with Applied Energistics 2.
        for (String name : java.util.List.of("certus_quartz_ore", "deepslate_certus_quartz_ore")) {
            tag(common("ores", "certus_quartz")).addOptional(
                    ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("abracadabra", name)));
        }
        for (String family : ModWoodFamilies.FAMILIES) {
            ModWoodFamilies.vanillaTags(family).forEach((name, blocks) -> {
                var key = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("minecraft", name));
                for (String blockName : blocks) tag(key).add(key(ModBlocks.getMaterialBlockItem(blockName).get()));
            });
            var logs = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("abracadabra", family + "_logs"));
            for (String name : ModWoodFamilies.logs(family)) tag(logs).add(key(ModBlocks.getMaterialBlockItem(name).get()));
            if (ModWoodFamilies.nether(family)) {
                var nonFlammable = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("minecraft", "non_flammable_wood"));
                for (String name : ModWoodFamilies.blocks(family)) {
                    if (!ModWoodFamilies.leaves(family).contains(name) && !name.endsWith("_sapling")) {
                        tag(nonFlammable).add(key(ModBlocks.getMaterialBlockItem(name).get()));
                    }
                }
            }
        }
    }
    private void addCommon(String group, String material, Item item) {
        tag(common(group, material)).add(key(item));
    }

    /** The tag c:<group>/<material>, also added to c:<group> so "any ingot" style recipes and mods see it. */
    private TagKey<Item> common(String group, String material) {
        TagKey<Item> key = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", group + "/" + material));
        tag(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", group))).addTag(key);
        return key;
    }

    private static ResourceKey<Item> key(Item value) {
        return BuiltInRegistries.ITEM.getResourceKey(value).orElseThrow();
    }

    private static List<ResourceKey<Item>> keys(Item... values) {
        return java.util.Arrays.stream(values).map(ModItemTagsProvider::key).toList();
    }
}
