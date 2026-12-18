package net.bentleybear.abracadabra.data;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.data.tags.ModBlockTagsProvider;
import net.bentleybear.abracadabra.data.tags.ModItemTagsProvider;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * Registers every data provider with NeoForge's data generator.
 *
 * Without this class, the "data" run configuration starts and exits without
 * writing anything: no block states or models, no loot tables, no recipes,
 * no tags, and no worldgen (placed features and biome modifiers).
 *
 * In 26.1 the event is split in two:
 *   - GatherDataEvent.Client: assets (models, block states, item definitions)
 *   - GatherDataEvent.Server: data (loot, recipes, tags, worldgen registries)
 * Both fire when the run is started with "--all" (as build.gradle does).
 */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class ModDataEvents {

    private ModDataEvents() {}

    // --------------------------------------------------
    // CLIENT DATA (assets)
    // --------------------------------------------------

    @SubscribeEvent
    public static void gatherClientData(GatherDataEvent.Client event) {

        event.createProvider(ModModelProvider::new);
    }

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
    }
}
