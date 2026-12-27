package net.bentleybear.abracadabra.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.bentleybear.abracadabra.casting.CastingBlock;
import net.bentleybear.abracadabra.casting.CastingEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.fluids.FluidStack;

import org.jspecify.annotations.Nullable;

/** Draws what is on a casting table or in a basin: the item, the metal rising around it, and the stream from the Foundry. */
public class CastingRenderer implements BlockEntityRenderer<CastingEntity, CastingRenderer.State> {

    private static final float PIXEL = 1 / 16F;

    public static class State extends BlockEntityRenderState {
        boolean basin;
        boolean nugget;
        @Nullable MovingBlockRenderState block;
        float blockSize;
        final ItemStackRenderState item = new ItemStackRenderState();
        @Nullable TextureAtlasSprite sprite;
        int color;
        float filled;
        @Nullable Direction pouring;
    }

    private final ItemModelResolver items;

    public CastingRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CastingEntity casting, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(casting, state, partialTicks, camera, breakProgress);
        state.basin = ((CastingBlock) casting.getBlockState().getBlock()).basin;
        state.nugget = casting.getBlockState().getValue(CastingBlock.ALTERNATE);
        state.block = null;
        state.item.clear();
        state.sprite = null;
        if (!(casting.getLevel() instanceof ClientLevel level)) return;

        boolean done = !casting.getItem(CastingEntity.OUTPUT).isEmpty();
        ItemStack shown = casting.getItem(done ? CastingEntity.OUTPUT : CastingEntity.INPUT);
        if (state.basin && shown.getItem() instanceof BlockItem item) {
            MovingBlockRenderState block = new MovingBlockRenderState();
            block.randomSeedPos = casting.getBlockPos();
            block.blockPos = casting.getBlockPos();
            block.blockState = item.getBlock().defaultBlockState();
            block.biome = level.getBiome(casting.getBlockPos());
            block.cardinalLighting = level.cardinalLighting();
            block.lightEngine = level.getLightEngine();
            state.block = block;
            // What goes in is small enough to sink into the metal; what comes out fills the basin.
            state.blockSize = (done ? 11.9F : 8) * PIXEL;
        } else if (!shown.isEmpty()) {
            items.updateForTopItem(state.item, shown, ItemDisplayContext.FIXED, level, null, 0);
        }

        FluidStack fluid = casting.stored();
        if (fluid.isEmpty()) return;
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.getFluid().defaultFluidState());
        state.sprite = model.stillMaterial().sprite();
        int color = model.fluidTintSource() == null ? -1 : 0xFF000000 | model.fluidTintSource().colorAsStack(fluid);
        // It gets darker as it cools.
        state.color = ARGB.scaleRGB(color, 1 - 0.55F * casting.cooled());
        state.filled = casting.filled();
        state.pouring = casting.pouring();
    }

    /** The stream starts in the block above. */
    @Override
    public AABB getRenderBoundingBox(CastingEntity casting) {
        return new AABB(casting.getBlockPos()).expandTowards(0, 1, 0);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submits, CameraRenderState camera) {
        if (state.block != null) {
            float edge = (1 - state.blockSize) / 2;
            poseStack.pushPose();
            poseStack.translate(edge, 2.05F * PIXEL, edge);
            poseStack.scale(state.blockSize, state.blockSize, state.blockSize);
            submits.submitMovingBlock(poseStack, state.block, 0);
            poseStack.popPose();
        } else if (!state.item.isEmpty()) {
            float size = state.basin || !state.nugget ? 0.75F : 0.5F;
            poseStack.pushPose();
            poseStack.translate(0.5F, (state.basin ? 3 : 15.6F) * PIXEL, 0.5F);
            poseStack.rotateDegrees(Axis.XP, 90);
            poseStack.scale(size, size, size);
            state.item.submit(poseStack, submits, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
        TextureAtlasSprite sprite = state.sprite;
        if (sprite == null) return;
        int color = state.color;
        submits.submitCustomGeometry(poseStack, Sheets.cutoutBlockItemSheet(), (pose, buffer) -> {
            float bottom = state.basin ? 2 : 15;
            float top = bottom + state.filled * (state.basin ? 10 : 0.9F);
            if (state.basin) box(pose, buffer, sprite, color, 2, bottom, 2, 14, top, 14);
            else if (state.nugget) box(pose, buffer, sprite, color, 6, bottom, 6, 10, top, 10);
            else box(pose, buffer, sprite, color, 2, bottom, 5, 14, top, 11);
            if (state.pouring == null) return;
            // Along the spout, which is in the block above, and down from its end.
            float height = 22;
            box(pose, buffer, sprite, color, 7, top, 7, 9, height + 1, 9);
            switch (state.pouring) {
                case NORTH -> box(pose, buffer, sprite, color, 7, height, 0, 9, height + 1, 7);
                case SOUTH -> box(pose, buffer, sprite, color, 7, height, 9, 9, height + 1, 16);
                case WEST -> box(pose, buffer, sprite, color, 0, height, 7, 7, height + 1, 9);
                case EAST -> box(pose, buffer, sprite, color, 9, height, 7, 16, height + 1, 9);
                default -> {
                }
            }
        });
    }

    /** A box, in pixels, with the texture as it would be on a whole block. Metal glows, so it has no shade. */
    private static void box(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, int color, float x0, float y0, float z0, float x1, float y1, float z1) {
        if (y1 <= y0) return;
        float[][] corners = {
                {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0},
                {x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0},
                {x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1},
                {x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1},
                {x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0},
                {x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0}
        };
        for (float[] face : corners) {
            for (int i = 0; i < 4; i++) {
                float x = face[3 * i];
                float y = face[3 * i + 1];
                float z = face[3 * i + 2];
                float u = Math.clamp(face[12] != 0 ? z : x, 0, 16) * PIXEL;
                float v = Math.clamp(face[13] != 0 ? z : 16 - y, 0, 16) * PIXEL;
                buffer.addVertex(pose, x * PIXEL, y * PIXEL, z * PIXEL).setColor(color).setUv(sprite.getU(u), sprite.getV(v))
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
            }
        }
    }
}
