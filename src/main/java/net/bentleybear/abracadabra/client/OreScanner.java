package net.bentleybear.abracadabra.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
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

import org.joml.Vector3f;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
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
    private static final RenderPipeline XRAY_PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "pipeline/xray_lines"))
            .withVertexShader("core/rendertype_lines")
            .withFragmentShader("core/rendertype_lines")
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withPrimitiveTopology(PrimitiveTopology.LINES)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .build();

    public static final RenderType XRAY_LINES = RenderType.create("abracadabra_xray_lines",
            RenderSetup.nonOitBuilder(XRAY_PIPELINE).createRenderSetup());

    /** The window's normal line width. */
    public static float lineWidth() {
        return Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
    }

    /** Add the edges of {@code shape}, moved by (x, y, z), as lines. */
    public static void lines(VertexConsumer buffer, PoseStack.Pose pose, VoxelShape shape, double x, double y, double z, int color, float width) {
        Vector3f normal = new Vector3f();
        shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            normal.set((float) (x2 - x1), (float) (y2 - y1), (float) (z2 - z1)).normalize();
            buffer.addVertex(pose, (float) (x + x1), (float) (y + y1), (float) (z + z1)).setColor(color).setNormal(pose, normal).setLineWidth(width);
            buffer.addVertex(pose, (float) (x + x2), (float) (y + y2), (float) (z + z2)).setColor(color).setNormal(pose, normal).setLineWidth(width);
        });
    }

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

    /** The ores within {@code radius} blocks, nearest first, at most MAX_ORES. */
    private static List<BlockPos> findOres(Level level, BlockPos centre, int radius) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius), centre.offset(radius, radius, radius))) {
            if (level.getBlockState(pos).is(Tags.BlockItems.ORES.block())) found.add(pos.immutable());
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
        if (state.is(Tags.BlockItems.ORES_COAL.block())) return 0xFF404040;
        if (state.is(Tags.BlockItems.ORES_IRON.block())) return 0xFFD8AF93;
        if (state.is(Tags.BlockItems.ORES_COPPER.block())) return 0xFFE77C56;
        if (state.is(Tags.BlockItems.ORES_GOLD.block())) return 0xFFFFD83E;
        if (state.is(Tags.BlockItems.ORES_REDSTONE.block())) return 0xFFFF2020;
        if (state.is(Tags.BlockItems.ORES_LAPIS.block())) return 0xFF2050FF;
        if (state.is(Tags.BlockItems.ORES_DIAMOND.block())) return 0xFF4AEDD9;
        if (state.is(Tags.BlockItems.ORES_EMERALD.block())) return 0xFF17DD62;
        if (state.is(Tags.BlockItems.ORES_QUARTZ.block())) return 0xFFF0EBE4;
        if (state.is(Tags.BlockItems.ORES_NETHERITE_SCRAP.block())) return 0xFF8B5A4A;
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
    static void onSubmitGeometry(SubmitCustomGeometryEvent event) {
        if (SCANNED.isEmpty() && XRAY.isEmpty()) return;
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        SubmitNodeCollector submits = event.getSubmitNodeCollector();

        // Ore X-ray: the ore blocks themselves, drawn through walls.
        if (!XRAY.isEmpty()) {
            // Drawn through walls with no depth test, so whatever is drawn last ends up on top:
            // draw the farthest first so the closest ores cover them.
            List<Textured> ores = new ArrayList<>(XRAY);
            ores.sort(java.util.Comparator.comparingDouble((Textured ore) -> -ore.pos().distToCenterSqr(camera)));
            submits.submitCustomGeometry(event.getPoseStack(), RenderTypes.textSeeThrough(ores.getFirst().sprite().atlasLocation()), (pose, quads) -> {
                for (Textured ore : ores) {
                    cube(quads, pose, ore.sprite(), (float) (ore.pos().getX() - camera.x), (float) (ore.pos().getY() - camera.y),
                            (float) (ore.pos().getZ() - camera.z), 0xDCFFFFFF);
                }
            });
        }

        // Ore Scanner: coloured outlines, fading out over the last second.
        if (!SCANNED.isEmpty()) {
            List<Ore> ores = List.copyOf(SCANNED);
            int alpha = Math.min(255, ticksLeft * 255 / 20);
            float width = lineWidth();
            submits.submitCustomGeometry(event.getPoseStack(), XRAY_LINES, (pose, lines) -> {
                for (Ore ore : ores) {
                    BlockPos pos = ore.pos();
                    lines(lines, pose, BOX, pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z, ARGB.color(alpha, ore.color()), width);
                }
            });
        }
    }
}
