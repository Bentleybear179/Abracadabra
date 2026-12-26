package net.bentleybear.abracadabra.buildinggadgets.client.renderer;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.BlockRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.DebugPrimitiveRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public class OurRenderTypes {
    private static final Map<RenderPipeline, RenderPipeline> NO_CULL = new HashMap<>();

    public static final RenderType RenderBlock = block("abracadabra_gadget_render_block", OurRenderTypes::translucentBlock);
    public static final RenderType RenderBlockFade = block("abracadabra_gadget_render_block_fade", OurRenderTypes::translucentBlock);
    public static final RenderType RenderBlockBackface = block("abracadabra_gadget_render_block_backface", OurRenderTypes::translucentBlockNoCull);
    public static final RenderType RenderBlockFadeNoCull = block("abracadabra_gadget_render_block_fade_no_cull", OurRenderTypes::translucentBlockNoCull);
    public static final RenderType MissingBlockOverlay = RenderType.create("abracadabra_gadget_missing_block_overlay",
            RenderSetup.builder(OurRenderTypes::quads).setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup());
    public static final RenderType TRANSPARENT_BOX = RenderType.create("abracadabra_gadget_transparent_box",
            RenderSetup.builder(OurRenderTypes::quads).setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).sortOnUpload().createRenderSetup());

    private static RenderType block(String name, Function<@Nullable OitStage, @Nullable RenderPipeline> pipeline) {
        return RenderType.create(name, RenderSetup.builder(pipeline)
                .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
                .useLightmap()
                .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                .createRenderSetup());
    }

    private static RenderPipeline quads(@Nullable OitStage stage) {
        return RenderPipelines.debugPrimitive(new RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, stage));
    }

    private static RenderPipeline translucentBlock(@Nullable OitStage stage) {
        return RenderPipelines.block(new RenderPipelines.BlockParameters(BlockRenderPipelineVariant.TRANSLUCENT, stage));
    }

    private static synchronized RenderPipeline translucentBlockNoCull(@Nullable OitStage stage) {
        return NO_CULL.computeIfAbsent(translucentBlock(stage), culled -> culled.toBuilder()
                .withLocation(Identifier.fromNamespaceAndPath(Abracadabra.MODID, culled.getLocation().getPath() + "_no_cull"))
                .withCull(false)
                .build());
    }
}
