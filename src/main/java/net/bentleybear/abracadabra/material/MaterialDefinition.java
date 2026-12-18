
package net.bentleybear.abracadabra.material;

import java.util.Set;

public record MaterialDefinition(
        String id,
        Category category,
        ToolRequirement toolRequirement,
        Set<Part> parts,
        WorldgenSettings worldgen,
        boolean vanilla
) {

    public MaterialDefinition {
        parts = Set.copyOf(parts);
    }

    public enum Category {
        METAL,
        ALLOY,
        GEM,
        MINERAL,
        VANILLA
    }

    public enum ToolRequirement {
        NONE,
        STONE,
        IRON,
        DIAMOND
    }

    public enum Part {
        NUGGET,
        RAW,
        INGOT,
        GEM,
        DUST,
        GEAR,
        PLATE,
        ROD,

        BLOCK,
        RAW_BLOCK,

        STONE_ORE,
        DEEPSLATE_ORE,
        NETHER_ORE,
        END_ORE,
        OTHER_ORE
    }

    public record WorldgenSettings(
            int veinSize,
            int veinsPerChunk,
            int minY,
            int maxY
    ) {
        public WorldgenSettings {
            if (veinSize <= 0) {
                throw new IllegalArgumentException(
                        "Vein size must be greater than zero"
                );
            }

            if (veinsPerChunk <= 0) {
                throw new IllegalArgumentException(
                        "Veins per chunk must be greater than zero"
                );
            }

            if (minY >= maxY) {
                throw new IllegalArgumentException(
                        "Minimum Y must be lower than maximum Y"
                );
            }
        }
    }
}
