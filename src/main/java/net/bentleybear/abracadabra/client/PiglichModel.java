package net.bentleybear.abracadabra.client;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.entity.PiglichEntity;

import net.minecraft.resources.Identifier;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

/**
 * Points GeckoLib at the Piglich's files:
 * geckolib/models/piglich.geo.json, geckolib/animations/piglich.animation.json
 * and textures/entity/piglich/piglich.png.
 */
public class PiglichModel extends GeoModel<PiglichEntity> {

    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(Abracadabra.MODID, "piglich");
    private static final Identifier ANIMATIONS = Identifier.fromNamespaceAndPath(Abracadabra.MODID, "piglich");
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/entity/piglich/piglich.png");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(PiglichEntity animatable) {
        return ANIMATIONS;
    }
}
