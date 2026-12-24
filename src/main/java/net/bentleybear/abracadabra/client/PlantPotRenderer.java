package net.bentleybear.abracadabra.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.bentleybear.abracadabra.block.entity.PlantPotBlockEntity;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/** Draws a plant pot's soil, and its plant growing on top. */
public class PlantPotRenderer implements BlockEntityRenderer<PlantPotBlockEntity, PlantPotRenderer.State> {

    /** Inside of the pot model: 10 pixels wide, soil from 1 to 5 pixels high. */
    private static final float INSIDE = 10 / 16F;
    private static final float SOIL_HEIGHT = 4 / 16F;
    private static final float FLOOR = 1 / 16F;

    public static class State extends BlockEntityRenderState {
        @Nullable MovingBlockRenderState soil;
        @Nullable MovingBlockRenderState plant;
        float plantScale;
    }

    public PlantPotRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PlantPotBlockEntity pot, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(pot, state, partialTicks, camera, breakProgress);
        state.soil = null;
        state.plant = null;
        if (!(pot.getLevel() instanceof ClientLevel level)) return;
        if (!pot.soil().isEmpty()) {
            state.soil = block(pot, level, PlantPotBlockEntity.blockOf(pot.soil()).defaultBlockState());
        }
        if (!pot.plant().isEmpty()) {
            BlockState plant = PlantPotBlockEntity.blockOf(pot.plant()).defaultBlockState();
            float progress = pot.progress();
            // Plants with growth stages show them; others just get bigger.
            boolean staged = plant.getProperties().stream().anyMatch(p -> p instanceof IntegerProperty && p.getName().equals("age"));
            state.plant = block(pot, level, PlantPotBlockEntity.withAge(plant, progress));
            state.plantScale = INSIDE * (staged ? 1 : 0.3F + 0.7F * progress);
        }
    }

    private static MovingBlockRenderState block(PlantPotBlockEntity pot, ClientLevel level, BlockState blockState) {
        MovingBlockRenderState block = new MovingBlockRenderState();
        block.randomSeedPos = pot.getBlockPos();
        block.blockPos = pot.getBlockPos();
        block.blockState = blockState;
        block.biome = level.getBiome(pot.getBlockPos());
        block.cardinalLighting = level.cardinalLighting();
        block.lightEngine = level.getLightEngine();
        return block;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submits, CameraRenderState camera) {
        float edge = (1 - INSIDE) / 2;
        if (state.soil != null) {
            poseStack.pushPose();
            poseStack.translate(edge, FLOOR, edge);
            poseStack.scale(INSIDE, SOIL_HEIGHT, INSIDE);
            submits.submitMovingBlock(poseStack, state.soil, 0);
            poseStack.popPose();
        }
        if (state.plant != null) {
            float scale = state.plantScale;
            poseStack.pushPose();
            poseStack.translate((1 - scale) / 2, FLOOR + SOIL_HEIGHT, (1 - scale) / 2);
            poseStack.scale(scale, scale, scale);
            submits.submitMovingBlock(poseStack, state.plant, 0);
            poseStack.popPose();
        }
    }
}
