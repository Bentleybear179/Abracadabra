package net.bentleybear.abracadabra;

import net.bentleybear.abracadabra.client.AlloyTridentRenderer;
import net.bentleybear.abracadabra.client.PiglichRenderer;
import net.bentleybear.abracadabra.entity.ModEntities;
import net.bentleybear.abracadabra.fluid.ModFluids;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.minecraft.client.renderer.blockentity.BrushableBlockRenderer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = Abracadabra.MODID, dist = Dist.CLIENT)
// You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public class AbracadabraClient {
    public AbracadabraClient(ModContainer container) {
        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        // Do not forget to add translations for your config options to the en_us.json file.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        // Some client setup code
        Abracadabra.LOGGER.info("HELLO FROM CLIENT SETUP");
        Abracadabra.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }

    /** Still and flowing textures for the molten fluids and soul lava. */
    @SubscribeEvent
    static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        for (ModFluids.Definition fluid : ModFluids.ALL) {
            event.register(new FluidModel.Unbaked(
                            new Material(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "block/" + fluid.name() + "_still")),
                            new Material(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "block/" + fluid.name() + "_flow")),
                            null,
                            null),
                    fluid.source(), fluid.flowing());
        }
    }

    /** Suspicious clay and soul sand show the buried item while being brushed. */
    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlocks.BRUSHABLE_BLOCK.get(), BrushableBlockRenderer::new);
        event.registerEntityRenderer(ModEntities.PIGLICH.get(), PiglichRenderer::new);
        event.registerEntityRenderer(ModEntities.ALLOY_TRIDENT.get(), AlloyTridentRenderer::new);
    }
}
