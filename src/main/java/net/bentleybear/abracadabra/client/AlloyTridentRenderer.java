package net.bentleybear.abracadabra.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.bentleybear.abracadabra.entity.AlloyTrident;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws a thrown Alloy Trident with the item's own 3D model, pointing along its flight. */
public class AlloyTridentRenderer extends EntityRenderer<AlloyTrident, AlloyTridentRenderer.State> {

    public static class State extends ThrownItemRenderState {
        float yRot;
        float xRot;
    }

    private final ItemModelResolver itemModels;

    public AlloyTridentRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModels = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AlloyTrident trident, State state, float partialTicks) {
        super.extractRenderState(trident, state, partialTicks);
        state.yRot = trident.getYRot(partialTicks);
        state.xRot = trident.getXRot(partialTicks);
        // The item isn't synced to clients, so the enchantment glint comes from the synced flag.
        ItemStack stack = trident.getPickupItemStackOrigin().copy();
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, trident.isFoil());
        itemModels.updateForNonLiving(state.item, stack, ItemDisplayContext.NONE, trident);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot + 90.0F));
        poseStack.mulPose(Axis.ZN.rotationDegrees(state.xRot - 90.0F));
        poseStack.translate(0.0, -0.75, 0.0);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
