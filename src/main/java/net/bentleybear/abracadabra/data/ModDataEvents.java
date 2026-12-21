package net.bentleybear.abracadabra.data;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.data.tags.ModBlockTagsProvider;
import net.bentleybear.abracadabra.data.tags.ModItemTagsProvider;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * Registers server-side data providers with NeoForge's data generator.
 * The model JSON is committed independently so a fresh checkout is renderable.
 */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class ModDataEvents {

    private ModDataEvents() {}

    // Client model JSON is tracked in src/main/resources/assets and regenerated
    // with tools/generate_models.py. This keeps fresh clones renderable without
    // an additional client run and avoids the old cube-only model provider.

    // --------------------------------------------------
    // SERVER DATA (data pack)
    // --------------------------------------------------

    @SubscribeEvent
    public static void gatherServerData(GatherDataEvent.Server event) {

        // Biomes (lookup stubs), configured features, placed features and
        // biome modifiers. See ModDataGenerators.BUILDER.
        event.createDatapackRegistryObjects(ModDataGenerators.BUILDER);

        // Block loot tables.
        event.createProvider(ModLootProvider::create);

        // Tags.
        event.createProvider(ModBlockTagsProvider::new);
        event.createProvider(ModItemTagsProvider::new);

        // Recipes (and their advancements).
        event.createProvider(ModRecipeProvider.Runner::new);

        // Recipes for Ender IO and Energized Power machines (only load with those mods).
        event.createProvider(ModMachineRecipeProvider::new);
    }
}
