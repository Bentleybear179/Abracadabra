package net.bentleybear.abracadabra.furnace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;

/**
 * The furnaces from the mod Iron Furnaces, with its upgrades and augments. The Wireless Heat Transmitter is
 * one of the {@link net.bentleybear.abracadabra.machine.Machines}.
 */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class Furnaces {

    private Furnaces() {
    }

    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Abracadabra.MODID);

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Abracadabra.MODID);

    /** The settings a linker has copied. */
    static final DeferredHolder<DataComponentType<?>, DataComponentType<List<Integer>>> SETTINGS =
            COMPONENTS.registerComponentType("furnace_settings", builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT.listOf())
                    .networkSynchronized(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list())));

    /** The transmitter a heat receiver is linked to. */
    static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> HEAT_SOURCE =
            COMPONENTS.registerComponentType("heat_source", builder -> builder.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    /** The power a generator with a blasting augment makes from an item. See data_maps/item/blasting_generator_power.json. */
    public static final DataMapType<Item, Integer> BLASTING_POWER = DataMapType.builder(
            Identifier.fromNamespaceAndPath(Abracadabra.MODID, "blasting_generator_power"), Registries.ITEM, ExtraCodecs.POSITIVE_INT)
            .synced(ExtraCodecs.POSITIVE_INT, true).build();

    private static final Map<FurnaceTier, DeferredBlock<TierFurnaceBlock>> BLOCKS = new EnumMap<>(FurnaceTier.class);
    private static final List<DeferredItem<? extends Item>> ITEMS = new ArrayList<>();
    private static final Map<Augment, DeferredItem<AugmentItem>> AUGMENTS = new EnumMap<>(Augment.class);
    private static final Map<String, DeferredItem<UpgradeKitItem>> KITS = new java.util.LinkedHashMap<>();

    static {
        for (FurnaceTier tier : FurnaceTier.values()) {
            DeferredBlock<TierFurnaceBlock> block = ModBlocks.BLOCKS.registerBlock(tier.id(), properties -> TierFurnaceBlock.create(tier, properties), () -> {
                var properties = BlockBehaviour.Properties.of().mapColor(tier.color).sound(tier.sound).strength(3, tier.explosionResistance())
                        .requiresCorrectToolForDrops().lightLevel(state -> state.getValue(TierFurnaceBlock.LIT) ? 13 : 0);
                return tier == FurnaceTier.CRYSTAL ? properties.noOcclusion() : properties;
            });
            BLOCKS.put(tier, block);
            ITEMS.add(ModItems.ITEMS.registerItem(tier.id(), properties -> new FurnaceItem(block.get(), properties.useBlockDescriptionPrefix())));
        }
        kit(null, FurnaceTier.COPPER);
        kit(null, FurnaceTier.IRON);
        kit(FurnaceTier.COPPER, FurnaceTier.IRON);
        kit(FurnaceTier.COPPER, FurnaceTier.SILVER);
        kit(FurnaceTier.IRON, FurnaceTier.SILVER);
        kit(FurnaceTier.IRON, FurnaceTier.GOLD);
        kit(FurnaceTier.SILVER, FurnaceTier.GOLD);
        kit(FurnaceTier.GOLD, FurnaceTier.DIAMOND);
        kit(FurnaceTier.DIAMOND, FurnaceTier.EMERALD);
        kit(FurnaceTier.DIAMOND, FurnaceTier.CRYSTAL);
        kit(FurnaceTier.EMERALD, FurnaceTier.OBSIDIAN);
        kit(FurnaceTier.CRYSTAL, FurnaceTier.OBSIDIAN);
        kit(FurnaceTier.OBSIDIAN, FurnaceTier.NETHERITE);
        kit(FurnaceTier.NETHERITE, FurnaceTier.ALLTHEMODIUM);
        kit(FurnaceTier.ALLTHEMODIUM, FurnaceTier.VIBRANIUM);
        kit(FurnaceTier.VIBRANIUM, FurnaceTier.UNOBTAINIUM);
        for (Augment augment : Augment.values()) AUGMENTS.put(augment, item(augment.id(), properties -> new AugmentItem(augment, properties)));
    }

    public static final DeferredItem<HeatReceiverItem> HEAT_RECEIVER = item("heat_receiver", properties -> new HeatReceiverItem(properties.stacksTo(1)));
    public static final DeferredItem<SettingsLinkerItem> SETTINGS_LINKER = item("furnace_settings_linker", properties -> new SettingsLinkerItem(properties.stacksTo(1)));
    public static final DeferredItem<FurnaceSkinItem> SPOOKY_SKIN =
            item("furnace_spookalator", properties -> new FurnaceSkinItem(TierFurnaceBlock.Skin.SPOOKY, properties));
    public static final DeferredItem<FurnaceSkinItem> FESTIVE_SKIN =
            item("furnace_wrapping_paper", properties -> new FurnaceSkinItem(TierFurnaceBlock.Skin.FESTIVE, properties));
    public static final DeferredItem<Item> RAINBOW_CORE = item("rainbow_core", Item::new);
    public static final DeferredItem<Item> RAINBOW_PLATING = item("rainbow_plating", Item::new);
    /** Smelts one thing for each point of durability. */
    public static final DeferredItem<RainbowCoalItem> RAINBOW_COAL = item("rainbow_coal", properties -> new RainbowCoalItem(properties.durability(5120)
            .component(DataComponents.COOKING_FUEL, new CookingFuel(new ResolvableInt.Constant(200), new ResolvableFloat.Constant(1)))));

    private static <T extends Item> DeferredItem<T> item(String name, Function<Item.Properties, T> factory) {
        DeferredItem<T> item = ModItems.ITEMS.registerItem(name, factory);
        ITEMS.add(item);
        return item;
    }

    /** An upgrade from one tier, or the stone furnace, to another. */
    private static void kit(FurnaceTier from, FurnaceTier to) {
        String name = kitId(from, to);
        KITS.put(name, item(name, properties -> new UpgradeKitItem(from, to, properties)));
    }

    private static String kitId(FurnaceTier from, FurnaceTier to) {
        return "furnace_upgrade_" + (from == null ? "stone" : from.name().toLowerCase(java.util.Locale.ROOT)) + "_to_"
                + to.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TierFurnaceEntity>> ENTITY =
            ModBlocks.BLOCK_ENTITIES.register("furnace", () -> new BlockEntityType<>(TierFurnaceEntity::new,
                    BLOCKS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)));

    public static final DeferredHolder<MenuType<?>, MenuType<FurnaceMenu>> MENU =
            MENUS.register("furnace", () -> IMenuTypeExtension.create(FurnaceMenu::new));

    public static TierFurnaceBlock block(FurnaceTier tier) {
        return BLOCKS.get(tier).get();
    }

    public static AugmentItem augment(Augment augment) {
        return AUGMENTS.get(augment).get();
    }

    /** The upgrades, by item id. */
    public static Map<String, DeferredItem<UpgradeKitItem>> kits() {
        return Collections.unmodifiableMap(KITS);
    }

    /** In creative tab order. */
    public static List<DeferredItem<? extends Item>> items() {
        return Collections.unmodifiableList(ITEMS);
    }

    /** Called once from the Abracadabra constructor, before the item, block and menu registers. */
    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
        MENUS.register(modEventBus);
    }

    @SubscribeEvent
    static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(BLASTING_POWER);
    }

    /** Lets hoppers, pipes and cables use the furnaces. */
    @SubscribeEvent
    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, ENTITY.get(), WorldlyContainerWrapper::new);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ENTITY.get(), (furnace, side) -> furnace.energy);
    }
}
