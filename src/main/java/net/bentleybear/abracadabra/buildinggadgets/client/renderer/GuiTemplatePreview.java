package net.bentleybear.abracadabra.buildinggadgets.client.renderer;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.bentleybear.abracadabra.buildinggadgets.util.FakeRenderingWorld;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3x2f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public class GuiTemplatePreview extends PictureInPictureRenderer<GuiTemplatePreview.State> {
    private static final ChunkSectionLayer[] LAYERS = ChunkSectionLayer.values();
    private @Nullable ArrayList<StatePos> cachedList;
    private @Nullable UUID cachedUuid;
    private float cachedCenterX;
    private float cachedCenterY;
    private float cachedCenterZ;
    private float cachedRadius;
    private final Map<ChunkSectionLayer, PreviewMesh> layerCaches = new EnumMap<>(ChunkSectionLayer.class);
    private final ByteBufferBuilder sortIndexScratch = new ByteBufferBuilder(131072);
    private final ProjectionMatrixBuffer projectionMatrixBuffer = new ProjectionMatrixBuffer("BG template preview");
    private final Projection projection = new Projection();
    private @Nullable ModelBlockRenderer modelBlockRenderer;

    @Override
    public Class<GuiTemplatePreview.State> getRenderStateClass() {
        return GuiTemplatePreview.State.class;
    }

    @Override
    protected String getTextureLabel() {
        return "building gadgets template preview";
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    public boolean canBeReusedFor(GuiTemplatePreview.State state, int textureWidth, int textureHeight) {
        return super.canBeReusedFor(state, textureWidth, textureHeight);
    }

    protected void renderToTexture(GuiTemplatePreview.State state, PoseStack poseStack, SubmitNodeCollector submits) {
        if (state.statePosList != this.cachedList || !Objects.equals(state.templateUuid, this.cachedUuid)) {
            this.rebuildCache(state);
        }

        if (!this.layerCaches.isEmpty()) {
            int texW = (state.x1() - state.x0()) * state.guiScale;
            int texH = (state.y1() - state.y0()) * state.guiScale;
            RenderSystem.backupProjectionMatrix();
            this.projection.setupPerspective(0.05F, 1000.0F, 60.0F, texW, texH);
            RenderSystem.setProjectionMatrix(this.projectionMatrixBuffer.getBuffer(this.projection), ProjectionType.PERSPECTIVE);
            poseStack.setIdentity();
            float cameraDistance = Math.max(1.0F, this.cachedRadius * 2.5F - state.zoom * 0.01F);
            poseStack.translate(state.panX * 0.01F, -state.panY * 0.01F, -cameraDistance);
            poseStack.rotate(new Quaternionf().setAngleAxis(state.rotX * (float) Math.PI / 180.0F, 1.0F, 0.0F, 0.0F));
            poseStack.rotate(new Quaternionf().setAngleAxis(state.rotY * (float) Math.PI / 180.0F, 0.0F, 1.0F, 0.0F));
            poseStack.translate(-this.cachedCenterX, -this.cachedCenterY, -this.cachedCenterZ);
            Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
            modelViewStack.pushMatrix();
            modelViewStack.mul(poseStack.last().pose());

            try {
                PreparedRenderType type = OurRenderTypes.RenderBlock.prepare();
                List<StagedVertexBuffer.ExecuteInfo> meshes = new ArrayList<>();
                for (ChunkSectionLayer layer : LAYERS) {
                    PreviewMesh mesh = this.layerCaches.get(layer);
                    if (mesh != null) {
                        meshes.add(mesh.executeInfo());
                    }
                }

                try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
                        .createRenderPass(() -> "Gadget template preview", RenderPassLayouts.COLOR_DEPTH, this.textureView, this.depthTextureView)) {
                    for (StagedVertexBuffer.ExecuteInfo mesh : meshes) {
                        type.drawFromBuffer(mesh, pass);
                    }
                }
            } finally {
                modelViewStack.popMatrix();
                RenderSystem.restoreProjectionMatrix();
            }
        }
    }

    private void rebuildCache(GuiTemplatePreview.State state) {
        this.clearCache();
        ArrayList<StatePos> list = state.statePosList;
        if (list != null && !list.isEmpty()) {
            Level level = Minecraft.getInstance().level;
            if (level != null) {
                if (this.modelBlockRenderer == null) {
                    this.modelBlockRenderer = new ModelBlockRenderer(true, false, Minecraft.getInstance().getBlockColors());
                }

                int minX = Integer.MAX_VALUE;
                int minY = Integer.MAX_VALUE;
                int minZ = Integer.MAX_VALUE;
                int maxX = Integer.MIN_VALUE;
                int maxY = Integer.MIN_VALUE;
                int maxZ = Integer.MIN_VALUE;

                for (StatePos sp : list) {
                    BlockPos p = sp.pos;
                    if (p.getX() < minX) {
                        minX = p.getX();
                    }

                    if (p.getY() < minY) {
                        minY = p.getY();
                    }

                    if (p.getZ() < minZ) {
                        minZ = p.getZ();
                    }

                    if (p.getX() > maxX) {
                        maxX = p.getX();
                    }

                    if (p.getY() > maxY) {
                        maxY = p.getY();
                    }

                    if (p.getZ() > maxZ) {
                        maxZ = p.getZ();
                    }
                }

                this.cachedCenterX = (minX + maxX) * 0.5F + 0.5F;
                this.cachedCenterY = (minY + maxY) * 0.5F + 0.5F;
                this.cachedCenterZ = (minZ + maxZ) * 0.5F + 0.5F;
                float dx = maxX - minX + 1;
                float dy = maxY - minY + 1;
                float dz = maxZ - minZ + 1;
                this.cachedRadius = 0.5F * (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
                BlockPos renderOrigin = BlockPos.ZERO;
                FakeRenderingWorld fake = new FakeRenderingWorld(level, list, renderOrigin);
                VBORenderer.FakeWorldTintAdapter levelAdapter = new VBORenderer.FakeWorldTintAdapter(fake, level);
                PreviewMesh.Builder builders = new PreviewMesh.Builder();

                for (StatePos pos : list) {
                    BlockState renderState = fake.getBlockState(pos.pos);
                    if (!renderState.isAir()) {
                        if (!renderState.getFluidState().isEmpty()) {
                            PoseStack fluidMatrix = new PoseStack();
                            fluidMatrix.translate(pos.pos.getX(), pos.pos.getY(), pos.pos.getZ());
                            RenderFluidBlock.renderFluidBlock(renderState, level, pos.pos.above(255), fluidMatrix, builders.layer(ChunkSectionLayer.TRANSLUCENT), false);
                        } else {
                            BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(renderState);
                            long seed = renderState.getSeed(pos.pos);
                            float px = pos.pos.getX();
                            float py = pos.pos.getY();
                            float pz = pos.pos.getZ();
                            BlockQuadOutput out = (qx, qy, qz, quad, inst) -> builders.putQuad(qx, qy, qz, 1.0F, 1.0F, quad, inst);

                            try {
                                this.modelBlockRenderer.tesselateBlock(out, px, py, pz, levelAdapter, pos.pos.above(255), renderState, model, seed);
                            } catch (Exception var31) {
                            }
                        }
                    }
                }

                Vector3f sortOrigin = new Vector3f(this.cachedCenterX, this.cachedCenterY, this.cachedCenterZ);
                VertexSorting sorting = VertexSorting.byDistance(v -> sortOrigin.distanceSquared(v));
                builders.upload(this.layerCaches, this.sortIndexScratch, layer -> layer == ChunkSectionLayer.TRANSLUCENT ? sorting : null);
                this.cachedList = list;
                this.cachedUuid = state.templateUuid;
            }
        } else {
            this.cachedList = list;
            this.cachedUuid = state.templateUuid;
        }
    }

    private void clearCache() {
        for (PreviewMesh c : this.layerCaches.values()) {
            c.close();
        }

        this.layerCaches.clear();
    }

    @Override
    public void close() {
        this.clearCache();
        this.sortIndexScratch.close();
        this.projectionMatrixBuffer.close();
        super.close();
    }

    public static final class State implements PictureInPictureRenderState {
        public final int x0;
        public final int y0;
        public final int x1;
        public final int y1;
        public final float scale;
        public final Matrix3x2f pose;
        public final @Nullable ScreenRectangle scissorArea;
        public final @Nullable ScreenRectangle bounds;
        public final float rotX;
        public final float rotY;
        public final float zoom;
        public final float panX;
        public final float panY;
        public final int guiScale;
        public final @Nullable UUID templateUuid;
        public final @Nullable ArrayList<StatePos> statePosList;

        public State(
            int x0,
            int y0,
            int x1,
            int y1,
            Matrix3x2f pose,
            @Nullable ScreenRectangle scissorArea,
            int guiScale,
            float rotX,
            float rotY,
            float zoom,
            float panX,
            float panY,
            @Nullable UUID templateUuid,
            @Nullable ArrayList<StatePos> statePosList
        ) {
            this.x0 = x0;
            this.y0 = y0;
            this.x1 = x1;
            this.y1 = y1;
            this.scale = 1.0F;
            this.pose = pose;
            this.scissorArea = scissorArea;
            this.bounds = PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea);
            this.guiScale = guiScale;
            this.rotX = rotX;
            this.rotY = rotY;
            this.zoom = zoom;
            this.panX = panX;
            this.panY = panY;
            this.templateUuid = templateUuid;
            this.statePosList = statePosList;
        }

        @Override
        public int x0() {
            return this.x0;
        }

        @Override
        public int x1() {
            return this.x1;
        }

        @Override
        public int y0() {
            return this.y0;
        }

        @Override
        public int y1() {
            return this.y1;
        }

        @Override
        public float scale() {
            return this.scale;
        }

        public Matrix3x2f pose() {
            return this.pose;
        }

        @Override
        public @Nullable ScreenRectangle scissorArea() {
            return this.scissorArea;
        }

        @Override
        public @Nullable ScreenRectangle bounds() {
            return this.bounds;
        }
    }
}
