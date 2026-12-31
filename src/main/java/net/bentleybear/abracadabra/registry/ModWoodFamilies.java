package net.bentleybear.abracadabra.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/** Registry names for Abracadabra's three wood families. */
public final class ModWoodFamilies {
    private ModWoodFamilies() {}

    public static final List<String> FAMILIES = List.of("ancient", "soul", "demonic");

    /** Soul and demonic wood are Nether-style: crimson sounds, non-flammable, tall trees. */
    public static boolean nether(String family) {
        return !family.equals("ancient");
    }

    public static List<String> logs(String family) {
        return List.of(family + "_log", "stripped_" + family + "_log");
    }

    public static List<String> blocks(String family) {
        var result = new ArrayList<>(logs(family));
        result.add(family + "_leaves");
        for (String part : List.of("sapling", "planks", "stairs", "slab", "fence",
                "fence_gate", "door", "trapdoor", "bookshelf")) {
            result.add(family + "_" + part);
        }
        return List.copyOf(result);
    }
    /** Tags shared by the block and item registries. */
    public static Map<String, List<String>> vanillaTags(String family) {
        Map<String, List<String>> tags = new LinkedHashMap<>();
        tags.put("logs", logs(family));
        if (family.equals("ancient")) tags.put("logs_that_burn", logs(family));
        tags.put("leaves", List.of(family + "_leaves"));
        tags.put("saplings", List.of(family + "_sapling"));
        tags.put("planks", List.of(family + "_planks"));
        for (String part : List.of("stairs", "slab", "fence", "door", "trapdoor")) {
            String plural = part.endsWith("s") ? part : part + "s";
            tags.put(plural, List.of(family + "_" + part));
            tags.put("wooden_" + plural, List.of(family + "_" + part));
        }
        tags.put("fence_gates", List.of(family + "_fence_gate"));
        return tags;
    }
}
