
package net.bentleybear.abracadabra.material;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static net.bentleybear.abracadabra.material.MaterialDefinition.Category.*;
import static net.bentleybear.abracadabra.material.MaterialDefinition.Part.*;

public final class Materials {

    private Materials() {}

    // Common parts for naturally occurring metal ores.
    private static final List<MaterialDefinition.Part> METAL_PARTS = List.of(
            NUGGET, RAW, INGOT, DUST, GEAR, PLATE, ROD,
            BLOCK, RAW_BLOCK,
            STONE_ORE, DEEPSLATE_ORE, NETHER_ORE, END_ORE, OTHER_ORE
    );

    // Common parts for manufactured alloys.
    private static final List<MaterialDefinition.Part> ALLOY_PARTS = List.of(
            NUGGET, INGOT, DUST, GEAR, PLATE, ROD, BLOCK
    );

    // Common parts for gemstones.
    private static final List<MaterialDefinition.Part> GEM_PARTS = List.of(
            MaterialDefinition.Part.GEM, DUST, BLOCK,
            STONE_ORE, DEEPSLATE_ORE, NETHER_ORE, END_ORE, OTHER_ORE
    );

    // Common parts for dust-only minerals.
    private static final List<MaterialDefinition.Part> MINERAL_PARTS = List.of(
            DUST, BLOCK,
            STONE_ORE, DEEPSLATE_ORE, NETHER_ORE, END_ORE, OTHER_ORE
    );

    private static MaterialDefinition metal(
            String id,
            MaterialDefinition.ToolRequirement tool,
            int first,
            int second,
            int minY,
            int maxY
    ) {
        return new MaterialDefinition(
                id, METAL, tool,
                java.util.Set.copyOf(METAL_PARTS),
                new MaterialDefinition.WorldgenSettings(first, second, minY, maxY),
                false
        );
    }

    private static MaterialDefinition alloy(String id) {
        return new MaterialDefinition(
                id, ALLOY, MaterialDefinition.ToolRequirement.NONE,
                java.util.Set.copyOf(ALLOY_PARTS),
                null,
                false
        );
    }

    private static MaterialDefinition gem(
            String id,
            MaterialDefinition.ToolRequirement tool,
            int first,
            int second,
            int minY,
            int maxY
    ) {
        return new MaterialDefinition(
                id, MaterialDefinition.Category.GEM, tool,
                java.util.Set.copyOf(GEM_PARTS),
                new MaterialDefinition.WorldgenSettings(first, second, minY, maxY),
                false
        );
    }

    private static MaterialDefinition mineral(
            String id,
            MaterialDefinition.ToolRequirement tool,
            int first,
            int second,
            int minY,
            int maxY
    ) {
        return new MaterialDefinition(
                id, MINERAL, tool,
                java.util.Set.copyOf(MINERAL_PARTS),
                new MaterialDefinition.WorldgenSettings(first, second, minY, maxY),
                false
        );
    }

    private static MaterialDefinition vanilla(
            String id,
            List<MaterialDefinition.Part> parts
    ) {
        return new MaterialDefinition(
                id, VANILLA, MaterialDefinition.ToolRequirement.NONE,
                java.util.Set.copyOf(parts),
                null,
                true
        );
    }

    // --------------------------------------------------
    // METALS
    // --------------------------------------------------

    public static final MaterialDefinition ALUMINUM =
            metal("aluminum", MaterialDefinition.ToolRequirement.STONE, 24, 4, -64, 320);

    public static final MaterialDefinition LEAD =
            metal("lead", MaterialDefinition.ToolRequirement.STONE, 24, 3, -64, 56);

    public static final MaterialDefinition NICKEL =
            metal("nickel", MaterialDefinition.ToolRequirement.IRON, 24, 3, -64, 56);

    public static final MaterialDefinition OSMIUM =
            metal("osmium", MaterialDefinition.ToolRequirement.DIAMOND, 24, 3, -64, 56);

    public static final MaterialDefinition PLATINUM =
            metal("platinum", MaterialDefinition.ToolRequirement.DIAMOND, 24, 1, -64, 36);

    public static final MaterialDefinition SILVER =
            metal("silver", MaterialDefinition.ToolRequirement.STONE, 24, 3, -64, 56);

    public static final MaterialDefinition TIN =
            metal("tin", MaterialDefinition.ToolRequirement.STONE, 24, 4, -64, 196);

    public static final MaterialDefinition URANIUM =
            metal("uranium", MaterialDefinition.ToolRequirement.IRON, 24, 2, -64, 16);

    public static final MaterialDefinition ZINC =
            metal("zinc", MaterialDefinition.ToolRequirement.STONE, 24, 3, -64, 126);

    public static final MaterialDefinition IRIDIUM =
            metal("iridium", MaterialDefinition.ToolRequirement.DIAMOND, 10, 4, -64, 32);

    // --------------------------------------------------
    // ALLOYS
    // --------------------------------------------------

    public static final MaterialDefinition STEEL = alloy("steel");
    public static final MaterialDefinition INVAR = alloy("invar");
    public static final MaterialDefinition ELECTRUM = alloy("electrum");
    public static final MaterialDefinition BRONZE = alloy("bronze");
    public static final MaterialDefinition BRASS = alloy("brass");
    public static final MaterialDefinition ENDERIUM = alloy("enderium");
    public static final MaterialDefinition LUMIUM = alloy("lumium");
    public static final MaterialDefinition SIGNALUM = alloy("signalum");
    public static final MaterialDefinition CONSTANTAN = alloy("constantan");

    // --------------------------------------------------
    // GEMSTONES
    // --------------------------------------------------

    public static final MaterialDefinition RUBY =
            gem("ruby", MaterialDefinition.ToolRequirement.STONE, 7, 3, -64, 228);

    public static final MaterialDefinition PERIDOT =
            gem("peridot", MaterialDefinition.ToolRequirement.STONE, 7, 3, -64, 196);

    public static final MaterialDefinition SAPPHIRE =
            gem("sapphire", MaterialDefinition.ToolRequirement.STONE, 7, 3, -64, 296);

    public static final MaterialDefinition CINNABAR =
            gem("cinnabar", MaterialDefinition.ToolRequirement.IRON, 27, 3, -64, 228);

    public static final MaterialDefinition FLUORITE =
            gem("fluorite", MaterialDefinition.ToolRequirement.IRON, 27, 3, -64, 228);

    // --------------------------------------------------
    // MINERALS
    // --------------------------------------------------

    public static final MaterialDefinition SALT =
            mineral("salt", MaterialDefinition.ToolRequirement.STONE, 27, 3, -64, 228);

    public static final MaterialDefinition SULFUR =
            mineral("sulfur", MaterialDefinition.ToolRequirement.IRON, 17, 1, -64, 25);

    // --------------------------------------------------
    // VANILLA MATERIALS
    // These use Minecraft's existing items and blocks.
    // They do not receive separate world generation.
    // --------------------------------------------------

    public static final MaterialDefinition COPPER =
            vanilla("copper", List.of(
                    NUGGET, RAW, INGOT, DUST, GEAR, PLATE, ROD,
                    BLOCK, RAW_BLOCK, STONE_ORE, DEEPSLATE_ORE
            ));

    public static final MaterialDefinition IRON =
            vanilla("iron", List.of(
                    NUGGET, RAW, INGOT, DUST, GEAR, PLATE, ROD,
                    BLOCK, RAW_BLOCK, STONE_ORE, DEEPSLATE_ORE
            ));

    public static final MaterialDefinition GOLD =
            vanilla("gold", List.of(
                    NUGGET, RAW, INGOT, DUST, GEAR, PLATE, ROD,
                    BLOCK, RAW_BLOCK, STONE_ORE, DEEPSLATE_ORE, NETHER_ORE
            ));

    public static final MaterialDefinition DIAMOND =
            vanilla("diamond", List.of(
                    MaterialDefinition.Part.GEM, DUST, GEAR, PLATE, ROD,
                    BLOCK, STONE_ORE, DEEPSLATE_ORE
            ));

    public static final MaterialDefinition NETHERITE =
            vanilla("netherite", List.of(
                    INGOT, DUST, GEAR, PLATE, ROD, BLOCK
            ));

    // --------------------------------------------------
    // COMPLETE MATERIAL LIST
    // --------------------------------------------------

    public static final List<MaterialDefinition> ALL = List.of(
            ALUMINUM, LEAD, NICKEL, OSMIUM, PLATINUM,
            SILVER, TIN, URANIUM, ZINC, IRIDIUM,

            STEEL, INVAR, ELECTRUM, BRONZE, BRASS,
            ENDERIUM, LUMIUM, SIGNALUM, CONSTANTAN,

            RUBY, PERIDOT, SAPPHIRE, CINNABAR, FLUORITE,
            SALT, SULFUR,

            COPPER, IRON, GOLD, DIAMOND, NETHERITE
    );

    // These materials already have dedicated block registrations and worldgen.
    // Only the item/recipe loops use this list, avoiding duplicate ore/block IDs.
    private static MaterialDefinition specialMetal(String id, MaterialDefinition.Part... ores) {
        var parts = java.util.EnumSet.of(NUGGET, RAW, INGOT, DUST, GEAR, PLATE, ROD, BLOCK, RAW_BLOCK);
        parts.addAll(List.of(ores));
        return new MaterialDefinition(id, METAL, MaterialDefinition.ToolRequirement.DIAMOND,
                parts, null, false);
    }

    public static final List<MaterialDefinition> SPECIAL_METALS = List.of(
            specialMetal("allthemodium", STONE_ORE, DEEPSLATE_ORE, OTHER_ORE),
            specialMetal("vibranium", STONE_ORE, OTHER_ORE),
            specialMetal("unobtainium", STONE_ORE)
    );

    public static final List<MaterialDefinition> ITEM_MATERIALS =
            java.util.stream.Stream.concat(ALL.stream(), SPECIAL_METALS.stream()).toList();

    public static final Map<String, MaterialDefinition> BY_ID =
            ITEM_MATERIALS.stream().collect(Collectors.toUnmodifiableMap(
                    MaterialDefinition::id,
                    Function.identity()
            ));

    public static MaterialDefinition get(String id) {
        return BY_ID.get(id);
    }
}
