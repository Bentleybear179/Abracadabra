package net.bentleybear.abracadabra.client;

import java.util.Set;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.MiningAbilities;
import net.bentleybear.abracadabra.ability.ModAbilities;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * World overlays, as in Just Dire Things: the Hammer outlines every block it will
 * mine, and a Drops Teleport tool briefly outlines the inventory it was just bound to.
 */
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public final class AbilityOverlays {

    private AbilityOverlays() {
    }

    private static final int TARGET_COLOR = 0xFF33FFCC;

    private static float lineWidth() {
        return Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
    }

    /** Outline the whole hammer area around the block being looked at. */
    @SubscribeEvent
    static void onBlockOutline(ExtractBlockOutlineRenderStateEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isShiftKeyDown()) return;
        ItemStack tool = player.getMainHandItem();
        int hammer = ModAbilities.get(tool).setting(Ability.HAMMER);
        if (hammer <= 0 || !tool.isCorrectToolForDrops(event.getBlockState())) return;

        Level level = event.getLevel();
        Set<BlockPos> area = MiningAbilities.hammerArea(level, event.getBlockPos(), event.getHitResult().getDirection(), hammer, tool);
        area.remove(event.getBlockPos()); // vanilla draws that one
        if (area.isEmpty()) return;

        CollisionContext context = CollisionContext.of(player);
        event.addCustomRenderer((state, buffers, poseStack, translucentPass, levelState) -> {
            if (translucentPass) return false;
            Vec3 camera = levelState.cameraRenderState.pos;
            VertexConsumer lines = buffers.getBuffer(RenderTypes.lines());
            for (BlockPos pos : area) {
                ShapeRenderer.renderShape(poseStack, lines, level.getBlockState(pos).getShape(level, pos, context),
                        pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z, ARGB.black(102), lineWidth());
            }
            return false;
        });
    }

    /** How long the Drops Teleport target stays outlined after it is set, in ticks. */
    private static final int TARGET_SHOW_TICKS = 100;
    /** Slightly bigger than the block, so the outline doesn't flicker against its faces. */
    private static final VoxelShape TARGET_BOX = Shapes.box(-0.002, -0.002, -0.002, 1.002, 1.002, 1.002);

    private static String watchedTool = "";
    private static GlobalPos lastTarget;
    private static GlobalPos shownTarget;
    private static int showTicks;

    /** The held Drops Teleport tool's target, or null. */
    private static GlobalPos heldTarget(LocalPlayer player, InteractionHand hand) {
        ItemStack tool = player.getItemInHand(hand);
        return ModAbilities.isOn(tool, Ability.DROP_TELEPORT) ? tool.get(ModAbilities.DROP_TARGET.get()) : null;
    }

    /** Start showing the target when it changes on the same held tool (sneak-right-clicking an inventory). */
    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (showTicks > 0) showTicks--;
        InteractionHand hand = heldTarget(player, InteractionHand.MAIN_HAND) != null || heldTarget(player, InteractionHand.OFF_HAND) == null
                ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        GlobalPos target = heldTarget(player, hand);
        String tool = hand + ":" + player.getInventory().getSelectedSlot() + ":" + player.getItemInHand(hand).getItem();
        if (tool.equals(watchedTool) && target != null && !target.equals(lastTarget)) {
            shownTarget = target;
            showTicks = TARGET_SHOW_TICKS;
        }
        watchedTool = tool;
        lastTarget = target;
    }

    /** Outline the inventory a Drops Teleport tool was just bound to, fading out over the last second. */
    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || showTicks <= 0 || shownTarget == null
                || !shownTarget.dimension().equals(player.level().dimension())) return;

        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        BlockPos pos = shownTarget.pos();
        int alpha = Math.min(255, showTicks * 255 / 20);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        // Drawn through walls, so the target can be found from anywhere.
        ShapeRenderer.renderShape(event.getPoseStack(), buffers.getBuffer(OreScanner.XRAY_LINES), TARGET_BOX,
                pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z, ARGB.color(alpha, TARGET_COLOR), lineWidth() * 2);
        buffers.endBatch(OreScanner.XRAY_LINES);
    }
}
