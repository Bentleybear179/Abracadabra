package net.bentleybear.abracadabra.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.bentleybear.abracadabra.spawner.ArcaneSpawnerEntity;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SpawnerRenderer;
import net.minecraft.client.renderer.blockentity.TrialSpawnerRenderer;
import net.minecraft.client.renderer.blockentity.state.SpawnerRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/** The mob turning in the Arcane Spawner, as in vanilla's. */
public class ArcaneSpawnerRenderer implements BlockEntityRenderer<ArcaneSpawnerEntity, SpawnerRenderState> {

    private final EntityRenderDispatcher entities;

    public ArcaneSpawnerRenderer(BlockEntityRendererProvider.Context context) {
        entities = context.entityRenderer();
    }

    @Override
    public SpawnerRenderState createRenderState() {
        return new SpawnerRenderState();
    }

    @Override
    public void extractRenderState(ArcaneSpawnerEntity entity, SpawnerRenderState state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTicks, camera, breakProgress);
        if (entity.getLevel() == null) return;
        var spawner = entity.getSpawner();
        TrialSpawnerRenderer.extractSpawnerData(state, partialTicks, spawner.getOrCreateDisplayEntity(entity.getLevel(), entity.getBlockPos()), entities,
                spawner.getOSpin(), spawner.getSpin());
    }

    @Override
    public void submit(SpawnerRenderState state, PoseStack poseStack, SubmitNodeCollector submits, CameraRenderState camera) {
        if (state.displayEntity != null) SpawnerRenderer.submitEntityInSpawner(poseStack, submits, state.displayEntity, entities, state.spin, state.scale, camera);
    }
}
