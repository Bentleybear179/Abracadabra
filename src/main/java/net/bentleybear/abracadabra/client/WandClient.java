package net.bentleybear.abracadabra.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.ability.ToggleAbilityPayload;
import net.bentleybear.abracadabra.gadget.EclipseGateBlockEntity;
import net.bentleybear.abracadabra.gadget.WandAbilities;
import net.bentleybear.abracadabra.gadget.WandItem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import org.jspecify.annotations.Nullable;

/** Left-clicking with a wand, the preview of where Void Shift goes, and how an open Eclipse Gate looks. */
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public final class WandClient {

    private WandClient() {
    }

    /** The attack key is still down since it last used the wand. */
    private static boolean held;

    /** Abilities set to left-click are used once per click, instead of hitting or breaking something. Not while sneaking. */
    @SubscribeEvent
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Player player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null || player.isShiftKeyDown()) return;
        ItemStack wand = player.getMainHandItem();
        if (!(wand.getItem() instanceof WandItem)) return;
        boolean used = false;
        for (Ability ability : ModAbilities.get(wand).settings().keySet()) {
            if (!WandItem.usedBy(wand, ability, ModAbilities.LEFT_CLICK)) continue;
            used = true;
            if (!held) ClientPacketDistributor.sendToServer(new ToggleAbilityPayload.Activate(player.getInventory().getSelectedSlot(), ability));
        }
        if (!used) return;
        event.setCanceled(true);
        event.setSwingHand(!held);
        held = true;
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (!Minecraft.getInstance().options.keyAttack.isDown()) held = false;
    }

    /** A see-through copy of the player where Void Shift would take them. */
    @SubscribeEvent
    static void onSubmitGeometry(SubmitCustomGeometryEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || player.isSpectator()) return;
        ItemStack wand = previewed(player, player.getMainHandItem()) ? player.getMainHandItem()
                : previewed(player, player.getOffhandItem()) ? player.getOffhandItem() : null;
        if (wand == null) return;
        float partialTicks = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 target = WandAbilities.shiftTarget(player, wand, partialTicks);
        if (target == null || !((WandItem) wand.getItem()).canPay(player, wand, Ability.VOID_SHIFT, (int) player.position().distanceTo(target))) return;

        var renderers = minecraft.getEntityRenderDispatcher();
        if (!(renderers.extractEntity(player, partialTicks) instanceof AvatarRenderState state)) return;
        AvatarRenderer<?> renderer = renderers.getRenderer(state);
        int light = player.level().getMaxLocalRawBrightness(BlockPos.containing(target));
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(target.x - camera.x, target.y - camera.y, target.z - camera.z);
        // The same steps as for a real player, but only the body.
        pose.scale(state.scale, state.scale, state.scale);
        pose.rotateDegrees(Axis.YP, 180 - state.bodyRot);
        pose.scale(-0.9375F, -0.9375F, 0.9375F);
        pose.translate(0, -1.501F, 0);
        event.getSubmitNodeCollector().submitModel(renderer.getModel(), state, pose, RenderTypes.entityTranslucentCull(renderer.getTextureLocation(state)),
                LightCoordsUtil.pack(light, light), OverlayTexture.NO_OVERLAY, 0x7FFFFFFF, null, 0);
        pose.popPose();
    }

    private static boolean previewed(Player player, ItemStack wand) {
        return wand.getItem() instanceof WandItem && ModAbilities.isOn(wand, Ability.VOID_SHIFT)
                && !ModAbilities.hasOption(wand, Ability.VOID_SHIFT, ModAbilities.HIDE_PREVIEW);
    }

    /** A tiny pulsing piece of the end portal in the middle of every block an Eclipse Gate opened. */
    public static class EclipseGateRenderer implements BlockEntityRenderer<EclipseGateBlockEntity, EclipseGateRenderer.State> {

        private static final int PULSE_TICKS = 80;

        public static class State extends BlockEntityRenderState {
            float size;
        }

        public EclipseGateRenderer(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(EclipseGateBlockEntity gate, State state, float partialTicks, Vec3 camera,
                                       ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
            BlockEntityRenderer.super.extractRenderState(gate, state, partialTicks, camera, breakProgress);
            float time = gate.getLevel() == null ? 0 : Math.floorMod(gate.getLevel().getGameTime(), PULSE_TICKS) + partialTicks;
            state.size = 0.0234F + 0.0078F * Mth.sin(time / PULSE_TICKS * Mth.TWO_PI);
        }

        @Override
        public void submit(State state, PoseStack poseStack, SubmitNodeCollector submits, CameraRenderState camera) {
            float size = state.size;
            submits.submitCustomGeometry(poseStack, RenderTypes.endPortal(), (pose, buffer) -> cube(buffer, pose, 0.5F - size, 0.5F + size));
        }

        private static void cube(VertexConsumer buffer, PoseStack.Pose pose, float a, float b) {
            float[][] corners = {
                    {a, a, a}, {b, a, a}, {b, a, b}, {a, a, b}, // bottom
                    {a, b, a}, {a, b, b}, {b, b, b}, {b, b, a}, // top
                    {a, a, a}, {a, b, a}, {b, b, a}, {b, a, a}, // north
                    {b, a, b}, {b, b, b}, {a, b, b}, {a, a, b}, // south
                    {a, a, b}, {a, b, b}, {a, b, a}, {a, a, a}, // west
                    {b, a, a}, {b, b, a}, {b, b, b}, {b, a, b}, // east
            };
            for (float[] corner : corners) buffer.addVertex(pose, corner[0], corner[1], corner[2]);
        }
    }
}
