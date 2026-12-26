package net.bentleybear.abracadabra.buildinggadgets.setup;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.buildinggadgets.client.events.RenderLevelLast;
import net.bentleybear.abracadabra.buildinggadgets.client.renderer.GuiTemplatePreview;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The renderers, the screen and the particles are registered in AbracadabraClient. */
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void init(FMLClientSetupEvent event) {
        NeoForge.EVENT_BUS.register(RenderLevelLast.class);
    }

    @SubscribeEvent
    public static void registerPictureInPictureRenderers(RegisterPictureInPictureRenderersEvent event) {
        event.register(GuiTemplatePreview.State.class, GuiTemplatePreview::new);
    }
}
