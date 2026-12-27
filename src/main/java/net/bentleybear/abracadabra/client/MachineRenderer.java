package net.bentleybear.abracadabra.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.bentleybear.abracadabra.machine.MachineBlockEntity;
import net.bentleybear.abracadabra.machine.MachineSetting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

import net.neoforged.neoforge.fluids.FluidStack;

import org.jspecify.annotations.Nullable;

/** Outlines a machine's area while its "Show area" setting is on, and shows the fluid behind the window of a Foundry or a Forger. */
public class MachineRenderer implements BlockEntityRenderer<MachineBlockEntity, MachineRenderer.State> {

    private static final int COLOR = 0xFF40E0FF;

    public static class State extends BlockEntityRenderState {
        @Nullable AABB area;
        @Nullable TextureAtlasSprite metal;
        int metalColor;
    }

    public MachineRenderer(BlockEntityRendererProvider.Context context) {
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
        state.metal = null;
        Fluid fluid = machine.shownFluid();
        if (fluid == Fluids.EMPTY) return;
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
        state.metal = model.stillMaterial().sprite();
        state.metalColor = model.fluidTintSource() == null ? -1 : 0xFF000000 | model.fluidTintSource().colorAsStack(new FluidStack(fluid, 1));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submits, CameraRenderState camera) {
        TextureAtlasSprite metal = state.metal;
        if (metal != null) {
            int color = state.metalColor;
            submits.submitCustomGeometry(poseStack, Sheets.cutoutBlockItemSheet(),
                    (pose, buffer) -> CastingRenderer.box(pose, buffer, metal, color, 0.5F, 9.5F, 0.5F, 15.5F, 15.5F, 15.5F));
        }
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
