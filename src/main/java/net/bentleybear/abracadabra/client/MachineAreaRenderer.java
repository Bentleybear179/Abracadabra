package net.bentleybear.abracadabra.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.bentleybear.abracadabra.machine.MachineBlockEntity;
import net.bentleybear.abracadabra.machine.MachineSetting;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

import org.jspecify.annotations.Nullable;

/** Outlines a machine's area while its "Show area" setting is on. */
public class MachineAreaRenderer implements BlockEntityRenderer<MachineBlockEntity, MachineAreaRenderer.State> {

    private static final int COLOR = 0xFF40E0FF;

    public static class State extends BlockEntityRenderState {
        @Nullable AABB area;
    }

    public MachineAreaRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MachineBlockEntity machine, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(machine, state, partialTicks, camera, breakProgress);
        BlockPos pos = machine.getBlockPos();
        // Slightly bigger, so the lines don't sink into the blocks around the area.
        state.area = machine.isSet(MachineSetting.SHOW_AREA) ? machine.area().move(-pos.getX(), -pos.getY(), -pos.getZ()).inflate(0.01) : null;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submits, CameraRenderState camera) {
        if (state.area == null) return;
        var shape = Shapes.create(state.area);
        float width = OreScanner.lineWidth();
        submits.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, lines) -> OreScanner.lines(lines, pose, shape, 0, 0, 0, COLOR, width));
    }

    /** The outline can be in view while the machine isn't. */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(MachineBlockEntity machine) {
        return machine.isSet(MachineSetting.SHOW_AREA) ? machine.area() : new AABB(machine.getBlockPos());
    }
}
