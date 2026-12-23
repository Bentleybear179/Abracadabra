package net.bentleybear.abracadabra.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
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
 * Ore Scanner outlines every ore around the player through walls for a while, coloured
 * by ore. Ore X-ray, while switched on, shows the ore blocks themselves through walls.
 * Also provides the see-through line type.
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

    private record Textured(BlockPos pos, TextureAtlasSprite sprite) {
    }

    /** Ore Scanner: outlined for a while after the key is pressed. */
    private static final List<Ore> SCANNED = new ArrayList<>();
    private static int ticksLeft;

    /** Ore X-ray: textured ores, kept up to date while the held pickaxe has it switched on. */
    private static final int XRAY_RADIUS = 24;
    private static final List<Textured> XRAY = new ArrayList<>();
    private static BlockPos xrayCentre;
    private static int xrayAge;

    @SubscribeEvent
    static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(XRAY_PIPELINE);
    }

    /** The ores within {@code radius} blocks, nearest first, at most MAX_ORES. */
    private static List<BlockPos> findOres(Level level, BlockPos centre, int radius) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius), centre.offset(radius, radius, radius))) {
            if (level.getBlockState(pos).is(Tags.Blocks.ORES)) found.add(pos.immutable());
        }
        found.sort((a, b) -> Double.compare(a.distSqr(centre), b.distSqr(centre)));
        return found.subList(0, Math.min(MAX_ORES, found.size()));
    }

    /** Ore Scanner: outline the ores within {@code radius} blocks for {@code ticks}. */
    public static void start(Player player, int radius, int ticks) {
        SCANNED.clear();
        for (BlockPos pos : findOres(player.level(), player.blockPosition(), radius)) {
            SCANNED.add(new Ore(pos, color(player.level().getBlockState(pos))));
        }
        ticksLeft = ticks;
    }

    /** Ore X-ray is on while the held pickaxe has it switched on. */
    private static boolean xrayOn(Player player) {
        return ModAbilities.isOn(player.getMainHandItem(), Ability.ORE_XRAY);
    }

    /** Rescans every few seconds, or sooner after moving a few blocks, so mined ores disappear and new ones show. */
    private static void updateXray(Player player) {
        BlockPos centre = player.blockPosition();
        if (xrayCentre != null && ++xrayAge < 60 && xrayCentre.distSqr(centre) < 16) return;
        xrayCentre = centre;
        xrayAge = 0;
        var models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        XRAY.clear();
        for (BlockPos pos : findOres(player.level(), centre, XRAY_RADIUS)) {
            XRAY.add(new Textured(pos, models.getParticleMaterial(player.level().getBlockState(pos)).sprite()));
        }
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

    /** The six faces of a block at (x, y, z), each showing the whole sprite, wound to face outwards. */
    private static void cube(VertexConsumer quads, PoseStack.Pose pose, TextureAtlasSprite sprite, float x, float y, float z, int color) {
        float[][] corners = {
                {0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1}, // bottom
                {0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}, // top
                {0, 0, 0}, {0, 1, 0}, {1, 1, 0}, {1, 0, 0}, // north
                {1, 0, 1}, {1, 1, 1}, {0, 1, 1}, {0, 0, 1}, // south
                {0, 0, 1}, {0, 1, 1}, {0, 1, 0}, {0, 0, 0}, // west
                {1, 0, 0}, {1, 1, 0}, {1, 1, 1}, {1, 0, 1}, // east
        };
        float[][] uv = {{sprite.getU0(), sprite.getV1()}, {sprite.getU0(), sprite.getV0()}, {sprite.getU1(), sprite.getV0()}, {sprite.getU1(), sprite.getV1()}};
        for (int i = 0; i < corners.length; i++) {
            float[] c = corners[i];
            float[] t = uv[i % 4];
            quads.addVertex(pose, x + c[0], y + c[1], z + c[2]).setColor(color).setUv(t[0], t[1]).setLight(LightCoordsUtil.FULL_BRIGHT);
        }
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (ticksLeft > 0 && --ticksLeft == 0) SCANNED.clear();
        Player player = Minecraft.getInstance().player;
        if (player != null && xrayOn(player)) {
            updateXray(player);
        } else if (!XRAY.isEmpty() || xrayCentre != null) {
            XRAY.clear();
            xrayCentre = null;
        }
    }

    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        if (SCANNED.isEmpty() && XRAY.isEmpty()) return;
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();

        // Ore X-ray: the ore blocks themselves, drawn through walls.
        if (!XRAY.isEmpty()) {
            RenderType blocks = RenderTypes.textSeeThrough(XRAY.getFirst().sprite().atlasLocation());
            VertexConsumer quads = buffers.getBuffer(blocks);
            PoseStack.Pose pose = event.getPoseStack().last();
            for (Textured ore : XRAY) {
                cube(quads, pose, ore.sprite(), (float) (ore.pos().getX() - camera.x), (float) (ore.pos().getY() - camera.y),
                        (float) (ore.pos().getZ() - camera.z), 0xDCFFFFFF);
            }
            buffers.endBatch(blocks);
        }

        // Ore Scanner: coloured outlines, fading out over the last second.
        if (!SCANNED.isEmpty()) {
            int alpha = Math.min(255, ticksLeft * 255 / 20);
            float width = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
            VertexConsumer lines = buffers.getBuffer(XRAY_LINES);
            for (Ore ore : SCANNED) {
                BlockPos pos = ore.pos();
                ShapeRenderer.renderShape(event.getPoseStack(), lines, BOX, pos.getX() - camera.x, pos.getY() - camera.y,
                        pos.getZ() - camera.z, ARGB.color(alpha, ore.color()), width);
            }
            buffers.endBatch(XRAY_LINES);
        }
    }
}
