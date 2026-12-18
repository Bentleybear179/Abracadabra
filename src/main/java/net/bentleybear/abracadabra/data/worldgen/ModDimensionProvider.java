
package net.bentleybear.abracadabra.data.worldgen;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TimelineTags;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.timeline.Timeline;

import java.util.Optional;

public final class ModDimensionProvider {

    private ModDimensionProvider() {}

    public static final ResourceKey<DimensionType> MINING =
            create("mining");

    public static final ResourceKey<DimensionType> THE_OTHER =
            create("the_other");

    public static void bootstrap(
            BootstrapContext<DimensionType> context
    ) {

        HolderGetter<Timeline> timelines =
                context.lookup(Registries.TIMELINE);

        HolderGetter<WorldClock> clocks =
                context.lookup(Registries.WORLD_CLOCK);

        // MINING DIMENSION

        context.register(
                MINING,
                new DimensionType(
                        false,
                        true,
                        false,
                        false,
                        1.0D,
                        -64,
                        384,
                        384,
                        BlockTags.INFINIBURN_OVERWORLD,
                        1.0F,
                        new DimensionType.MonsterSettings(
                                ConstantInt.of(0),
                                15
                        ),
                        DimensionType.Skybox.OVERWORLD,
                        CardinalLighting.Type.DEFAULT,
                        EnvironmentAttributeMap.builder()
                                .set(EnvironmentAttributes.FOG_COLOR, 0xC0D8FF)
                                .set(EnvironmentAttributes.SKY_COLOR, 0x6ED1FF)
                                .set(EnvironmentAttributes.WATER_FOG_COLOR, 0x050533)
                                .set(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, 0x0A0A0A)
                                .build(),
                        timelines.getOrThrow(TimelineTags.IN_OVERWORLD),
                        Optional.of(clocks.getOrThrow(WorldClocks.OVERWORLD))
                )
        );

        // THE OTHER DIMENSION

        context.register(
                THE_OTHER,
                new DimensionType(
                        true,
                        true,
                        false,
                        false,
                        1.0D,
                        -64,
                        512,
                        512,
                        BlockTags.INFINIBURN_NETHER,
                        0.0F,
                        new DimensionType.MonsterSettings(
                                ConstantInt.of(0),
                                15
                        ),
                        DimensionType.Skybox.END,
                        CardinalLighting.Type.DEFAULT,
                        EnvironmentAttributeMap.builder()
                                .set(EnvironmentAttributes.FAST_LAVA, true)
                                .set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, true)
                                .set(EnvironmentAttributes.PIGLINS_ZOMBIFY, false)
                                .set(EnvironmentAttributes.SKY_LIGHT_LEVEL, 4.0F)
                                .set(EnvironmentAttributes.FOG_COLOR, 0x330303)
                                .set(EnvironmentAttributes.SKY_COLOR, 0x330303)
                                .set(EnvironmentAttributes.WATER_FOG_COLOR, 0x330303)
                                .set(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, 0x0A0A0A)
                                .build(),
                        timelines.getOrThrow(TimelineTags.IN_NETHER),
                        Optional.empty()
                )
        );
    }

    private static ResourceKey<DimensionType> create(String name) {
        return ResourceKey.create(
                Registries.DIMENSION_TYPE,
                Identifier.fromNamespaceAndPath(
                        Abracadabra.MODID,
                        name
                )
        );
    }
}
