package net.bentleybear.abracadabra.client;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.entity.PiglichEntity;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.TextureLayerGeoLayer;

public class PiglichRenderer extends GeoEntityRenderer<PiglichEntity, LivingEntityRenderState> {

    public PiglichRenderer(EntityRendererProvider.Context context) {
        super(context, new PiglichModel());
        this.shadowRadius = 0.8F;
        withRenderLayer(GlowLayer::new);
    }

    /** An orange energy glow over the Piglich while it is casting (summons and fireballs). */
    private static class GlowLayer extends TextureLayerGeoLayer<PiglichEntity, Void, LivingEntityRenderState> {

        private static final Identifier TEXTURE =
                Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/entity/piglich/piglich_glow.png");
        private static final DataTicket<Boolean> CASTING =
                DataTicket.create(Abracadabra.MODID + "_piglich_casting", Boolean.class);
        private static final RenderType GLOW = RenderTypes.energySwirl(TEXTURE, 0.0F, 0.0F);

        GlowLayer(GeoRenderer<PiglichEntity, Void, LivingEntityRenderState> renderer) {
            super(renderer, TEXTURE);
        }

        @Override
        public RenderType getRenderType(LivingEntityRenderState renderState) {
            return GLOW;
        }

        @Override
        public void addRenderData(PiglichEntity animatable, Void relatedObject,
                                  LivingEntityRenderState renderState, float partialTick) {
            renderState.addGeckolibData(CASTING, animatable.isCasting());
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> renderPassInfo,
                                     SubmitNodeCollector renderTasks) {
            LivingEntityRenderState state = renderPassInfo.renderState();
            if (!Boolean.TRUE.equals(state.getGeckolibData(CASTING))) return;
            int color = renderPassInfo.renderColor();
            state.addGeckolibData(DataTickets.RENDER_COLOR, 0xFFFFA500);
            super.submitRenderTask(renderPassInfo, renderTasks);
            state.addGeckolibData(DataTickets.RENDER_COLOR, color);
        }
    }
}
