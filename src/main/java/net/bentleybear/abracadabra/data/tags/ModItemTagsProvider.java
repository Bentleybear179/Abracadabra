
package net.bentleybear.abracadabra.data.tags;

import java.util.concurrent.CompletableFuture;

import net.bentleybear.abracadabra.registry.ModItems;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModWoodFamilies;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.data.PackOutput;

import net.neoforged.neoforge.common.data.ItemTagsProvider;

public class ModItemTagsProvider extends ItemTagsProvider {

    public ModItemTagsProvider(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider
    ) {
        super(output, lookupProvider, "abracadabra");
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {

        // All nine ore hammers.
        tag(ModItemTags.ORE_HAMMERS)
                .add(
                        ModItems.NETHERITE_ORE_HAMMER.get(),
                        ModItems.DIAMOND_ORE_HAMMER.get(),
                        ModItems.EMERALD_ORE_HAMMER.get(),
                        ModItems.GOLD_ORE_HAMMER.get(),
                        ModItems.IRON_ORE_HAMMER.get(),
                        ModItems.COPPER_ORE_HAMMER.get(),
                        ModItems.ALLTHEMODIUM_ORE_HAMMER.get(),
                        ModItems.VIBRANIUM_ORE_HAMMER.get(),
                        ModItems.UNOBTAINIUM_ORE_HAMMER.get()
                );

        // Six standard ore hammers.
        tag(ModItemTags.STANDARD_ORE_HAMMERS)
                .add(
                        ModItems.NETHERITE_ORE_HAMMER.get(),
                        ModItems.DIAMOND_ORE_HAMMER.get(),
                        ModItems.EMERALD_ORE_HAMMER.get(),
                        ModItems.GOLD_ORE_HAMMER.get(),
                        ModItems.IRON_ORE_HAMMER.get(),
                        ModItems.COPPER_ORE_HAMMER.get()
                );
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
            // The three original extra dust tags already live in main resources.
            if (group == null || name.equals("coal_dust") || name.equals("quartz_dust")
                    || name.equals("ender_pearl_dust")) return;
            TagKey<Item> key = TagKey.create(Registries.ITEM,
                    Identifier.fromNamespaceAndPath("c", group + "/" + material));
            tag(key).add(entry.get());
        });
        for (String family : ModWoodFamilies.FAMILIES) {
            ModWoodFamilies.vanillaTags(family).forEach((name, blocks) -> {
                var key = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("minecraft", name));
                for (String blockName : blocks) tag(key).add(ModBlocks.getMaterialBlockItem(blockName).get());
            });
            var logs = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("abracadabra", family + "_logs"));
            for (String name : ModWoodFamilies.logs(family)) tag(logs).add(ModBlocks.getMaterialBlockItem(name).get());
            if (family.equals("soul")) {
                var nonFlammable = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("minecraft", "non_flammable_wood"));
                for (String name : ModWoodFamilies.blocks(family)) {
                    if (!ModWoodFamilies.leaves(family).contains(name) && !name.endsWith("_sapling")) {
                        tag(nonFlammable).add(ModBlocks.getMaterialBlockItem(name).get());
                    }
                }
            }
        }
    }
}
