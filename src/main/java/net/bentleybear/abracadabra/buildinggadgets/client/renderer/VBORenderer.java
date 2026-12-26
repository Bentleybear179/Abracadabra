package net.bentleybear.abracadabra.buildinggadgets.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetBuilding;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCopyPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCutPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetExchanger;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetDataClient;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import net.bentleybear.abracadabra.buildinggadgets.util.BuildingUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.FakeRenderingWorld;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.VectorHelper;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.BaseMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public class VBORenderer {
    private static ArrayList<StatePos> statePosCache;
    private static int sortCounter = 0;
    public static UUID copyPasteUUIDCache = UUID.randomUUID();
    private static FakeRenderingWorld fakeRenderingWorld;
    private static VBORenderer.FakeWorldTintAdapter fakeRenderingWorldTint;
    private static boolean isLargeRender = false;
    private static final ChunkSectionLayer[] LAYERS = ChunkSectionLayer.values();
    private static ModelBlockRenderer modelBlockRenderer;
    private static final Map<ChunkSectionLayer, PreviewMesh> layerCaches = new EnumMap<>(ChunkSectionLayer.class);
    private static final List<StagedVertexBuffer.ExecuteInfo> preparedMeshes = new ArrayList<>();
    private static @Nullable PreparedRenderType preparedType;
    private static final ByteBufferBuilder sortIndexScratch = new ByteBufferBuilder(262144);

    public static void clearByteBuffers() {
        for (PreviewMesh c : layerCaches.values()) {
            c.close();
        }

        layerCaches.clear();
        isLargeRender = false;
    }

    public static void buildRender(SubmitCustomGeometryEvent evt, Player player, ItemStack gadget) {
        BlockHitResult lookingAt = VectorHelper.getLookingAt(player, gadget);
        BlockPos anchorPos = GadgetNBT.getAnchorPos(gadget);
        BlockPos renderPos = anchorPos.equals(GadgetNBT.nullPos) ? lookingAt.getBlockPos() : anchorPos;
        BaseMode mode = GadgetNBT.getMode(gadget);
        GlobalPos boundTo = GadgetNBT.getBoundPos(gadget);
        if (boundTo != null && boundTo.dimension().equals(player.level().dimension())) {
            drawBoundBox(evt.getPoseStack(), evt.getSubmitNodeCollector(), boundTo.pos());
        }

        if (gadget.getItem() instanceof GadgetCopyPaste || gadget.getItem() instanceof GadgetCutPaste) {
            renderPos = renderPos.above();
            renderPos.offset(GadgetNBT.getRelativePaste(gadget));
            if (mode.getId().getPath().equals("copy") || mode.getId().getPath().equals("cut")) {
                drawCopyBox(evt.getPoseStack(), evt.getSubmitNodeCollector(), gadget, mode.getId().getPath());
                return;
            }
        }

        if (shouldUpdateRender(player, gadget)) {
            generateRender(player.level(), renderPos, gadget, 0.5F);
        }
    }

    public static boolean shouldUpdateRender(Player player, ItemStack gadget) {
        BaseMode mode = GadgetNBT.getMode(gadget);
        BlockHitResult lookingAt = VectorHelper.getLookingAt(player, gadget);
        BlockPos anchorPos = GadgetNBT.getAnchorPos(gadget);
        BlockPos renderPos = anchorPos.equals(GadgetNBT.nullPos) ? lookingAt.getBlockPos() : anchorPos;
        UUID gadgetUUID = GadgetNBT.getUUID(gadget);
        if (gadget.getItem() instanceof GadgetBuilding || gadget.getItem() instanceof GadgetExchanger) {
            if (player.level().getBlockState(renderPos).isAir()) {
                return false;
            }

            BlockState renderBlockState = GadgetNBT.getGadgetBlockState(gadget);
            if (renderBlockState.isAir()) {
                return false;
            }

            ArrayList<StatePos> buildList = mode.collect(lookingAt.getDirection(), player, renderPos, renderBlockState);
            FakeRenderingWorld tempWorld = new FakeRenderingWorld(player.level(), buildList, renderPos);
            if (fakeRenderingWorld != null && fakeRenderingWorld.positions.equals(tempWorld.positions)) {
                return false;
            }

            statePosCache = buildList;
            copyPasteUUIDCache = UUID.randomUUID();
            return true;
        } else {
            if (!(gadget.getItem() instanceof GadgetCopyPaste) && !(gadget.getItem() instanceof GadgetCutPaste)) {
                return false;
            }

            renderPos = renderPos.above();
            renderPos.offset(GadgetNBT.getRelativePaste(gadget));
            if (!mode.getId().getPath().equals("paste")) {
                return true;
            }

            if (!GadgetDataClient.isClientUpToDate(gadget)) {
                return false;
            }

            UUID BGClientUUID = GadgetDataClient.getCopyUUID(gadgetUUID);
            if (BGClientUUID != null && copyPasteUUIDCache.equals(BGClientUUID)) {
                return false;
            }

            copyPasteUUIDCache = BGClientUUID;
            statePosCache = GadgetDataClient.getLookupFromUUID(gadgetUUID);
            return true;
        }
    }

    public static void generateRender(Level level, BlockPos renderPos, ItemStack gadget, float transparency) {
        boolean isExchanging = gadget.getItem() instanceof BaseGadget && GadgetNBT.getMode(gadget).isExchanging;
        if (statePosCache != null && !statePosCache.isEmpty()) {
            fakeRenderingWorld = new FakeRenderingWorld(level, statePosCache, renderPos);
            fakeRenderingWorldTint = new VBORenderer.FakeWorldTintAdapter(fakeRenderingWorld, level);
            PoseStack matrix = new PoseStack();
            if (modelBlockRenderer == null) {
                modelBlockRenderer = new ModelBlockRenderer(true, false, Minecraft.getInstance().getBlockColors());
            }

            RandomSource random = RandomSource.create();
            clearByteBuffers();
            isLargeRender = statePosCache.size() > 50000;
            PreviewMesh.Builder builders = new PreviewMesh.Builder();
            float alpha = transparency;
            float exchangerInset = isExchanging ? -5.0E-4F : 0.0F;
            float exchangerScale = isExchanging ? 1.001F : 1.0F;

            for (StatePos pos : statePosCache) {
                BlockState renderState = fakeRenderingWorld.getBlockStateWithoutReal(pos.pos);
                if (!renderState.isAir()) {
                    float px = pos.pos.getX() + exchangerInset;
                    float py = pos.pos.getY() + exchangerInset;
                    float pz = pos.pos.getZ() + exchangerInset;
                    if (!renderState.getFluidState().isEmpty()) {
                        matrix.pushPose();
                        matrix.translate(px, py, pz);
                        RenderFluidBlock.renderFluidBlock(
                            renderState,
                            level,
                            pos.pos.offset(renderPos).above(255),
                            matrix,
                            new VBORenderer.AlphaAppliedConsumer(builders.layer(ChunkSectionLayer.TRANSLUCENT), alpha),
                            false
                        );
                        matrix.popPose();
                    } else {
                        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(renderState);
                        long seed = renderState.getSeed(pos.pos.offset(renderPos));
                        BlockQuadOutput out = (qx, qy, qz, quad, inst) -> builders.putQuad(qx, qy, qz, exchangerScale, alpha, quad, inst);

                        try {
                            modelBlockRenderer.tesselateBlock(out, px, py, pz, fakeRenderingWorldTint, pos.pos.offset(renderPos).above(255), renderState, model, seed);
                        } catch (Exception var27) {
                        }
                    }
                }
            }

            Vec3 projectedView = Minecraft.getInstance().gameRenderer.mainCamera().position();
            Vec3 subtracted = projectedView.subtract(renderPos.getX(), renderPos.getY(), renderPos.getZ());
            Vector3f sortPos = new Vector3f((float)subtracted.x, (float)subtracted.y, (float)subtracted.z);
            VertexSorting sorting = VertexSorting.byDistance(v -> -sortPos.distanceSquared(v));
            builders.upload(layerCaches, sortIndexScratch, layer -> sorting);
        }
    }

    public static void drawCopyBox(PoseStack matrix, SubmitNodeCollector submits, ItemStack gadget, String mode) {
        Vec3 projectedView = Minecraft.getInstance().gameRenderer.mainCamera().position();
        matrix.pushPose();
        matrix.translate(-projectedView.x(), -projectedView.y(), -projectedView.z());
        BlockPos start = GadgetNBT.getCopyStartPos(gadget);
        BlockPos end = GadgetNBT.getCopyEndPos(gadget);
        Color color = mode.equals("copy") ? Color.GREEN : Color.RED;
        MyRenderMethods.renderCopy(matrix, start, end, color, submits);
        matrix.popPose();
    }

    public static void drawBoundBox(PoseStack matrix, SubmitNodeCollector submits, BlockPos blockPos) {
        Vec3 projectedView = Minecraft.getInstance().gameRenderer.mainCamera().position();
        matrix.pushPose();
        matrix.translate(-projectedView.x(), -projectedView.y(), -projectedView.z());
        Color color = Color.BLUE;
        MyRenderMethods.renderCopy(matrix, blockPos, blockPos, color, submits);
        matrix.popPose();
    }

    public static boolean isModelRender(BlockState state) {
        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(), parts);

        for (BlockStateModelPart part : parts) {
            for (Direction d : Direction.values()) {
                if (!part.getQuads(d).isEmpty()) {
                    return true;
                }
            }

            if (!part.getQuads(null).isEmpty()) {
                return true;
            }
        }

        return false;
    }

    /** Gets this frame's preview ready. {@link #draw} then draws it with the world's see-through blocks. */
    public static void drawRender(SubmitCustomGeometryEvent evt, Player player, ItemStack gadget) {
        if (!layerCaches.isEmpty() && statePosCache != null) {
            Vec3 projectedView = Minecraft.getInstance().gameRenderer.mainCamera().position();
            BlockHitResult lookingAt = VectorHelper.getLookingAt(player, gadget);
            BlockPos anchorPos = GadgetNBT.getAnchorPos(gadget);
            BlockPos renderPos = anchorPos.equals(GadgetNBT.nullPos) ? lookingAt.getBlockPos() : anchorPos;
            BlockState lookingAtState = player.level().getBlockState(renderPos);
            if ((!lookingAtState.isAir() || !anchorPos.equals(GadgetNBT.nullPos)) && !lookingAtState.getBlock().equals(Registration.RenderBlock.get())) {
                ArrayList<StatePos> buildList = new ArrayList<>();
                BaseMode mode = GadgetNBT.getMode(gadget);
                if (!(gadget.getItem() instanceof GadgetBuilding) && !(gadget.getItem() instanceof GadgetExchanger)) {
                    if (gadget.getItem() instanceof GadgetCopyPaste || gadget.getItem() instanceof GadgetCutPaste) {
                        if (mode.getId().getPath().equals("copy") || mode.getId().getPath().equals("cut")) {
                            return;
                        }

                        if (!GadgetNBT.hasCopyUUID(gadget) || !copyPasteUUIDCache.equals(GadgetNBT.getCopyUUID(gadget))) {
                            return;
                        }

                        renderPos = renderPos.above().offset(GadgetNBT.getRelativePaste(gadget));
                    }
                } else {
                    BlockState renderBlockState = GadgetNBT.getGadgetBlockState(gadget);
                    if (renderBlockState.isAir()) {
                        return;
                    }

                    buildList = mode.collect(lookingAt.getDirection(), player, renderPos, renderBlockState);
                    if (buildList.isEmpty()) {
                        return;
                    }
                }

                int sortFrequency = isLargeRender ? 100 : 20;
                if (sortCounter > sortFrequency) {
                    sortAll(renderPos);
                    sortCounter = 0;
                } else {
                    sortCounter++;
                }

                Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
                modelViewStack.pushMatrix();
                modelViewStack.translate(
                    (float)(-projectedView.x() + renderPos.getX()), (float)(-projectedView.y() + renderPos.getY()), (float)(-projectedView.z() + renderPos.getZ())
                );

                try {
                    preparedType = OurRenderTypes.RenderBlock.prepare();
                } finally {
                    modelViewStack.popMatrix();
                }

                for (ChunkSectionLayer layer : LAYERS) {
                    PreviewMesh mesh = layerCaches.get(layer);
                    if (mesh != null) {
                        preparedMeshes.add(mesh.executeInfo());
                    }
                }

                boolean hasBound = GadgetNBT.getBoundPos(gadget) != null;
                BlockState renderBlockState = GadgetNBT.getGadgetBlockState(gadget);
                if ((gadget.getItem() instanceof GadgetBuilding || gadget.getItem() instanceof GadgetExchanger)
                    && !player.isCreative()
                    && !hasBound
                    && renderBlockState.getFluidState().isEmpty()) {
                    ItemStack findStack = GadgetUtils.getItemForBlock(renderBlockState, player.level(), BlockPos.ZERO, player);
                    int availableItems = BuildingUtils.countItemStacks(player, findStack);
                    int energyStored = BuildingUtils.getEnergyStored(gadget);
                    int energyCost = BuildingUtils.getEnergyCost(gadget);
                    PoseStack matrix = evt.getPoseStack();
                    List<BlockPos> missing = new ArrayList<>();

                    for (StatePos statePos : buildList) {
                        if (availableItems <= 0 || energyStored < energyCost) {
                            missing.add(statePos.pos);
                        }

                        availableItems--;
                        energyStored -= energyCost;
                    }

                    if (!missing.isEmpty()) {
                        matrix.pushPose();
                        matrix.translate(-projectedView.x(), -projectedView.y(), -projectedView.z());
                        matrix.translate(renderPos.getX(), renderPos.getY(), renderPos.getZ());
                        evt.getSubmitNodeCollector().submitCustomGeometry(matrix, OurRenderTypes.MissingBlockOverlay, (pose, builder) -> {
                            for (BlockPos pos : missing) {
                                MyRenderMethods.renderBoxSolid(pose.pose(), builder, pos, 1.0F, 0.0F, 0.0F, 0.35F);
                            }
                        });
                        matrix.popPose();
                    }
                }
            }
        }
    }

    /** Forgets the last frame's preview, in case there isn't one in this frame. */
    public static void startFrame() {
        preparedType = null;
        preparedMeshes.clear();
    }

    public static void draw(RenderPass renderPass, @Nullable OitStage stage) {
        if (preparedType == null) return;
        for (StagedVertexBuffer.ExecuteInfo mesh : preparedMeshes) {
            if (stage == null) {
                preparedType.drawFromBuffer(mesh, renderPass);
            } else {
                preparedType.drawFromBufferOit(mesh, stage, renderPass);
            }
        }
    }

    public static void sortAll(BlockPos lookingAt) {
        if (!layerCaches.isEmpty()) {
            Vec3 projectedView = Minecraft.getInstance().gameRenderer.mainCamera().position();
            Vec3 subtracted = projectedView.subtract(lookingAt.getX(), lookingAt.getY(), lookingAt.getZ());
            Vector3f sortPos = new Vector3f((float)subtracted.x, (float)subtracted.y, (float)subtracted.z);
            VertexSorting sorting = VertexSorting.byDistance(v -> -sortPos.distanceSquared(v));

            for (PreviewMesh mesh : layerCaches.values()) {
                mesh.sort(sortIndexScratch, sorting);
            }
        }
    }

    private static final class AlphaAppliedConsumer extends VertexConsumerWrapper {
        private final float alpha;

        AlphaAppliedConsumer(VertexConsumer parent, float alpha) {
            super(parent);
            this.alpha = alpha;
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlayCoords, int lightCoords, float nx, float ny, float nz) {
            this.parent.addVertex(x, y, z, ARGB.color(this.alpha, color), u, v, overlayCoords, lightCoords, nx, ny, nz);
        }
    }

    static final class FakeWorldTintAdapter implements BlockAndTintGetter {
        private final FakeRenderingWorld fake;
        private final ClientLevel real;

        FakeWorldTintAdapter(FakeRenderingWorld fake, Level real) {
            this.fake = fake;
            this.real = (ClientLevel)real;
        }

        @Override
        public CardinalLighting cardinalLighting() {
            return CardinalLighting.DEFAULT;
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver color) {
            return this.real.getBlockTint(pos, color);
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return this.fake.getBlockEntity(pos);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return this.fake.getBlockState(pos);
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return this.fake.getFluidState(pos);
        }

        @Override
        public int getHeight() {
            return this.real.getHeight();
        }

        @Override
        public int getMinY() {
            return this.real.getMinY();
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return this.real.getLightEngine();
        }
    }
}
