package net.bentleybear.abracadabra.machine;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.bus.api.IEventBus;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** The machines from Just Dire Things, and the Forger and Foundry. They share one block entity type, one menu and one screen; see MachineType. */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class Machines {

    private Machines() {
    }

    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Abracadabra.MODID);

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Abracadabra.MODID);

    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Abracadabra.MODID);

    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Abracadabra.MODID);

    /** What the Forger makes. */
    public static final DeferredHolder<RecipeType<?>, RecipeType<ForgingRecipe>> FORGING = RECIPE_TYPES.register("forging", RecipeType::simple);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ForgingRecipe>> FORGING_SERIALIZER =
            RECIPE_SERIALIZERS.register("forging", () -> new RecipeSerializer<>(ForgingRecipe.CODEC, ForgingRecipe.STREAM_CODEC));

    /** Experience points in a broken Experience Holder. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STORED_EXPERIENCE =
            COMPONENTS.registerComponentType("stored_experience",
                    builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    private static final Map<MachineType, DeferredBlock<MachineBlock>> BLOCKS = new EnumMap<>(MachineType.class);
    private static final Map<MachineType, DeferredItem<BlockItem>> ITEMS = new EnumMap<>(MachineType.class);

    static {
        for (MachineType type : MachineType.values()) {
            DeferredBlock<MachineBlock> block = ModBlocks.BLOCKS.registerBlock(type.id(), properties -> type == MachineType.FOUNDRY ? new FoundryBlock(type, properties) : new MachineBlock(type, properties),
                    () -> {
                        var properties = BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(BlockSoundSets.METAL);
                        // It has windows, and its fire gives light.
                        if (type == MachineType.FOUNDRY) return properties.noOcclusion().lightLevel(state -> state.getValue(FoundryBlock.LIT) ? 13 : 0);
                        return type.isAttached() ? properties.noOcclusion() : properties;
                    });
            BLOCKS.put(type, block);
            ITEMS.put(type, ModItems.ITEMS.registerSimpleBlockItem(type.id(), block));
        }
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineBlockEntity>> ENTITY =
            ModBlocks.BLOCK_ENTITIES.register("machine", () -> new BlockEntityType<>(
                    (pos, state) -> {
                        MachineType type = ((MachineBlock) state.getBlock()).type;
                        return type.factory.create(type, pos, state);
                    },
                    BLOCKS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)));

    public static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> MENU =
            MENUS.register("machine", () -> IMenuTypeExtension.create(MachineMenu::new));

    /** Blocks swappers leave alone. */
    public static final TagKey<Block> SWAPPER_DENY = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath(Abracadabra.MODID, "swapper_deny"));

    public static MachineBlock block(MachineType type) {
        return BLOCKS.get(type).get();
    }

    /** In creative tab order. */
    public static Collection<DeferredItem<BlockItem>> items() {
        return ITEMS.values();
    }

    /** Called once from the Abracadabra constructor, before the item, block and menu registers. */
    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
        MENUS.register(modEventBus);
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
    }

    /** The Forger's screen shows its recipes, so players need to know them. */
    @SubscribeEvent
    static void onDatapackSync(OnDatapackSyncEvent event) {
        event.sendRecipes(FORGING.get());
    }

    /** The slots for pipes, which put only one bucket or tank in a fluid slot, like {@link MachineMenu}. */
    private static class MachineItems extends WorldlyContainerWrapper {
        private final MachineType type;

        MachineItems(MachineBlockEntity machine, @Nullable Direction side) {
            super(machine, side);
            type = machine.type;
        }

        @Override
        public long getCapacityAsLong(int index, ItemResource resource) {
            return type.isFluidSlot(index) ? 1 : super.getCapacityAsLong(index, resource);
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            return super.insert(index, resource, type.isFluidSlot(index) ? Math.min(amount, 1) : amount, transaction);
        }
    }

    /** Lets hoppers, pipes and cables use the machines. */
    @SubscribeEvent
    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, ENTITY.get(), (machine, side) ->
                machine instanceof PlayerAccessorEntity accessor ? accessor.inventory(side)
                        : machine.type.slots > 0 ? new MachineItems(machine, side) : null);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ENTITY.get(), (machine, side) -> machine.energy);
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ENTITY.get(), (machine, side) -> machine.fluids());
    }
}
