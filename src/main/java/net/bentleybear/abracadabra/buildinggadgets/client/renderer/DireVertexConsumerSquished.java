package net.bentleybear.abracadabra.buildinggadgets.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class DireVertexConsumerSquished extends VertexConsumerWrapper {
    private final float minX;
    private final float minY;
    private final float minZ;
    private final float maxX;
    private final float maxY;
    private final float maxZ;
    private final Matrix4f matrix4f;
    float minU = 0.0F;
    float maxU = 1.0F;
    float minV = 0.0F;
    float maxV = 1.0F;
    public boolean adjustUV = false;
    public boolean bottomUp = false;
    Direction direction = null;
    TextureAtlasSprite sprite;
    private float red = -1.0F;
    private float green = -1.0F;
    private float blue = -1.0F;

    public DireVertexConsumerSquished(VertexConsumer parent, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, Matrix4f matrix4f) {
        super(parent);
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        this.matrix4f = matrix4f;
    }

    public DireVertexConsumerSquished(
        VertexConsumer parent, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, Matrix4f matrix4f, float red, float green, float blue
    ) {
        super(parent);
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        this.matrix4f = matrix4f;
        this.red = red;
        this.green = green;
        this.blue = blue;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        if (this.red == -1.0F) {
            this.parent.setColor(r, g, b, a);
        } else {
            int rCol = (int)Mth.lerp(this.red, 0.0F, r);
            int gCol = (int)Mth.lerp(this.green, 0.0F, g);
            int bCol = (int)Mth.lerp(this.blue, 0.0F, b);
            this.parent.setColor(rCol, gCol, bCol, a);
        }

        return this;
    }

    public void setDirection(Direction direction) {
        this.direction = direction;
    }

    public void setSprite(TextureAtlasSprite sprite) {
        this.sprite = sprite;
        this.minU = sprite.getU0();
        this.maxU = sprite.getU1();
        this.minV = sprite.getV0();
        this.maxV = sprite.getV1();
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        Matrix4f inverseMatrix = new Matrix4f(this.matrix4f);
        inverseMatrix.invert();
        Vector4f originalVector = inverseMatrix.transform(new Vector4f(x, y, z, 1.0F));
        float adjustedX = originalVector.x * (this.maxX - this.minX) + this.minX;
        float adjustedY = originalVector.y * (this.maxY - this.minY) + this.minY;
        float adjustedZ = originalVector.z * (this.maxZ - this.minZ) + this.minZ;
        Vector4f vector4f = this.matrix4f.transform(new Vector4f(adjustedX, adjustedY, adjustedZ, 1.0F));
        this.parent.addVertex(vector4f.x, vector4f.y, vector4f.z);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        if (this.adjustUV) {
            if (this.bottomUp) {
                if (this.direction != null && !this.direction.getAxis().equals(Axis.Y)) {
                    float uDistanceFromStart = u - this.minU;
                    float vDistanceFromStart = v - this.minV;
                    float adjustedUDistance = uDistanceFromStart;
                    float adjustedVDistance = vDistanceFromStart * this.maxY;
                    float adjustedU = this.minU + adjustedUDistance;
                    float adjustedV = this.minV + adjustedVDistance;
                    this.parent.setUv(adjustedU, adjustedV);
                } else {
                    this.parent.setUv(u, v);
                }
            } else if (this.direction != null && !this.direction.getAxis().equals(Axis.Y)) {
                float uDistanceToEnd = this.maxU - u;
                float vDistanceToEnd = this.maxV - v;
                float adjustedUDistance = uDistanceToEnd;
                float adjustedVDistance = vDistanceToEnd * this.maxY;
                float adjustedU = this.maxU - adjustedUDistance;
                float adjustedV = this.maxV - adjustedVDistance;
                this.parent.setUv(adjustedU, adjustedV);
            } else {
                this.parent.setUv(u, v);
            }
        } else {
            this.parent.setUv(u, v);
        }

        return this;
    }
}
