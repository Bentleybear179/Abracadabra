package net.bentleybear.abracadabra.buildinggadgets.client.blockentityrenders;

import net.bentleybear.abracadabra.buildinggadgets.client.renderer.DireVertexConsumerSquished;
import net.bentleybear.abracadabra.buildinggadgets.client.renderer.OurRenderTypes;
import net.bentleybear.abracadabra.buildinggadgets.client.renderer.RenderFluidBlock;
import net.bentleybear.abracadabra.buildinggadgets.common.blockentities.RenderBlockBE;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class RenderBlockBER implements BlockEntityRenderer<RenderBlockBE, RenderBlockBERState> {
    public RenderBlockBER(Context ctx) {
    }

    public RenderBlockBERState createRenderState() {
        return new RenderBlockBERState();
    }

    public void extractRenderState(
        RenderBlockBE be, RenderBlockBERState state, float partialTicks, Vec3 cameraPosition, @Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
        state.renderType = be.renderType;
        state.renderBlock = be.renderBlock;
        state.shrinking = be.shrinking;
        state.level = (ClientLevel)be.getLevel();
        float nowScale = (float)be.drawSize / be.getMaxSize();
        float nextScale = (float)be.nextDrawSize() / be.getMaxSize();
        state.scale = Math.clamp(Mth.lerp(partialTicks, nowScale, nextScale), 0.0F, 1.0F);
        if (state.level != null) {
            int sampled = LightCoordsUtil.getLightCoords(state.level, state.blockPos);
            if (state.renderBlock != null) {
                int emission = state.renderBlock.getLightEmission(state.level, state.blockPos);
                if (emission > 0) {
                    sampled = LightCoordsUtil.lightCoordsWithEmission(sampled, emission);
                }
            }

            state.lightCoords = sampled;
        }

        Arrays.fill(state.cullFaces, false);
        if (state.level != null && state.renderBlock != null && be.renderType == 1) {
            for (Direction direction : Direction.values()) {
                if (state.level.getBlockEntity(be.getBlockPos().relative(direction)) instanceof RenderBlockBE neighborBE
                    && neighborBE.renderBlock != null
                    && neighborBE.renderBlock.isSolidRender()
                    && Math.abs(be.drawSize - neighborBE.drawSize) < 5
                    && be.drawSize < neighborBE.drawSize) {
                    state.cullFaces[direction.ordinal()] = true;
                }
            }
        }

        if (state.renderBlock != null && state.level != null) {
            List<BlockTintSource> sources = Minecraft.getInstance().getBlockColors().getTintSources(state.renderBlock);
            if (!sources.isEmpty()) {
                state.tintLayers = new int[sources.size()];

                for (int i = 0; i < sources.size(); i++) {
                    state.tintLayers[i] = sources.get(i).colorInWorld(state.renderBlock, state.level, state.blockPos);
                }
            } else {
                state.tintLayers = new int[]{-1};
            }
        }
    }

    public void submit(RenderBlockBERState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.renderBlock != null) {
            if (state.level != null) {
                BlockState renderBlock = state.renderBlock;
                BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(renderBlock);
                List<BlockStateModelPart> parts = new ArrayList<>();
                model.collectParts(state.level, state.blockPos, renderBlock, RandomSource.create(), parts);
                byte type = state.renderType;
                if (type == 0) {
                    this.renderGrow(state, poseStack, collector, renderBlock, parts);
                } else if (type == 1) {
                    this.renderFade(state, poseStack, collector, renderBlock, parts);
                } else if (type == 2 || type == 3 || type == 4) {
                    boolean adjustUV = type != 2;
                    boolean bottomUp = type == 4;
                    this.renderSquished(state, poseStack, collector, renderBlock, parts, adjustUV, bottomUp);
                } else if (type == 5) {
                    this.renderSquishedSnap(state, poseStack, collector, renderBlock, parts);
                } else {
                    this.renderGrow(state, poseStack, collector, renderBlock, parts);
                }
            }
        }
    }

    private void renderGrow(
        RenderBlockBERState state, PoseStack poseStack, SubmitNodeCollector collector, BlockState renderBlock, List<BlockStateModelPart> parts
    ) {
        float scale = state.scale;
        poseStack.pushPose();
        poseStack.translate((1.0F - scale) / 2.0F, (1.0F - scale) / 2.0F, (1.0F - scale) / 2.0F);
        poseStack.scale(scale, scale, scale);
        if (renderBlock.getFluidState().isEmpty()) {
            if (!parts.isEmpty()) {
                BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(renderBlock);
                CardinalLighting lighting = state.level.cardinalLighting();
                collector.submitCustomGeometry(poseStack, Sheets.cutoutBlockItemSheet(), (pose, buffer) -> {
                    ModelBlockRenderer renderer = new ModelBlockRenderer(true, false, Minecraft.getInstance().getBlockColors());
                    renderer.tesselateBlock((x, y, z, quad, instance) -> {
                        float cardinalShade = lighting.byFace(Objects.requireNonNullElse(quad.materialInfo().shadeDirectionOverride(), quad.direction()));
                        if (cardinalShade > 0.001F && cardinalShade < 0.999F) {
                            float inverse = 1.0F / cardinalShade;
                            instance.scaleBrightness(inverse);
                        }

                        buffer.putBakedQuad(pose, quad, instance);
                    }, 0.0F, 0.0F, 0.0F, state.level, state.blockPos, renderBlock, model, renderBlock.getSeed(state.blockPos));
                });
            }
        } else {
            collector.submitCustomGeometry(
                poseStack,
                OurRenderTypes.RenderBlockFade,
                (pose, buffer) -> RenderFluidBlock.renderFluidBlock(renderBlock, state.level, state.blockPos, pose, buffer, true)
            );
        }

        poseStack.popPose();
    }

    private void renderFade(
        RenderBlockBERState state, PoseStack poseStack, SubmitNodeCollector collector, BlockState renderBlock, List<BlockStateModelPart> parts
    ) {
        BlockPos pos = state.blockPos;
        float scale = state.scale;
        float alpha = Mth.lerp(scale, 0.25F, 1.0F);
        int alphaInt = Math.round(alpha * 255.0F);
        boolean isSolid = renderBlock.isSolidRender();
        RenderType renderType = isSolid ? OurRenderTypes.RenderBlockFade : OurRenderTypes.RenderBlockFadeNoCull;
        if (!renderBlock.getFluidState().isEmpty()) {
            collector.submitCustomGeometry(
                poseStack,
                OurRenderTypes.RenderBlockFade,
                (pose, buffer) -> RenderFluidBlock.renderFluidBlock(renderBlock, state.level, pos, pose, buffer, false, alpha)
            );
        } else if (!parts.isEmpty()) {
            BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(renderBlock);
            collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
                ModelBlockRenderer renderer = new ModelBlockRenderer(true, false, Minecraft.getInstance().getBlockColors());
                renderer.tesselateBlock((x, y, z, quad, instance) -> {
                    Direction dir = quad.direction();
                    if (dir == null || !state.cullFaces[dir.ordinal()]) {
                        instance.setColor(ARGB.color(alphaInt, instance.getColor()));

                        buffer.putBakedQuad(pose, quad, instance);
                    }
                }, 0.0F, 0.0F, 0.0F, state.level, state.blockPos, renderBlock, model, renderBlock.getSeed(state.blockPos));
            });
        }
    }

    private void renderSquished(
        RenderBlockBERState state,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        BlockState renderBlock,
        List<BlockStateModelPart> parts,
        boolean adjustUV,
        boolean bottomUp
    ) {
        BlockPos pos = state.blockPos;
        float scale = Mth.lerp(state.scale, 0.0F, 1.0F);
        boolean isSolid = renderBlock.isSolidRender();
        RenderType renderType = isSolid ? OurRenderTypes.RenderBlockBackface : OurRenderTypes.RenderBlockFadeNoCull;
        boolean effectiveAdjustUV = adjustUV && isSolid;
        if (!renderBlock.getFluidState().isEmpty()) {
            collector.submitCustomGeometry(poseStack, OurRenderTypes.RenderBlockFade, (pose, buffer) -> {
                DireVertexConsumerSquished squished = new DireVertexConsumerSquished(buffer, 0.0F, 0.0F, 0.0F, 1.0F, scale, 1.0F, pose.pose());
                squished.adjustUV = effectiveAdjustUV;
                squished.bottomUp = bottomUp;
                RenderFluidBlock.renderFluidBlock(renderBlock, state.level, pos, pose, squished, true);
            });
        } else if (!parts.isEmpty()) {
            BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(renderBlock);
            collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
                DireVertexConsumerSquished squished = new DireVertexConsumerSquished(buffer, 0.0F, 0.0F, 0.0F, 1.0F, scale, 1.0F, pose.pose());
                squished.adjustUV = effectiveAdjustUV;
                squished.bottomUp = bottomUp;
                ModelBlockRenderer renderer = new ModelBlockRenderer(true, false, Minecraft.getInstance().getBlockColors());
                renderer.tesselateBlock((x, y, z, quad, instance) -> {
                    squished.setSprite(quad.materialInfo().sprite());
                    squished.setDirection(quad.direction());
                    squished.putBakedQuad(pose, quad, instance);
                }, 0.0F, 0.0F, 0.0F, state.level, state.blockPos, renderBlock, model, renderBlock.getSeed(state.blockPos));
            });
        }
    }

    private void renderSquishedSnap(
        RenderBlockBERState state, PoseStack poseStack, SubmitNodeCollector collector, BlockState renderBlock, List<BlockStateModelPart> parts
    ) {
        if (state.shrinking || !(state.scale < 0.1F)) {
            BlockPos pos = state.blockPos;
            float darkness = Mth.lerp(state.scale, 0.25F, 1.0F);
            float scale = Mth.lerp(state.scale, 0.75F, 1.0F);
            int darkChannel = Math.round(darkness * 255.0F);
            boolean isSolid = renderBlock.isSolidRender();
            RenderType renderType = Sheets.cutoutBlockItemSheet();
            boolean effectiveAdjustUV = isSolid;
            if (!renderBlock.getFluidState().isEmpty()) {
                collector.submitCustomGeometry(poseStack, OurRenderTypes.RenderBlockFade, (pose, buffer) -> {
                    DireVertexConsumerSquished squished = new DireVertexConsumerSquished(buffer, 0.0F, 0.0F, 0.0F, 1.0F, scale, 1.0F, pose.pose());
                    squished.adjustUV = effectiveAdjustUV;
                    squished.bottomUp = false;
                    RenderFluidBlock.renderFluidBlock(renderBlock, state.level, pos, pose, squished, true);
                });
            } else if (!parts.isEmpty()) {
                BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(renderBlock);
                CardinalLighting lighting = state.level.cardinalLighting();
                collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
                    DireVertexConsumerSquished squished = new DireVertexConsumerSquished(buffer, 0.0F, 0.0F, 0.0F, 1.0F, scale, 1.0F, pose.pose());
                    squished.adjustUV = effectiveAdjustUV;
                    squished.bottomUp = false;
                    ModelBlockRenderer renderer = new ModelBlockRenderer(true, false, Minecraft.getInstance().getBlockColors());
                    renderer.tesselateBlock((x, y, z, quad, instance) -> {
                        float cardinalShade = lighting.byFace(Objects.requireNonNullElse(quad.materialInfo().shadeDirectionOverride(), quad.direction()));
                        if (cardinalShade > 0.001F && cardinalShade < 0.999F) {
                            instance.scaleBrightness(1.0F / cardinalShade);
                        }

                        instance.setColor(ARGB.scaleRGB(instance.getColor(), darkChannel));

                        squished.setSprite(quad.materialInfo().sprite());
                        squished.setDirection(quad.direction());
                        squished.putBakedQuad(pose, quad, instance);
                    }, 0.0F, 0.0F, 0.0F, state.level, state.blockPos, renderBlock, model, renderBlock.getSeed(state.blockPos));
                });
            }
        }
    }
}
