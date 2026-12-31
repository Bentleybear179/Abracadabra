package net.bentleybear.abracadabra.worldgen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * All places where one kind of ore generates, whatever rock it is in: iron ore, deepslate iron ore, nether iron ore and so on.
 *
 * @param name   what the ore is of, for example "iron"
 * @param places in the order of the dimensions
 */
public record OreType(String name, List<OreGeneration> places) {

    private static final String TAG = "ores/";

    /** Puts the ores of the same kind together, by name. */
    public static List<OreType> of(List<OreGeneration> ores) {
        Map<String, List<OreGeneration>> byName = new TreeMap<>();
        for (OreGeneration ore : ores) byName.computeIfAbsent(name(ore.ores().getFirst()), key -> new ArrayList<>()).add(ore);
        return byName.entrySet().stream().map(entry -> new OreType(entry.getKey(), List.copyOf(entry.getValue()))).toList();
    }

    /** All places of the kinds of ore that an item is, or drops from. The ones with that very ore are first. */
    public static List<OreGeneration> placesFor(List<OreType> types, Item item) {
        return types.stream().filter(type -> type.places().stream().anyMatch(ore -> ore.ores().contains(item) || ore.drops().contains(item)))
                .flatMap(type -> type.places().stream()).sorted(Comparator.comparing(ore -> !ore.ores().contains(item))).toList();
    }

    /** From a tag like {@code c:ores/iron}. Not every mod adds its ores to one, and then their own name has to do. */
    public static String name(Item ore) {
        return BuiltInRegistries.BLOCK.wrapAsHolder(Block.byItem(ore)).tags().map(TagKey::location)
                .filter(tag -> tag.getNamespace().equals("c") && tag.getPath().startsWith(TAG))
                .map(tag -> tag.getPath().substring(TAG.length())).sorted().findFirst()
                .orElseGet(() -> BuiltInRegistries.ITEM.getKey(ore).getPath().replaceFirst("^(deepslate|nether|end|other)_", "").replaceFirst("_ore$", ""));
    }
}
