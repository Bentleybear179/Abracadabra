package net.bentleybear.abracadabra.worldgen;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.AbstractOreFeature;
import net.minecraft.world.level.levelgen.feature.BlockReplacement;
import net.minecraft.world.level.levelgen.feature.ScatteredOreFeature;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.placement.EnvironmentScanPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RandomChancePlacement;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.levelgen.placement.RepeatingPlacement;

import org.jspecify.annotations.Nullable;

/**
 * Where an ore generates in one dimension, for the biomes that all generate it the same way. It is worked out from the
 * settings of the ore features, whichever mod they are from, and from how much of the dimension is rock at each height.
 *
 * @param ores        the ore blocks, for example the stone and the deepslate one
 * @param drops       what the ores drop, other than themselves
 * @param biomes      the biomes it is for, by id
 * @param otherBiomes the other biomes of the dimension, by id
 * @param minY        the height of the first value of {@code blocks}
 * @param blocks      the ore blocks per chunk at each height
 * @param veins       the veins per chunk that are in rock
 * @param veinSize    the ore blocks in a vein that is all in rock
 * @param caves       whether it only generates at the ceiling or the floor of caves. How much of it ends up in rock depends on how uneven
 *                    the cave is, so the numbers only tell the heights apart then
 */
public record OreGeneration(ResourceKey<Level> dimension, List<Item> ores, List<Item> drops, List<Identifier> biomes, List<Identifier> otherBiomes, int minY,
                            float[] blocks, float veins, float veinSize, boolean caves) {

    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
    private static final int HEIGHT_SAMPLES = 60_000;
    private static final int VEIN_SAMPLES = 400;
    /** The terrain is looked at in this many columns, squared, this far apart. */
    private static final int COLUMNS = 8;
    private static final int COLUMN_DISTANCE = 1500;
    /** The same for finding biomes, which is a lot faster. */
    private static final int BIOME_PLACES = 40;
    private static final int BIOME_DISTANCE = 400;
    private static final int CAVE_SMOOTHING = 8;
    private static final int SMOOTHING = 2;
    /** The highest a vein can reach from where it starts. */
    private static final int REACH = 16;

    public float blocksPerChunk() {
        float sum = 0;
        for (float value : blocks) sum += value;
        return sum;
    }

    /** All ores of all dimensions, the vanilla dimensions first. Call it on the server's thread. */
    public static List<OreGeneration> of(MinecraftServer server) {
        List<OreGeneration> all = new ArrayList<>();
        Map<Integer, Vein> veins = new HashMap<>();
        List<ResourceKey<Level>> vanilla = List.of(Level.OVERWORLD, Level.NETHER, Level.END);
        List<ServerLevel> levels = new ArrayList<>();
        server.getAllLevels().forEach(levels::add);
        levels.sort(Comparator.comparingInt((ServerLevel level) -> vanilla.contains(level.dimension()) ? vanilla.indexOf(level.dimension()) : vanilla.size())
                .thenComparing(level -> level.dimension().identifier()));
        for (ServerLevel level : levels) {
            all.addAll(of(level, level.dimension(), level, level.getChunkSource().getGenerator(), level.getChunkSource().randomState(), veins));
        }
        return List.copyOf(all);
    }

    /**
     * The ores of one dimension.
     *
     * @param level any level, for the registries and what the ores drop
     * @param veins the vein sizes that were already worked out
     */
    public static List<OreGeneration> of(ServerLevel level, ResourceKey<Level> dimension, LevelHeightAccessor heights, ChunkGenerator generator,
                                         RandomState state, Map<Integer, Vein> veins) {
        Set<Holder<Biome>> biomes = generator.getBiomeSource().possibleBiomes();
        List<BlockState> rocks = rocks(level, generator);
        // Per ore, the features that make it and the biomes that have exactly those features.
        Map<List<Block>, Map<Set<PlacedFeature>, List<Identifier>>> byOre = new LinkedHashMap<>();
        for (Holder<Biome> biome : biomes.stream().sorted(Comparator.comparing(OreGeneration::id)).toList()) {
            Map<List<Block>, Set<PlacedFeature>> inBiome = new LinkedHashMap<>();
            for (HolderSet<PlacedFeature> step : generator.getBiomeGenerationSettings(biome).features()) {
                for (Holder<PlacedFeature> feature : step) {
                    if (!(feature.value().feature().value() instanceof AbstractOreFeature ore)) continue;
                    List<Block> ores = ores(ore, rocks);
                    if (!ores.isEmpty()) inBiome.computeIfAbsent(ores, key -> new LinkedHashSet<>()).add(feature.value());
                }
            }
            inBiome.forEach((ores, features) ->
                    byOre.computeIfAbsent(ores, key -> new LinkedHashMap<>()).computeIfAbsent(features, key -> new ArrayList<>()).add(id(biome)));
        }
        if (byOre.isEmpty()) return List.of();
        Terrains terrains = new Terrains(heights, generator, state);
        List<OreGeneration> found = new ArrayList<>();
        byOre.forEach((ores, groups) -> groups.forEach((features, in) -> {
            float[] blocks = new float[heights.getHeight()];
            float inRock = 0;
            float size = 0;
            boolean caves = true;
            // Mountains have rock where the rest of the dimension has air, for example.
            Terrain terrain = in.size() * 2 < biomes.size() ? terrains.in(in) : terrains.everywhere;
            for (PlacedFeature feature : features) {
                Placed one = terrain.placed.computeIfAbsent(feature, key -> place(heights, generator, key, terrain, veins));
                for (int i = 0; i < blocks.length; i++) blocks[i] += one.blocks[i];
                inRock += one.veins;
                size += one.veins * one.veinSize;
                caves &= one.caves;
            }
            // Nothing to show where the heights aren't known or have no rock.
            if (inRock <= 0) return;
            List<Item> items = ores.stream().map(Block::asItem).toList();
            found.add(new OreGeneration(dimension, items, drops(level, ores, items), List.copyOf(in),
                    biomes.stream().map(OreGeneration::id).filter(biome -> !in.contains(biome)).sorted().toList(), heights.getMinY(), blocks,
                    inRock, size / inRock, caves));
        }));
        // This mod's and vanilla's ores together, by name. The most widespread comes first.
        found.sort(Comparator.comparing((OreGeneration ore) -> BuiltInRegistries.ITEM.getKey(ore.ores.getFirst()).getPath())
                .thenComparing(ore -> -ore.biomes.size()));
        return found;
    }

    private static Identifier id(Holder<Biome> biome) {
        return biome.unwrapKey().map(ResourceKey::identifier).orElseGet(() -> Identifier.withDefaultNamespace("unknown"));
    }

    /** The ore blocks that a feature can make in the rocks of the dimension. Dirt, granite and such generate the same way but aren't ores. */
    private static List<Block> ores(AbstractOreFeature feature, List<BlockState> rocks) {
        RandomSource random = RandomSource.create(0);
        List<BlockReplacement> targets = feature.targetStates().stream().filter(target -> isOre(target.state())).toList();
        List<BlockReplacement> fitting = targets.stream()
                .filter(target -> rocks.stream().anyMatch(rock -> target.target().test(rock, BlockPos.ZERO, random))).toList();
        // Ores can also be in something that another feature made.
        return (fitting.isEmpty() ? targets : fitting).stream().map(target -> target.state().getBlock()).distinct().toList();
    }

    private static boolean isOre(BlockState state) {
        return state.getBlock().asItem() != Items.AIR
                && (state.is(ORES) || BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().endsWith("_ore"));
    }

    private static List<Item> drops(ServerLevel level, List<Block> ores, List<Item> items) {
        Set<Item> drops = new LinkedHashSet<>();
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        for (Block ore : ores) {
            // Some drops are down to luck.
            for (int i = 0; i < 10; i++) {
                for (ItemStack drop : Block.getDrops(ore.defaultBlockState(), level, BlockPos.ZERO, null, null, tool)) drops.add(drop.getItem());
            }
        }
        items.forEach(drops::remove);
        drops.remove(Items.AIR);
        return List.copyOf(drops);
    }

    // Terrain

    /** What the terrain can be made of. */
    private static List<BlockState> rocks(ServerLevel level, ChunkGenerator generator) {
        Set<Block> blocks = new LinkedHashSet<>();
        if (generator instanceof NoiseBasedChunkGenerator noise) {
            Holder<MaterialRule> rule = noise.generatorSettings().value().materialRule();
            var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            var rules = level.registryAccess().lookupOrThrow(Registries.MATERIAL_RULE);
            Set<Identifier> seen = new HashSet<>();
            List<MaterialRule> open = new ArrayList<>(List.of(rule.value()));
            while (!open.isEmpty()) {
                MaterialRule.DIRECT_CODEC.encodeStart(ops, open.removeLast()).result().ifPresent(json -> strings(json, name -> {
                    Identifier id = Identifier.tryParse(name);
                    if (id == null) return;
                    BuiltInRegistries.BLOCK.getOptional(id).ifPresent(blocks::add);
                    // One rule can name another.
                    if (seen.add(id)) rules.getOptional(id).ifPresent(open::add);
                }));
            }
        } else if (generator instanceof FlatLevelSource flat) {
            for (BlockState layer : flat.settings().getLayers()) if (layer != null) blocks.add(layer.getBlock());
        }
        return blocks.stream().map(Block::defaultBlockState).filter(state -> !state.isAir()).toList();
    }

    private static void strings(JsonElement json, Consumer<String> out) {
        if (json.isJsonObject()) json.getAsJsonObject().asMap().values().forEach(value -> strings(value, out));
        else if (json.isJsonArray()) json.getAsJsonArray().forEach(value -> strings(value, out));
        else if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) out.accept(json.getAsString());
    }

    /**
     * The terrain without the caves that are carved into it later.
     *
     * @param columns whether it is rock, for each height of some columns
     * @param rock    how much of it is rock at each height
     * @param placed  what the features make in it, as far as it was worked out
     */
    private record Terrain(boolean[][] columns, float[] rock, Map<PlacedFeature, Placed> placed) {

        /** Goes up or down from a height in the open to the next rock, like {@link EnvironmentScanPlacement}. Returns -1 if there is none. */
        int scan(int y, int step, int most, RandomSource random) {
            boolean[] column = columns[random.nextInt(columns.length)];
            if (y < 0 || y >= column.length || column[y]) return -1;
            for (int i = 0; i < most; i++) {
                y += step;
                if (y < 0 || y >= column.length) return -1;
                if (column[y]) return y;
            }
            return -1;
        }
    }

    private static final class Terrains {
        private final LevelHeightAccessor heights;
        private final ChunkGenerator generator;
        private final RandomState state;
        private final Map<List<Identifier>, Terrain> byBiomes = new HashMap<>();
        final Terrain everywhere;
        /** The biomes at the places to choose from, underground and at the surface. */
        private @Nullable List<Set<Identifier>> map;

        Terrains(LevelHeightAccessor heights, ChunkGenerator generator, RandomState state) {
            this.heights = heights;
            this.generator = generator;
            this.state = state;
            List<BlockPos> places = new ArrayList<>();
            for (int i = 0; i < COLUMNS * COLUMNS; i++) places.add(place(i, COLUMNS, COLUMN_DISTANCE));
            everywhere = terrain(places);
        }

        private static BlockPos place(int index, int size, int distance) {
            return new BlockPos((index % size - size / 2) * distance + 8, 0, (index / size - size / 2) * distance + 8);
        }

        /** The terrain in only some biomes. If they are too hard to find, it is that of the whole dimension. */
        Terrain in(List<Identifier> biomes) {
            if (map == null) {
                NoiseBiomeResolver resolver = generator.getBiomeSource().createUncachedResolver(state);
                map = new ArrayList<>();
                for (int i = 0; i < BIOME_PLACES * BIOME_PLACES; i++) {
                    BlockPos place = place(i, BIOME_PLACES, BIOME_DISTANCE);
                    int x = QuartPos.fromBlock(place.getX());
                    int z = QuartPos.fromBlock(place.getZ());
                    map.add(Set.copyOf(List.of(id(resolver.getNoiseBiome(x, 0, z)), id(resolver.getNoiseBiome(x, QuartPos.fromBlock(80), z))).stream()
                            .distinct().toList()));
                }
            }
            return byBiomes.computeIfAbsent(biomes, key -> {
                List<BlockPos> places = new ArrayList<>();
                for (int i = 0; i < map.size(); i++) {
                    if (!Collections.disjoint(map.get(i), key)) places.add(place(i, BIOME_PLACES, BIOME_DISTANCE));
                }
                Collections.shuffle(places, new Random(0));
                return places.size() < COLUMNS ? everywhere : terrain(places.subList(0, Math.min(places.size(), COLUMNS * COLUMNS)));
            });
        }

        private Terrain terrain(List<BlockPos> places) {
            boolean[][] columns = new boolean[places.size()][heights.getHeight()];
            float[] rock = new float[heights.getHeight()];
            for (int i = 0; i < columns.length; i++) {
                NoiseColumn column = generator.getBaseColumn(places.get(i).getX(), places.get(i).getZ(), heights, state);
                for (int y = 0; y < rock.length; y++) {
                    BlockState block = column.getBlock(y + heights.getMinY());
                    columns[i][y] = block == NoiseColumn.SOLID || !block.isAir() && block.getFluidState().isEmpty();
                    if (columns[i][y]) rock[y] += 1F / columns.length;
                }
            }
            return new Terrain(columns, rock, new HashMap<>());
        }
    }

    // Features

    private record Placed(float[] blocks, float veins, float veinSize, boolean caves) {}

    /** What a feature makes in a chunk on average. */
    private static Placed place(LevelHeightAccessor heights, ChunkGenerator generator, PlacedFeature placed, Terrain terrain, Map<Integer, Vein> veins) {
        float[] rock = terrain.rock;
        float[] blocks = new float[rock.length];
        AbstractOreFeature feature = (AbstractOreFeature) placed.feature().value();
        RandomSource random = RandomSource.create(42);
        float count = 1;
        HeightProvider height = null;
        EnvironmentScanPlacement scan = null;
        for (PlacementModifier modifier : placed.placement()) {
            switch (modifier) {
                case RarityFilter rarity -> count /= rarity.chance();
                case RandomChancePlacement chance -> count *= chance.chance();
                case RepeatingPlacement repeating -> count *= average(repeating, random);
                case HeightRangePlacement range -> height = range.height();
                case EnvironmentScanPlacement search -> scan = search;
                default -> { }
            }
        }
        if (height == null || feature.size() == 0) return new Placed(blocks, 0, 0, false);

        boolean scattered = feature instanceof ScatteredOreFeature;
        Vein vein = veins.computeIfAbsent(scattered ? -feature.size() : feature.size(), key -> scattered ? Vein.scattered(-key) : Vein.solid(key));
        float[] starts = new float[rock.length];
        VerticalAnchor.Context context = VerticalAnchor.Context.from(generator, heights);
        for (int i = 0; i < HEIGHT_SAMPLES; i++) {
            int y = height.sample(random, context) - heights.getMinY();
            if (scan != null) y = terrain.scan(y, scan.directionOfSearch().getStepY(), scan.maxSteps(), random);
            if (y >= 0 && y < starts.length) starts[y] += count / HEIGHT_SAMPLES;
        }
        starts = smooth(starts, scan == null ? SMOOTHING : CAVE_SMOOTHING);
        float inRock = 0;
        for (int y = 0; y < starts.length; y++) {
            if (starts[y] == 0) continue;
            inRock += starts[y] * (scan == null ? rock[y] : 1);
            for (int offset = -REACH; offset <= REACH; offset++) {
                int at = y + offset;
                if (at >= 0 && at < blocks.length) blocks[at] += starts[y] * vein.layers[offset + REACH] * (scan == null ? rock[at] : 1);
            }
        }
        return new Placed(blocks, inRock, vein.size, scan != null);
    }

    /** Evens out the luck of the samples. There are few columns, so caves need more of it. */
    private static float[] smooth(float[] values, int reach) {
        float[] smooth = new float[values.length];
        for (int i = 0; i < values.length; i++) {
            if (values[i] == 0) continue;
            int from = Math.max(0, i - reach);
            int to = Math.min(values.length - 1, i + reach);
            for (int at = from; at <= to; at++) smooth[at] += values[i] / (to - from + 1);
        }
        return smooth;
    }

    private static float average(RepeatingPlacement repeating, RandomSource random) {
        int samples = 2000;
        float sum = 0;
        // Some counts depend on where the chunk is.
        for (int i = 0; i < samples; i++) sum += repeating.count(random, new BlockPos(random.nextInt(20_000), 0, random.nextInt(20_000)));
        return sum / samples;
    }

    /** An average vein: its blocks, and how many of them are how far above the middle, starting at {@code -REACH}. */
    public record Vein(float size, float[] layers) {

        private static Vein of(Collection<Set<BlockPos>> veins) {
            float[] layers = new float[2 * REACH + 1];
            float size = 0;
            for (Set<BlockPos> vein : veins) {
                for (BlockPos pos : vein) layers[Math.clamp(pos.getY(), -REACH, REACH) + REACH] += 1F / veins.size();
                size += (float) vein.size() / veins.size();
            }
            return new Vein(size, layers);
        }

        /** The same shape as {@link net.minecraft.world.level.levelgen.feature.OreFeature} makes: balls along a line, thickest in the middle. */
        static Vein solid(int size) {
            RandomSource random = RandomSource.create(size);
            List<Set<BlockPos>> veins = new ArrayList<>();
            for (int i = 0; i < VEIN_SAMPLES; i++) {
                Set<BlockPos> vein = new HashSet<>();
                float direction = random.nextFloat() * Mth.PI;
                double x = Math.sin(direction) * size / 8;
                double z = Math.cos(direction) * size / 8;
                int from = random.nextInt(3) - 2;
                int to = random.nextInt(3) - 2;
                for (int ball = 0; ball < size; ball++) {
                    float step = (float) ball / size;
                    double radius = ((Mth.sin(Mth.PI * step) + 1) * random.nextDouble() * size / 16 + 1) / 2;
                    double ballX = Mth.lerp(step, x, -x);
                    double ballY = Mth.lerp(step, (double) from, to);
                    double ballZ = Mth.lerp(step, z, -z);
                    for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(ballX - radius), Mth.floor(ballY - radius), Mth.floor(ballZ - radius),
                            Mth.floor(ballX + radius), Mth.floor(ballY + radius), Mth.floor(ballZ + radius))) {
                        if (Mth.square(pos.getX() + 0.5 - ballX) + Mth.square(pos.getY() + 0.5 - ballY) + Mth.square(pos.getZ() + 0.5 - ballZ) < radius * radius) {
                            vein.add(pos.immutable());
                        }
                    }
                }
                veins.add(vein);
            }
            return of(veins);
        }

        /** The same as {@link ScatteredOreFeature}: single blocks, further and further away. */
        static Vein scattered(int size) {
            RandomSource random = RandomSource.create(size);
            List<Set<BlockPos>> veins = new ArrayList<>();
            for (int i = 0; i < VEIN_SAMPLES; i++) {
                Set<BlockPos> vein = new HashSet<>();
                int tries = random.nextInt(size + 1);
                for (int block = 0; block < tries; block++) {
                    int distance = Math.min(block, 7);
                    vein.add(new BlockPos(away(random, distance), away(random, distance), away(random, distance)));
                }
                veins.add(vein);
            }
            return of(veins);
        }

        private static int away(RandomSource random, int distance) {
            return Math.round((random.nextFloat() - random.nextFloat()) * distance);
        }
    }
}
