
package net.bentleybear.abracadabra.data.worldgen;

import java.util.Optional;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TimelineTags;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributes;

public final class ModDimensionTypeProvider {

    private ModDimensionTypeProvider() {}

    public static final ResourceKey<DimensionType> OTHER_TYPE =
            ResourceKey.create(
                    Registries.DIMENSION_TYPE,
                    Identifier.fromNamespaceAndPath(
                            Abracadabra.MODID,
                            "other"
                    )
            );

    public static void bootstrap(
            BootstrapContext<DimensionType> context
    ) {

        HolderGetter<Timeline> timelines =
                context.lookup(Registries.TIMELINE);

        context.lookup(Registries.WORLD_CLOCK);

        context.register(
                OTHER_TYPE,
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
}
