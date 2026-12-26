package net.bentleybear.abracadabra.buildinggadgets.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.CompactVectorArray;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.ARGB;

import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.nio.ByteBuffer;
import java.util.EnumMap;
import java.util.Map;

/** The blocks of a preview, kept on the graphics card, because there can be hundreds of thousands of them. */
final class PreviewMesh implements AutoCloseable {
    private final GpuBuffer vertexBuffer;
    private final int indexCount;
    private final MeshData.@Nullable SortState sortState;
    private @Nullable GpuBuffer sortedIndexBuffer;

    private PreviewMesh(GpuBuffer vertexBuffer, int indexCount, MeshData.@Nullable SortState sortState) {
        this.vertexBuffer = vertexBuffer;
        this.indexCount = indexCount;
        this.sortState = sortState;
    }

    void sort(ByteBufferBuilder scratch, VertexSorting sorting) {
        if (this.sortState == null) return;
        try (ByteBufferBuilder.Result result = this.sortState.buildSortedIndexBuffer(scratch, sorting)) {
            if (result == null) return;
            ByteBuffer bytes = result.byteBuffer();
            int needed = bytes.remaining();
            if (this.sortedIndexBuffer != null && this.sortedIndexBuffer.size() >= needed) {
                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.sortedIndexBuffer.slice(0L, needed), bytes);
            } else {
                if (this.sortedIndexBuffer != null) this.sortedIndexBuffer.close();
                this.sortedIndexBuffer = RenderSystem.getDevice().createBuffer(() -> "Gadget preview IBO", GpuBuffer.USAGE_INDEX | GpuBuffer.USAGE_COPY_DST, bytes);
            }
        }
    }

    /** Call this before the render pass starts, because it can make the shared index buffer grow. */
    StagedVertexBuffer.ExecuteInfo executeInfo() {
        IndexType indexType;
        if (this.sortedIndexBuffer != null) {
            indexType = this.sortState.indexType();
        } else {
            RenderSystem.AutoStorageIndexBuffer auto = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
            auto.getBuffer(this.indexCount);
            indexType = auto.type();
        }
        return new StagedVertexBuffer.ExecuteInfo(this.vertexBuffer, this.sortedIndexBuffer, indexType, 0, 0, this.indexCount, PrimitiveTopology.QUADS);
    }

    @Override
    public void close() {
        this.vertexBuffer.close();
        if (this.sortedIndexBuffer != null) {
            this.sortedIndexBuffer.close();
            this.sortedIndexBuffer = null;
        }
    }

    /** Collects a preview's quads by layer. */
    static final class Builder {
        private final Map<ChunkSectionLayer, ByteBufferBuilder> bytes = new EnumMap<>(ChunkSectionLayer.class);
        private final Map<ChunkSectionLayer, BufferBuilder> builders = new EnumMap<>(ChunkSectionLayer.class);

        BufferBuilder layer(ChunkSectionLayer layer) {
            return this.builders.computeIfAbsent(layer, key -> {
                ByteBufferBuilder buffer = new ByteBufferBuilder(DefaultVertexFormat.BLOCK.getVertexSize() * 1024);
                this.bytes.put(key, buffer);
                return new BufferBuilder(buffer, PrimitiveTopology.QUADS, DefaultVertexFormat.BLOCK);
            });
        }

        void putQuad(float x, float y, float z, float scale, float alpha, BakedQuad quad, QuadInstance instance) {
            VertexConsumer consumer = this.layer(quad.materialInfo().layer());
            Vector3fc normal = quad.direction().getUnitVec3f();
            int lightEmission = quad.materialInfo().lightEmission();
            int tint = instance.getColor();
            for (int vertex = 0; vertex < 4; vertex++) {
                Vector3fc position = quad.position(vertex);
                long packedUv = quad.packedUV(vertex);
                int color = ARGB.scaleRGB(ARGB.multiply(tint, quad.bakedColors().color(vertex)), instance.getBrightness(vertex));
                consumer.addVertex(position.x() * scale + x, position.y() * scale + y, position.z() * scale + z,
                        ARGB.color(alpha, color), UVPair.unpackU(packedUv), UVPair.unpackV(packedUv),
                        instance.overlayCoords(), instance.getLightCoordsWithEmission(vertex, lightEmission),
                        normal.x(), normal.y(), normal.z());
            }
        }

        /** Puts the layers in {@code target}, sorted if there is a sorting for them. */
        void upload(Map<ChunkSectionLayer, PreviewMesh> target, ByteBufferBuilder scratch, java.util.function.Function<ChunkSectionLayer, @Nullable VertexSorting> sortings) {
            this.builders.forEach((layer, builder) -> {
                try (MeshData mesh = builder.build()) {
                    if (mesh == null) return;
                    VertexSorting sorting = sortings.apply(layer);
                    MeshData.DrawState state = mesh.drawState();
                    MeshData.SortState sortState = null;
                    if (sorting != null) {
                        CompactVectorArray centroids = new CompactVectorArray(state.vertexCount() / 4);
                        MeshData.decodeQuadCentroids(mesh.vertexBuffer(), state.vertexCount(), DefaultVertexFormat.BLOCK, centroids, 0);
                        sortState = new MeshData.SortState(centroids, state.indexType());
                    }
                    GpuBuffer vertices = RenderSystem.getDevice().createBuffer(() -> "Gadget preview " + layer.label() + " VBO", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, mesh.vertexBuffer());
                    PreviewMesh preview = new PreviewMesh(vertices, state.indexCount(), sortState);
                    if (sorting != null) preview.sort(scratch, sorting);
                    target.put(layer, preview);
                }
            });
            this.bytes.values().forEach(ByteBufferBuilder::close);
        }
    }
}
