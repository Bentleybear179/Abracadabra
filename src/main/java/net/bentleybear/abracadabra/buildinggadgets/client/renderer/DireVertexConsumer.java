package net.bentleybear.abracadabra.buildinggadgets.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;

public class DireVertexConsumer extends VertexConsumerWrapper {
    private float alpha;
    private float red = -1.0F;
    private float green = -1.0F;
    private float blue = -1.0F;

    public DireVertexConsumer(VertexConsumer parent, float alpha) {
        super(parent);
        this.alpha = alpha;
    }

    public DireVertexConsumer(VertexConsumer parent, float alpha, float red, float green, float blue) {
        super(parent);
        this.alpha = alpha;
        this.red = red;
        this.green = green;
        this.blue = blue;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        if (this.red == -1.0F) {
            this.parent.setColor(r, g, b, Math.round(255.0F * this.alpha));
        } else {
            int rCol = (int)Mth.lerp(this.red, 0.0F, r);
            int gCol = (int)Mth.lerp(this.green, 0.0F, g);
            int bCol = (int)Mth.lerp(this.blue, 0.0F, b);
            this.parent.setColor(rCol, gCol, bCol, Math.round(255.0F * this.alpha));
        }

        return this;
    }
}
