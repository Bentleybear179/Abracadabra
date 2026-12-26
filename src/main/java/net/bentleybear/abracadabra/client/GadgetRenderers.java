package net.bentleybear.abracadabra.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.bentleybear.abracadabra.gadget.GunPortal;
import net.bentleybear.abracadabra.gadget.TimeAccelerator;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;

import org.joml.Vector3f;

/** How the Time Wand's effect and the Portal Gun's portals look. */
public final class GadgetRenderers {

    private GadgetRenderers() {
    }

    /** Shows the speed and the seconds left as a label over the block. */
    public static class TimeAcceleratorRenderer extends EntityRenderer<TimeAccelerator, EntityRenderState> {

        public TimeAcceleratorRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public EntityRenderState createRenderState() {
            return new EntityRenderState();
        }

        @Override
        protected boolean shouldShowName(TimeAccelerator entity, double distanceToCameraSq) {
            return distanceToCameraSq < 16 * 16;
        }

        @Override
        protected Component getNameTag(TimeAccelerator entity) {
            return Component.translatable("message.abracadabra.time_accelerator", 1 << entity.step(), (entity.ticksLeft() + 19) / 20);
        }
    }

    /** The end portal's starry depths in a blue or orange frame, growing open. */
    public static class GunPortalRenderer extends EntityRenderer<GunPortal, GunPortalRenderer.State> {

        private static final float OPEN_TICKS = 5;
        private static final float FRAME = 0.06F;

        public static class State extends EntityRenderState {
            Direction facing = Direction.NORTH;
            AABB box = new AABB(0, 0, 0, 1, 2, 1);
            int color;
            float open;
        }

        public GunPortalRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(GunPortal portal, State state, float partialTicks) {
            super.extractRenderState(portal, state, partialTicks);
            state.facing = portal.facing();
            state.box = portal.getBoundingBox().move(portal.position().scale(-1));
            state.color = ARGB.opaque(GunPortal.color(portal.isOrange()));
            state.open = Math.min(1, (portal.tickCount + partialTicks) / OPEN_TICKS);
        }

        @Override
        public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
            super.submit(state, poseStack, collector, camera);
            Vector3f normal = state.facing.step();
            Vector3f middle = state.box.getCenter().toVector3f();
            // Half the width and height, as vectors in the portal's plane, turning counterclockwise seen from the front.
            Vector3f up = state.facing.getAxis() == Direction.Axis.Y ? new Vector3f(0, 0, (float) state.box.getZsize() / 2)
                    : new Vector3f(0, (float) state.box.getYsize() / 2, 0);
            Vector3f right = new Vector3f(up).normalize().cross(normal);
            float width = (float) (Math.abs(right.x) > 0.5 ? state.box.getXsize() : state.box.getZsize()) / 2;
            right.mul(width * state.open);
            up.mul(state.open);
            Vector3f thinRight = new Vector3f(right).normalize().mul(FRAME);
            Vector3f thinUp = new Vector3f(up).normalize().mul(FRAME);

            collector.submitCustomGeometry(poseStack, RenderTypes.endPortal(), (pose, buffer) -> quad(buffer, pose, middle, right, up, 0));
            Vector3f front = new Vector3f(normal).mul(0.01F).add(middle);
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
                Vector3f side = new Vector3f(right).sub(thinRight);
                Vector3f top = new Vector3f(up).sub(thinUp);
                quad(buffer, pose, new Vector3f(front).add(side), thinRight, up, state.color);
                quad(buffer, pose, new Vector3f(front).sub(side), thinRight, up, state.color);
                quad(buffer, pose, new Vector3f(front).add(top), right, thinUp, state.color);
                quad(buffer, pose, new Vector3f(front).sub(top), right, thinUp, state.color);
            });
        }

        private static void quad(VertexConsumer buffer, PoseStack.Pose pose, Vector3f middle, Vector3f right, Vector3f up, int color) {
            for (int corner = 0; corner < 4; corner++) {
                float x = corner == 0 || corner == 3 ? -1 : 1;
                float y = corner < 2 ? -1 : 1;
                Vector3f at = new Vector3f(right).mul(x).add(new Vector3f(up).mul(y)).add(middle);
                VertexConsumer vertex = buffer.addVertex(pose, at);
                if (color != 0) vertex.setColor(color);
            }
        }
    }
}
