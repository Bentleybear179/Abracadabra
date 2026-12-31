package net.bentleybear.abracadabra;

import net.bentleybear.abracadabra.client.ArcaneSpawnerRenderer;
import net.bentleybear.abracadabra.spawner.ArcaneSpawnerEntity;
import net.minecraft.client.renderer.blockentity.state.SpawnerRenderState;
import net.bentleybear.abracadabra.buildinggadgets.client.blockentityrenders.RenderBlockBER;
import net.bentleybear.abracadabra.buildinggadgets.client.blockentityrenders.RenderBlockBERState;
import net.bentleybear.abracadabra.buildinggadgets.client.particles.fluidparticle.FluidFlowParticle;
import net.bentleybear.abracadabra.buildinggadgets.client.particles.itemparticle.ItemFlowParticle;
import net.bentleybear.abracadabra.buildinggadgets.client.screen.TemplateManagerGUI;
import net.bentleybear.abracadabra.buildinggadgets.common.blockentities.RenderBlockBE;
import net.bentleybear.abracadabra.buildinggadgets.common.containers.TemplateManagerContainer;
import net.minecraft.client.particle.ParticleProvider;
import net.bentleybear.abracadabra.client.MachineRenderer;
import net.bentleybear.abracadabra.client.WandClient;
import net.bentleybear.abracadabra.gadget.EclipseGateBlockEntity;
import net.bentleybear.abracadabra.client.FurnaceScreen;
import net.bentleybear.abracadabra.client.MachineScreen;
import net.bentleybear.abracadabra.furnace.FurnaceMenu;
import net.bentleybear.abracadabra.machine.MachineBlockEntity;
import net.bentleybear.abracadabra.machine.MachineMenu;
import net.bentleybear.abracadabra.client.AlloyTridentRenderer;
import net.bentleybear.abracadabra.client.PiglichRenderer;
import net.bentleybear.abracadabra.ability.UpgradeStationMenu;
import net.bentleybear.abracadabra.client.UpgradeStationScreen;
import net.bentleybear.abracadabra.entity.AlloyTrident;
import net.bentleybear.abracadabra.entity.PiglichEntity;
import net.bentleybear.abracadabra.fluid.ModFluids;
import net.bentleybear.abracadabra.client.CreatureCatcherRenderers;
import net.bentleybear.abracadabra.client.GadgetRenderers;
import net.bentleybear.abracadabra.gadget.GunPortal;
import net.bentleybear.abracadabra.gadget.PortalShot;
import net.bentleybear.abracadabra.gadget.ThrownCreatureCatcher;
import net.bentleybear.abracadabra.gadget.TimeAccelerator;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BrushableBlockRenderer;
import net.bentleybear.abracadabra.block.entity.PlantPotBlockEntity;
import net.bentleybear.abracadabra.casting.CastingEntity;
import net.bentleybear.abracadabra.client.CastingRenderer;
import net.bentleybear.abracadabra.client.PlantPotRenderer;
import net.bentleybear.abracadabra.client.PlantPotScreen;
import net.bentleybear.abracadabra.block.PlantPotMenu;
import net.minecraft.client.renderer.blockentity.state.BrushableBlockRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.registries.DeferredRegister;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = Abracadabra.MODID, dist = Dist.CLIENT)
// You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public class AbracadabraClient {
    /** Since 26.4, renderers and menu screens live in client registries keyed by the type's id. */
    private static final DeferredRegister<EntityRendererProvider<?>> ENTITY_RENDERERS =
            DeferredRegister.create(ClientRegistries.ENTITY_RENDERER, Abracadabra.MODID);
    private static final DeferredRegister<BlockEntityRendererProvider<?, ?>> BLOCK_ENTITY_RENDERERS =
            DeferredRegister.create(ClientRegistries.BLOCK_ENTITY_RENDERER, Abracadabra.MODID);
    private static final DeferredRegister<MenuScreens.ScreenConstructor<?, ?>> MENU_SCREENS =
            DeferredRegister.create(ClientRegistries.MENU_SCREEN, Abracadabra.MODID);
    private static final DeferredRegister<ParticleProvider<?>> PARTICLES =
            DeferredRegister.create(ClientRegistries.PARTICLE_PROVIDER, Abracadabra.MODID);

    private static final DeferredRegister<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> SPECIAL_MODELS =
            DeferredRegister.create(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, Abracadabra.MODID);

    static {
        SPECIAL_MODELS.register("caught_creature", () -> CreatureCatcherRenderers.Inside.Unbaked.MAP_CODEC);
        ENTITY_RENDERERS.register("piglich", () -> (EntityRendererProvider<PiglichEntity>) PiglichRenderer::new);
        ENTITY_RENDERERS.register("alloy_trident", () -> (EntityRendererProvider<AlloyTrident>) AlloyTridentRenderer::new);
        ENTITY_RENDERERS.register("upgraded_arrow", () -> (EntityRendererProvider<Arrow>) TippableArrowRenderer::new);
        ENTITY_RENDERERS.register("time_accelerator", () -> (EntityRendererProvider<TimeAccelerator>) GadgetRenderers.TimeAcceleratorRenderer::new);
        ENTITY_RENDERERS.register("gun_portal", () -> (EntityRendererProvider<GunPortal>) GadgetRenderers.GunPortalRenderer::new);
        ENTITY_RENDERERS.register("portal_shot", () -> (EntityRendererProvider<PortalShot>) NoopRenderer::new);
        ENTITY_RENDERERS.register("creature_catcher", () -> (EntityRendererProvider<ThrownCreatureCatcher>) CreatureCatcherRenderers.Thrown::new);
        // Suspicious clay and soul sand show the buried item while being brushed.
        BLOCK_ENTITY_RENDERERS.register("brushable_block",
                () -> (BlockEntityRendererProvider<BrushableBlockEntity, BrushableBlockRenderState>) BrushableBlockRenderer::new);
        BLOCK_ENTITY_RENDERERS.register("plant_pot",
                () -> (BlockEntityRendererProvider<PlantPotBlockEntity, PlantPotRenderer.State>) PlantPotRenderer::new);
        BLOCK_ENTITY_RENDERERS.register("arcane_spawner",
                () -> (BlockEntityRendererProvider<ArcaneSpawnerEntity, SpawnerRenderState>) ArcaneSpawnerRenderer::new);
        BLOCK_ENTITY_RENDERERS.register("casting",
                () -> (BlockEntityRendererProvider<CastingEntity, CastingRenderer.State>) CastingRenderer::new);
        BLOCK_ENTITY_RENDERERS.register("renderblock",
                () -> (BlockEntityRendererProvider<RenderBlockBE, RenderBlockBERState>) RenderBlockBER::new);
        PARTICLES.register("itemflowparticle", () -> ItemFlowParticle.FACTORY);
        PARTICLES.register("fluidflowparticle", () -> FluidFlowParticle.FACTORY);
        MENU_SCREENS.register("templatemanager",
                () -> (MenuScreens.ScreenConstructor<TemplateManagerContainer, TemplateManagerGUI>) TemplateManagerGUI::new);
        BLOCK_ENTITY_RENDERERS.register("machine",
                () -> (BlockEntityRendererProvider<MachineBlockEntity, MachineRenderer.State>) MachineRenderer::new);
        BLOCK_ENTITY_RENDERERS.register("eclipse_gate",
                () -> (BlockEntityRendererProvider<EclipseGateBlockEntity, WandClient.EclipseGateRenderer.State>) WandClient.EclipseGateRenderer::new);
        MENU_SCREENS.register("machine",
                () -> (MenuScreens.ScreenConstructor<MachineMenu, MachineScreen>) MachineScreen::new);
        MENU_SCREENS.register("upgrade_station",
                () -> (MenuScreens.ScreenConstructor<UpgradeStationMenu, UpgradeStationScreen>) UpgradeStationScreen::new);
        MENU_SCREENS.register("plant_pot",
                () -> (MenuScreens.ScreenConstructor<PlantPotMenu, PlantPotScreen>) PlantPotScreen::new);
        MENU_SCREENS.register("furnace",
                () -> (MenuScreens.ScreenConstructor<FurnaceMenu, FurnaceScreen>) FurnaceScreen::new);
    }

    public AbracadabraClient(IEventBus modEventBus, ModContainer container) {
        ENTITY_RENDERERS.register(modEventBus);
        BLOCK_ENTITY_RENDERERS.register(modEventBus);
        MENU_SCREENS.register(modEventBus);
        PARTICLES.register(modEventBus);
        SPECIAL_MODELS.register(modEventBus);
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
            event.register(fluid.fluid(), new FluidModel.Unbaked(
                            new Material(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "block/" + fluid.name() + "_still")),
                            new Material(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "block/" + fluid.name() + "_flow")),
                            null,
                            null));
        }
    }

}
