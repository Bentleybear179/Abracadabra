package net.bentleybear.abracadabra.gadget;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.item.GemGearItem;
import net.bentleybear.abracadabra.registry.ModEquipment;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.entity.ModEntities;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;

/**
 * The wands and gadgets from Just Dire Things. That mod runs them on energy and special fluids;
 * here the Time Wand is charged with Time Crystals. The Voidshift and Eclipsegate Wands use power too, from a generator.
 */
public final class Gadgets {

    private Gadgets() {
    }

    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Abracadabra.MODID);

    /** Millibuckets of Time Fluid in a Time Wand. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TIME_FLUID =
            COMPONENTS.registerComponentType("time_fluid",
                    builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** What a Time Wand from an older world has instead of fluid. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TIME_CHARGE =
            COMPONENTS.registerComponentType("time_charge",
                    builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Power in a Voidshift or Eclipsegate Wand. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WAND_POWER =
            COMPONENTS.registerComponentType("wand_power",
                    builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** No longer used, but wands from older worlds have it, and couldn't be loaded if it didn't exist. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WAND_SETTING =
            COMPONENTS.registerComponentType("wand_setting",
                    builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Tells portal guns apart, so each has its own pair of portals. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> PORTAL_GUN_ID =
            COMPONENTS.registerComponentType("portal_gun_id",
                    builder -> builder.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));

    /** Whether the portal gun's next portal is the orange one. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ORANGE_NEXT =
            COMPONENTS.registerComponentType("orange_next",
                    builder -> builder.persistent(com.mojang.serialization.Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** What a Polymorphic Wand turns mobs into; random if not set. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EntityType<?>>> POLYMORPH_TARGET =
            COMPONENTS.registerComponentType("polymorph_target",
                    builder -> builder.persistent(EntityType.CODEC).networkSynchronized(EntityType.STREAM_CODEC));

    /** Where the owner of a Totem of Death Recall died. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> DEATH_POINT =
            COMPONENTS.registerComponentType("death_point",
                    builder -> builder.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    public static final DeferredItem<TimeWandItem> TIME_WAND = ModItems.ITEMS.registerItem("time_wand", TimeWandItem::new,
            properties -> properties.stacksTo(1).component(TIME_FLUID.get(), TimeWandItem.NEW));
    public static final DeferredItem<PortalGunItem> PORTAL_GUN =
            ModItems.ITEMS.registerItem("portal_gun", PortalGunItem::new, properties -> properties.stacksTo(1));
    public static final DeferredItem<CreatureCatcherItem> CREATURE_CATCHER =
            ModItems.ITEMS.registerItem("creature_catcher", CreatureCatcherItem::new);
    public static final DeferredItem<BlazejetWandItem> BLAZEJET_WAND =
            ModItems.ITEMS.registerItem("blazejet_wand", BlazejetWandItem::new,
                    properties -> WandItem.properties(properties.durability(200), BlazejetWandItem.ABILITIES));
    private static final Map<Ability, Integer> VOIDSHIFT = Map.of(Ability.AIR_BURST, 4, Ability.VOID_SHIFT, 30);
    public static final DeferredItem<WandItem> VOIDSHIFT_WAND =
            ModItems.ITEMS.registerItem("voidshift_wand", properties -> new WandItem(properties, 10_000, VOIDSHIFT),
                    properties -> WandItem.properties(properties.stacksTo(1), VOIDSHIFT, Ability.AIR_BURST));
    private static final Map<Ability, Integer> ECLIPSEGATE = Map.of(Ability.AIR_BURST, 8, Ability.VOID_SHIFT, 60, Ability.ECLIPSE_GATE, 20);
    public static final DeferredItem<WandItem> ECLIPSEGATE_WAND =
            ModItems.ITEMS.registerItem("eclipsegate_wand", properties -> new WandItem(properties, 100_000, ECLIPSEGATE),
                    properties -> WandItem.properties(properties.stacksTo(1), ECLIPSEGATE, Ability.AIR_BURST));
    public static final DeferredItem<PolymorphicWandItem> POLYMORPHIC_WAND =
            ModItems.ITEMS.registerItem("polymorphic_wand", PolymorphicWandItem::new, properties -> properties.stacksTo(1));
    public static final DeferredItem<DeathRecallTotemItem> TOTEM_OF_DEATH_RECALL =
            ModItems.ITEMS.registerItem("totem_of_death_recall", DeathRecallTotemItem::new, properties -> properties.stacksTo(1));

    /** Stands in for blocks the Eclipsegate Wand opened. Has no item. */
    public static final DeferredBlock<EclipseGateBlock> ECLIPSE_GATE = ModBlocks.BLOCKS.registerBlock("eclipse_gate", EclipseGateBlock::new,
            () -> BlockBehaviour.Properties.of().noCollision().noOcclusion().noLootTable().strength(-1.0F, 3600000.0F)
                    .pushReaction(PushReaction.IMMOVEABLE).isValidSpawn((state, level, pos, type) -> false));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EclipseGateBlockEntity>> ECLIPSE_GATE_ENTITY =
            ModBlocks.BLOCK_ENTITIES.register("eclipse_gate", () -> new BlockEntityType<>(EclipseGateBlockEntity::new, ECLIPSE_GATE.get()));

    public static final DeferredHolder<EntityType<?>, EntityType<TimeAccelerator>> TIME_ACCELERATOR =
            ModEntities.ENTITIES.register("time_accelerator", id -> EntityType.Builder.<TimeAccelerator>of(TimeAccelerator::new, MobCategory.MISC)
                    .noLootTable().fireImmune().sized(0.1F, 0.1F).nameTagOffset(0.9F).clientTrackingRange(4).updateInterval(20)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<PortalShot>> PORTAL_SHOT =
            ModEntities.ENTITIES.register("portal_shot", id -> EntityType.Builder.<PortalShot>of(PortalShot::new, MobCategory.MISC)
                    .noLootTable().noSave().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<GunPortal>> GUN_PORTAL =
            ModEntities.ENTITIES.register("gun_portal", id -> EntityType.Builder.<GunPortal>of(GunPortal::new, MobCategory.MISC)
                    .noLootTable().fireImmune().sized(1.0F, 2.0F).clientTrackingRange(8).updateInterval(20)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownCreatureCatcher>> THROWN_CREATURE_CATCHER =
            ModEntities.ENTITIES.register("creature_catcher", id -> EntityType.Builder.<ThrownCreatureCatcher>of(ThrownCreatureCatcher::new, MobCategory.MISC)
                    .noLootTable().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    /** Blocks the Time Wand can't speed up. */
    public static final TagKey<Block> TIME_WAND_DENY = TagKey.create(Registries.BLOCK, id("time_wand_deny"));
    /** Blocks the Eclipsegate Wand can't open. */
    public static final TagKey<Block> ECLIPSE_GATE_DENY = TagKey.create(Registries.BLOCK, id("eclipse_gate_deny"));
    /** Mobs the Creature Catcher can't pick up. */
    public static final TagKey<EntityType<?>> CREATURE_CATCHER_DENY = TagKey.create(Registries.ENTITY_TYPE, id("creature_catcher_deny"));
    /** What the Polymorphic Wand can change, and turn into: animals into animals and monsters into monsters. */
    public static final TagKey<EntityType<?>> POLYMORPH_PEACEFUL = TagKey.create(Registries.ENTITY_TYPE, id("polymorph_peaceful"));
    public static final TagKey<EntityType<?>> POLYMORPH_HOSTILE = TagKey.create(Registries.ENTITY_TYPE, id("polymorph_hostile"));

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, path);
    }

    /** In creative tab order. */
    public static List<DeferredItem<? extends Item>> items() {
        return List.of(ModAbilities.TIME_CRYSTAL, TIME_WAND, PORTAL_GUN, CREATURE_CATCHER, BLAZEJET_WAND, VOIDSHIFT_WAND, ECLIPSEGATE_WAND,
                POLYMORPHIC_WAND, TOTEM_OF_DEATH_RECALL);
    }

    /** Called once from the Abracadabra constructor, before the item, block and entity registers. */
    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
        modEventBus.addListener(Gadgets::registerCapabilities);
    }

    /** Lets a generator, or another mod's charger, fill the wands, and tanks the Time Wand. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.Fluid.ITEM, (stack, access) -> new TimeWandItem.Tank(access), TIME_WAND.get());
        for (DeferredItem<WandItem> wand : List.of(VOIDSHIFT_WAND, ECLIPSEGATE_WAND)) {
            event.registerItem(Capabilities.Energy.ITEM, (stack, access) ->
                    new ItemAccessEnergyHandler(access, WAND_POWER.get(), wand.get().capacity(), wand.get().capacity(), 0), wand.get());
        }
        for (String gem : ModEquipment.GEMS) {
            for (String piece : List.of("sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots")) {
                event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> !GemGearItem.hasBattery(stack) ? null
                        : new ItemAccessEnergyHandler(access, WAND_POWER.get(), GemGearItem.CAPACITY, GemGearItem.CAPACITY, 0),
                        ModEquipment.EQUIPMENT.get(gem + "_" + piece).get());
            }
        }
    }
}
