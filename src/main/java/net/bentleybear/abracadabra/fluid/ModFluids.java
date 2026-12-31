package net.bentleybear.abracadabra.fluid;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The molten metals and diamond, soul lava, experience and time fluid. */
public final class ModFluids {

    private ModFluids() {
    }

    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, Abracadabra.MODID);

    /** Everything that makes up one fluid. */
    public record Definition(
            String name,
            Supplier<Fluid> fluid,
            Supplier<Block> block,
            Supplier<Item> bucket
    ) {
    }

    public static final List<Definition> ALL = new ArrayList<>();

    public static final Definition SOUL_LAVA =
            create("soul_lava", 5, ParticleTypes.SOUL_FIRE_FLAME, MapColor.COLOR_BLUE, true, FogType.LAVA);
    public static final Definition MOLTEN_ALLTHEMODIUM =
            create("molten_allthemodium", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_YELLOW, false, FogType.LAVA);
    public static final Definition MOLTEN_VIBRANIUM =
            create("molten_vibranium", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_GREEN, false, FogType.LAVA);
    public static final Definition MOLTEN_UNOBTAINIUM =
            create("molten_unobtainium", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_PURPLE, false, FogType.LAVA);
    public static final Definition MOLTEN_IRON =
            create("molten_iron", 8, ParticleTypes.DRIPPING_HONEY, MapColor.METAL, false, FogType.LAVA);
    public static final Definition MOLTEN_DIAMOND =
            create("molten_diamond", 8, ParticleTypes.DRIPPING_HONEY, MapColor.DIAMOND, false, FogType.LAVA);
    public static final Definition MOLTEN_GOLD =
            create("molten_gold", 8, ParticleTypes.DRIPPING_HONEY, MapColor.GOLD, false, FogType.LAVA);
    public static final Definition MOLTEN_COPPER =
            create("molten_copper", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_ORANGE, false, FogType.LAVA);
    public static final Definition MOLTEN_NETHERITE =
            create("molten_netherite", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_BLACK, false, FogType.LAVA);
    public static final Definition MOLTEN_URANIUM =
            create("molten_uranium", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_GREEN, false, FogType.LAVA);
    public static final Definition MOLTEN_OSMIUM =
            create("molten_osmium", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_LIGHT_BLUE, false, FogType.LAVA);
    public static final Definition MOLTEN_STEEL =
            create("molten_steel", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_GRAY, false, FogType.LAVA);
    public static final Definition MOLTEN_ALUMINUM =
            create("molten_aluminum", 8, ParticleTypes.DRIPPING_HONEY, MapColor.METAL, false, FogType.LAVA);
    public static final Definition MOLTEN_IRIDIUM =
            create("molten_iridium", 8, ParticleTypes.DRIPPING_HONEY, MapColor.QUARTZ, false, FogType.LAVA);
    public static final Definition MOLTEN_LEAD =
            create("molten_lead", 8, ParticleTypes.DRIPPING_HONEY, MapColor.TERRACOTTA_BLUE, false, FogType.LAVA);
    public static final Definition MOLTEN_NICKEL =
            create("molten_nickel", 8, ParticleTypes.DRIPPING_HONEY, MapColor.SAND, false, FogType.LAVA);
    public static final Definition MOLTEN_PLATINUM =
            create("molten_platinum", 8, ParticleTypes.DRIPPING_HONEY, MapColor.SNOW, false, FogType.LAVA);
    public static final Definition MOLTEN_SILVER =
            create("molten_silver", 8, ParticleTypes.DRIPPING_HONEY, MapColor.METAL, false, FogType.LAVA);
    public static final Definition MOLTEN_TIN =
            create("molten_tin", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_LIGHT_BLUE, false, FogType.LAVA);
    public static final Definition MOLTEN_ZINC =
            create("molten_zinc", 8, ParticleTypes.DRIPPING_HONEY, MapColor.CLAY, false, FogType.LAVA);
    public static final Definition MOLTEN_BRASS =
            create("molten_brass", 8, ParticleTypes.DRIPPING_HONEY, MapColor.GOLD, false, FogType.LAVA);
    public static final Definition MOLTEN_BRONZE =
            create("molten_bronze", 8, ParticleTypes.DRIPPING_HONEY, MapColor.TERRACOTTA_YELLOW, false, FogType.LAVA);
    public static final Definition MOLTEN_CONSTANTAN =
            create("molten_constantan", 8, ParticleTypes.DRIPPING_HONEY, MapColor.SAND, false, FogType.LAVA);
    public static final Definition MOLTEN_ELECTRUM =
            create("molten_electrum", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_YELLOW, false, FogType.LAVA);
    public static final Definition MOLTEN_ENDERIUM =
            create("molten_enderium", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_CYAN, false, FogType.LAVA);
    public static final Definition MOLTEN_INVAR =
            create("molten_invar", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_LIGHT_GRAY, false, FogType.LAVA);
    public static final Definition MOLTEN_LUMIUM =
            create("molten_lumium", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_YELLOW, false, FogType.LAVA);
    public static final Definition MOLTEN_SIGNALUM =
            create("molten_signalum", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_ORANGE, false, FogType.LAVA);
    public static final Definition MOLTEN_UNOBTAINIUM_ALLTHEMODIUM_ALLOY =
            create("molten_unobtainium_allthemodium_alloy", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_PINK, false, FogType.LAVA);
    public static final Definition MOLTEN_UNOBTAINIUM_VIBRANIUM_ALLOY =
            create("molten_unobtainium_vibranium_alloy", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_PURPLE, false, FogType.LAVA);
    public static final Definition MOLTEN_VIBRANIUM_ALLTHEMODIUM_ALLOY =
            create("molten_vibranium_allthemodium_alloy", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_LIGHT_GREEN, false, FogType.LAVA);
    public static final Definition MOLTEN_EMERALD =
            create("molten_emerald", 8, ParticleTypes.DRIPPING_HONEY, MapColor.EMERALD, false, FogType.LAVA);
    public static final Definition MOLTEN_LAPIS =
            create("molten_lapis", 8, ParticleTypes.DRIPPING_HONEY, MapColor.LAPIS, false, FogType.LAVA);
    public static final Definition MOLTEN_REDSTONE =
            create("molten_redstone", 8, ParticleTypes.DRIPPING_HONEY, MapColor.FIRE, false, FogType.LAVA);
    public static final Definition MOLTEN_QUARTZ =
            create("molten_quartz", 8, ParticleTypes.DRIPPING_HONEY, MapColor.QUARTZ, false, FogType.LAVA);
    public static final Definition MOLTEN_DEBRIS =
            create("molten_debris", 8, ParticleTypes.DRIPPING_HONEY, MapColor.TERRACOTTA_BROWN, false, FogType.LAVA);
    public static final Definition MOLTEN_COAL =
            create("molten_coal", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_BLACK, false, FogType.LAVA);
    public static final Definition MOLTEN_GLOWSTONE =
            create("molten_glowstone", 8, ParticleTypes.DRIPPING_HONEY, MapColor.SAND, false, FogType.LAVA);
    public static final Definition MOLTEN_RUBY =
            create("molten_ruby", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_RED, false, FogType.LAVA);
    public static final Definition MOLTEN_SAPPHIRE =
            create("molten_sapphire", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_BLUE, false, FogType.LAVA);
    // GeOre's shards.
    public static final Definition MOLTEN_TOPAZ =
            create("molten_topaz", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_ORANGE, false, FogType.LAVA);
    public static final Definition MOLTEN_MONAZITE =
            create("molten_monazite", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_MAGENTA, false, FogType.LAVA);
    public static final Definition MOLTEN_URANINITE =
            create("molten_uraninite", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_LIGHT_GREEN, false, FogType.LAVA);
    public static final Definition MOLTEN_TUNGSTEN =
            create("molten_tungsten", 8, ParticleTypes.DRIPPING_HONEY, MapColor.TERRACOTTA_PURPLE, false, FogType.LAVA);
    public static final Definition MOLTEN_CERTUS_QUARTZ =
            create("molten_certus_quartz", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_LIGHT_BLUE, false, FogType.LAVA);
    public static final Definition MOLTEN_AMETHYST =
            create("molten_amethyst", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_PURPLE, false, FogType.LAVA);
    public static final Definition MOLTEN_ECHO =
            create("molten_echo", 8, ParticleTypes.DRIPPING_HONEY, MapColor.COLOR_CYAN, false, FogType.LAVA);
    /** Experience from an Experience Holder. Other mods' experience is as good; see the tag c:experience. */
    public static final Definition LIQUID_EXPERIENCE =
            create("liquid_experience", 5, ParticleTypes.HAPPY_VILLAGER, MapColor.COLOR_LIGHT_GREEN, false, FogType.WATER);
    /** Runs the Time Wand. A Time Crystal dropped into a source of experience makes it; see {@link Immersion}. */
    public static final Definition TIME_FLUID =
            create("time_fluid", 5, ParticleTypes.END_ROD, MapColor.WARPED_WART_BLOCK, false, FogType.WATER);

    private static Definition create(String name, int tickDelay, ParticleOptions drip, MapColor color, boolean lava, FogType fog) {
        Definition[] self = new Definition[1];
        ResourceKey<Item> bucketKey = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(Abracadabra.MODID, name + "_bucket"));

        DeferredHolder<Fluid, ModFluid> fluid = FLUIDS.register(name, () -> new ModFluid(
                Fluid.Properties.of()
                        .bucketItem(bucketKey)
                        .soundEvent(lava ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL)
                        .dripParticle(drip)
                        .explosionResistance(100.0F)
                        .drag(0.5F)
                        .fogType(fog)
                        .fallDistanceMultiplier(0.0F)
                        .descriptionId("block." + Abracadabra.MODID + "." + name)
                        .lightEmission(15)
                        .canExtinguish(false)
                        .supportsBoating(true)
                        .sound(SoundActions.BUCKET_EMPTY, lava ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY)
                        .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH),
                self, tickDelay));

        DeferredBlock<LiquidBlock> block = ModBlocks.BLOCKS.registerBlock(
                name,
                properties -> new LiquidBlock(fluid.get(), properties),
                () -> BlockBehaviour.Properties.of()
                        .mapColor(color)
                        .noCollision()
                        .replaceable()
                        .randomTicks()
                        .strength(100.0F)
                        .lightLevel(state -> 15)
                        .pushReaction(PushReaction.POPPED)
                        .noLootTable()
                        .liquid()
                        .noSound());

        DeferredItem<BucketItem> bucket = ModItems.ITEMS.registerItem(
                name + "_bucket",
                properties -> new BucketItem(fluid.get(),
                        properties.craftRemainder(Items.BUCKET).stacksTo(1)));

        self[0] = new Definition(name, fluid::get, block::get, bucket::get);
        ALL.add(self[0]);
        return self[0];
    }

    /** Soul lava meeting lava makes blackstone; meeting water makes obsidian. */
    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Fluid soulLava = SOUL_LAVA.fluid().get();
            FluidInteractionRegistry.addInteraction(Fluids.LAVA,
                    new FluidInteractionRegistry.InteractionInformation(soulLava, state -> state.isSource()
                            ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                            : Blocks.BLACKSTONE.defaultBlockState()));
            FluidInteractionRegistry.addInteraction(Fluids.WATER,
                    new FluidInteractionRegistry.InteractionInformation(soulLava, state -> state.isSource()
                            ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                            : Blocks.OBSIDIAN.defaultBlockState()));
        });
    }

    /** Called once from the Abracadabra constructor. */
    public static void register(IEventBus modEventBus) {
        FLUIDS.register(modEventBus);
        modEventBus.addListener(ModFluids::commonSetup);
    }
}
