
package net.bentleybear.abracadabra.data.tags;

import java.util.concurrent.CompletableFuture;

import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.core.HolderLookup;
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
    }
}
