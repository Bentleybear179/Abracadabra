package net.bentleybear.abracadabra.data;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.data.tags.ModBlockTagsProvider;
import net.bentleybear.abracadabra.data.tags.ModItemTagsProvider;
import net.bentleybear.abracadabra.data.worldgen.ModBiomeModifierProvider;
import net.bentleybear.abracadabra.data.worldgen.ModConfiguredFeatureProvider;
import net.bentleybear.abracadabra.data.worldgen.ModOtherBiomeProvider;
import net.bentleybear.abracadabra.data.worldgen.ModPlacedFeatureProvider;

import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Registers Abracadabra's generated data. Since 26.4, worldgen, loot tables and recipes
 * are datapack registry entries gathered in one event; tags and the machine recipes are
 * still ordinary data providers. Client model JSON is tracked in src/main/resources/assets.
 */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class ModDataEvents {

    private ModDataEvents() {}

    /** Biomes, features, placed features, biome modifiers, block loot tables and recipes. */
    @SubscribeEvent
    public static void gatherRegistryEntries(GatherDataRegistryEntriesEvent event) {
        event.add(Registries.BIOME, ModOtherBiomeProvider::bootstrap)
                .add(Registries.FEATURE, ModConfiguredFeatureProvider::bootstrap)
                .add(Registries.PLACED_FEATURE, ModPlacedFeatureProvider::bootstrap)
                .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ModBiomeModifierProvider::bootstrap)
                .lootTable(new LootTableProvider.SubProviderEntry(ModBlockLootTableProvider::new, LootContextParamSets.BLOCK))
                .recipe(ModRecipeProvider::new);
    }

    /** Tags, and the Ender IO / Energized Power machine recipes (which only load with those mods). */
    @SubscribeEvent
    public static void gatherServerData(GatherDataEvent.Server event) {
        event.addProvider(ModBlockTagsProvider::new);
        event.addProvider(ModItemTagsProvider::new);
        event.addProvider(ModMachineRecipeProvider::new);
    }
}
