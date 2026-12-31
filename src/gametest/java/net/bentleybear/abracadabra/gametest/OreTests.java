package net.bentleybear.abracadabra.gametest;

import static net.bentleybear.abracadabra.gametest.GameTests.add;

import java.util.HashMap;
import java.util.List;

import net.bentleybear.abracadabra.worldgen.OreGeneration;
import net.minecraft.resources.Identifier;
import net.bentleybear.abracadabra.worldgen.OreType;
import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/** The ore generation that JEI shows. The test world has only a flat Overworld, so these make the Nether's generator. */
final class OreTests {

    private OreTests() {
    }

    static void register() {
        add("ore_generation_nether", OreTests::nether);
        add("ore_generation_cave_ores", OreTests::caves);
    }

    private static List<OreGeneration> pages(GameTestHelper helper, String item) {
        Item ore = BuiltInRegistries.ITEM.stream().filter(it -> BuiltInRegistries.ITEM.getKey(it).toString().equals(item)).findFirst().orElseThrow();
        ServerLevel level = helper.getLevel();
        var registries = level.registryAccess();
        var generator = new NoiseBasedChunkGenerator(
                MultiNoiseBiomeSource.createFromPreset(registries.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                        .getOrThrow(MultiNoiseBiomeSourceParameterLists.NETHER)),
                registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.NETHER));
        LevelHeightAccessor heights = LevelHeightAccessor.create(0, 256);
        RandomState random = RandomState.createForGenerator(registries.lookupOrThrow(Registries.NOISE), 1, generator, heights);
        return OreGeneration.of(level, Level.NETHER, heights, generator, random, new HashMap<>()).stream().filter(page -> page.ores().contains(ore)).toList();
    }

    private static void nether(GameTestHelper helper) {
        List<OreGeneration> quartz = pages(helper, "minecraft:nether_quartz_ore");
        helper.assertTrue(quartz.size() == 2, "Quartz has a page for basalt deltas and one for the other biomes, not " + quartz.size());
        OreGeneration most = quartz.getFirst();
        OreGeneration deltas = quartz.getLast();
        helper.assertTrue(most.biomes().size() == 4 && most.otherBiomes().equals(deltas.biomes()), "The first page is for the other four biomes");
        helper.assertTrue(deltas.biomes().getFirst().getPath().equals("basalt_deltas"), "The second page is for basalt deltas");
        helper.assertTrue(deltas.blocksPerChunk() > most.blocksPerChunk() * 1.3, "Basalt deltas have more quartz");
        helper.assertTrue(most.drops().equals(List.of(Items.QUARTZ)), "It drops quartz, not " + most.drops());
        helper.assertTrue(most.veinSize() > 13 && most.veinSize() < 17, "A vein is about 15 blocks, not " + most.veinSize());
        for (int y = 0; y < most.blocks().length; y++) {
            helper.assertTrue(y + most.minY() < 140 || most.blocks()[y] == 0, "There is no quartz above the Nether's roof");
        }
        List<OreType> types = OreType.of(quartz);
        helper.assertTrue(types.size() == 1 && types.getFirst().name().equals("quartz") && types.getFirst().places().equals(quartz), "Both are of one kind: " + types);
        for (String ore : List.of("tin_ore", "deepslate_tin_ore", "nether_tin_ore", "end_tin_ore", "other_tin_ore")) {
            String name = OreType.name(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Abracadabra.MODID, ore)));
            helper.assertTrue(name.equals("tin"), ore + " is taken for " + name);
        }
        OreGeneration tin = pages(helper, "abracadabra:nether_tin_ore").getFirst();
        helper.assertTrue(tin.ores().size() == 1, "Only the netherrack ore is in the Nether");
        // As if quartz were tin too, to have a kind with two ores.
        List<OreType> both = List.of(new OreType("gold", pages(helper, "minecraft:nether_gold_ore")), new OreType("tin", List.of(most, tin)));
        helper.assertTrue(OreType.placesFor(both, tin.ores().getFirst()).equals(List.of(tin, most)), "The ore that is looked up is first");
        helper.assertTrue(OreType.placesFor(both, Items.QUARTZ).equals(List.of(most, tin)), "What an ore drops has its pages too");
        helper.assertTrue(OreType.placesFor(both, Items.STICK).isEmpty(), "Sticks don't generate");
        helper.assertTrue(!tin.caves(), "Tin is in solid rock");
        helper.succeed();
    }

    private static void caves(GameTestHelper helper) {
        List<OreGeneration> vibranium = pages(helper, "abracadabra:vibranium_ore");
        helper.assertTrue(vibranium.size() == 1 && vibranium.getFirst().caves(), "Vibranium is at cave ceilings");
        helper.succeed();
    }
}
