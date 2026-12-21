package net.bentleybear.abracadabra.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.Tags;

/**
 * Ore Scanner and Ore X-ray: outline every ore around the player through walls for a
 * while, coloured by ore. Also provides the see-through line type.
 */
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public final class OreScanner {

    private OreScanner() {
    }

    /** Lines drawn on top of everything, so they show through walls. */
    private static final RenderPipeline XRAY_PIPELINE = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "pipeline/xray_lines"))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .build();

    public static final RenderType XRAY_LINES = RenderType.create("abracadabra_xray_lines",
            RenderSetup.builder(XRAY_PIPELINE).setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup());

    /** Most ores outlined at once, nearest first, so huge scans stay smooth. */
    private static final int MAX_ORES = 2000;
    private static final VoxelShape BOX = Shapes.box(0.05, 0.05, 0.05, 0.95, 0.95, 0.95);

    private record Ore(BlockPos pos, int color) {
    }

    private static final List<Ore> ORES = new ArrayList<>();
    private static int ticksLeft;

    @SubscribeEvent
    static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(XRAY_PIPELINE);
    }

    /** Finds the ores within {@code radius} blocks and shows them for {@code ticks}. */
    public static void start(Player player, int radius, int ticks) {
        Level level = player.level();
        BlockPos centre = player.blockPosition();
        List<Ore> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius), centre.offset(radius, radius, radius))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Tags.Blocks.ORES)) {
                found.add(new Ore(pos.immutable(), color(state)));
            }
        }
        found.sort((a, b) -> Double.compare(a.pos().distSqr(centre), b.pos().distSqr(centre)));
        ORES.clear();
        ORES.addAll(found.subList(0, Math.min(MAX_ORES, found.size())));
        ticksLeft = ticks;
    }

    /** A colour for each common ore; other (modded) ores are magenta. */
    private static int color(BlockState state) {
        if (state.is(Tags.Blocks.ORES_COAL)) return 0xFF404040;
        if (state.is(Tags.Blocks.ORES_IRON)) return 0xFFD8AF93;
        if (state.is(Tags.Blocks.ORES_COPPER)) return 0xFFE77C56;
        if (state.is(Tags.Blocks.ORES_GOLD)) return 0xFFFFD83E;
        if (state.is(Tags.Blocks.ORES_REDSTONE)) return 0xFFFF2020;
        if (state.is(Tags.Blocks.ORES_LAPIS)) return 0xFF2050FF;
        if (state.is(Tags.Blocks.ORES_DIAMOND)) return 0xFF4AEDD9;
        if (state.is(Tags.Blocks.ORES_EMERALD)) return 0xFF17DD62;
        if (state.is(Tags.Blocks.ORES_QUARTZ)) return 0xFFF0EBE4;
        if (state.is(Tags.Blocks.ORES_NETHERITE_SCRAP)) return 0xFF8B5A4A;
        return 0xFFFF40FF;
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (ticksLeft > 0 && --ticksLeft == 0) ORES.clear();
    }

    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        if (ORES.isEmpty()) return;
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        int alpha = Math.min(255, ticksLeft * 255 / 20);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(XRAY_LINES);
        float width = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
        for (Ore ore : ORES) {
            BlockPos pos = ore.pos();
            ShapeRenderer.renderShape(event.getPoseStack(), lines, BOX, pos.getX() - camera.x, pos.getY() - camera.y,
                    pos.getZ() - camera.z, ARGB.color(alpha, ore.color()), width);
        }
        buffers.endBatch(XRAY_LINES);
    }
}
