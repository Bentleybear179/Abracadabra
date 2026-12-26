package net.bentleybear.abracadabra.buildinggadgets.setup;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.client.particles.ModParticles;
import net.bentleybear.abracadabra.buildinggadgets.common.blockentities.RenderBlockBE;
import net.bentleybear.abracadabra.buildinggadgets.common.blockentities.TemplateManagerBE;
import net.bentleybear.abracadabra.buildinggadgets.common.blocks.RenderBlock;
import net.bentleybear.abracadabra.buildinggadgets.common.blocks.TemplateManager;
import net.bentleybear.abracadabra.buildinggadgets.common.containers.TemplateManagerContainer;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetBuilding;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCopyPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCutPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetDestruction;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetExchanger;
import net.bentleybear.abracadabra.buildinggadgets.common.items.Redprint;
import net.bentleybear.abracadabra.buildinggadgets.common.items.TemplateItem;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

public class Registration {
    public static final Blocks BLOCKS = DeferredRegister.createBlocks(Abracadabra.MODID);
    public static final Items ITEMS = DeferredRegister.createItems(Abracadabra.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Abracadabra.MODID);
    private static final DeferredRegister<MenuType<?>> CONTAINERS = DeferredRegister.create(Registries.MENU, Abracadabra.MODID);
    private static final DeferredRegister<SoundEvent> SOUND_REGISTRY = DeferredRegister.create(Registries.SOUND_EVENT, Abracadabra.MODID);
    public static final Supplier<SoundEvent> BEEP = SOUND_REGISTRY.register(
        "beep", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "beep"))
    );
    public static final DeferredHolder<Block, RenderBlock> RenderBlock = BLOCKS.registerBlock(
        "render_block", RenderBlock::new, () -> Properties.of().strength(20.0F).dynamicShape().noOcclusion()
    );
    public static final DeferredHolder<Block, TemplateManager> TemplateManager = BLOCKS.registerBlock(
        "template_manager", TemplateManager::new, () -> Properties.of().strength(2.0F)
    );
    public static final DeferredHolder<Item, BlockItem> TemplateManager_ITEM = ITEMS.registerItem(
        "template_manager", props -> new BlockItem(TemplateManager.get(), props.useBlockDescriptionPrefix()), net.minecraft.world.item.Item.Properties::new
    );
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RenderBlockBE>> RenderBlock_BE = BLOCK_ENTITIES.register(
        "renderblock", () -> new BlockEntityType<>(RenderBlockBE::new, RenderBlock.get())
    );
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TemplateManagerBE>> TemplateManager_BE = BLOCK_ENTITIES.register(
        "templatemanager", () -> new BlockEntityType<>(TemplateManagerBE::new, TemplateManager.get())
    );
    public static final DeferredHolder<Item, GadgetBuilding> Building_Gadget = ITEMS.registerItem(
        "gadget_building", GadgetBuilding::new, () -> new net.minecraft.world.item.Item.Properties().stacksTo(1)
    );
    public static final DeferredHolder<Item, GadgetExchanger> Exchanging_Gadget = ITEMS.registerItem(
        "gadget_exchanging", GadgetExchanger::new, () -> new net.minecraft.world.item.Item.Properties().stacksTo(1).enchantable(3)
    );
    public static final DeferredHolder<Item, GadgetCopyPaste> CopyPaste_Gadget = ITEMS.registerItem(
        "gadget_copy_paste", GadgetCopyPaste::new, () -> new net.minecraft.world.item.Item.Properties().stacksTo(1)
    );
    public static final DeferredHolder<Item, GadgetCutPaste> CutPaste_Gadget = ITEMS.registerItem(
        "gadget_cut_paste", GadgetCutPaste::new, () -> new net.minecraft.world.item.Item.Properties().stacksTo(1)
    );
    public static final DeferredHolder<Item, GadgetDestruction> Destruction_Gadget = ITEMS.registerItem(
        "gadget_destruction", GadgetDestruction::new, () -> new net.minecraft.world.item.Item.Properties().stacksTo(1)
    );
    public static final DeferredHolder<Item, TemplateItem> Template = ITEMS.registerItem(
        "template", TemplateItem::new, () -> new net.minecraft.world.item.Item.Properties().stacksTo(1)
    );
    public static final DeferredHolder<Item, Redprint> Redprint = ITEMS.registerItem(
        "redprint", Redprint::new, () -> new net.minecraft.world.item.Item.Properties().stacksTo(1)
    );
    public static final DeferredHolder<MenuType<?>, MenuType<TemplateManagerContainer>> TemplateManager_Container = CONTAINERS.register(
        "templatemanager", () -> IMenuTypeExtension.create(TemplateManagerContainer::new)
    );

    public static void init(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        BLOCK_ENTITIES.register(eventBus);
        CONTAINERS.register(eventBus);
        SOUND_REGISTRY.register(eventBus);
        ModParticles.PARTICLE_TYPES.register(eventBus);
        GadgetDataComponents.genSettingToggles();
        GadgetDataComponents.genSettingValues();
        GadgetDataComponents.COMPONENTS.register(eventBus);
    }
}
