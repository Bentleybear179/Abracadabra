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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Molten allthemodium, vibranium and unobtainium, and soul lava. */
public final class ModFluids {

    private ModFluids() {
    }

    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, Abracadabra.MODID);

    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.FLUID_TYPES, Abracadabra.MODID);

    /** Everything that makes up one fluid. */
    public record Definition(
            String name,
            int tickDelay,
            ParticleOptions drip,
            Supplier<FluidType> type,
            Supplier<Fluid> source,
            Supplier<Fluid> flowing,
            Supplier<Block> block,
            Supplier<Item> bucket
    ) {
    }

    public static final List<Definition> ALL = new ArrayList<>();

    public static final Definition SOUL_LAVA =
            create("soul_lava", 5, ParticleTypes.SOUL_FIRE_FLAME, DyeColor.BLUE, true);
    public static final Definition MOLTEN_ALLTHEMODIUM =
            create("molten_allthemodium", 8, ParticleTypes.DRIPPING_HONEY, DyeColor.YELLOW, false);
    public static final Definition MOLTEN_VIBRANIUM =
            create("molten_vibranium", 8, ParticleTypes.DRIPPING_HONEY, DyeColor.GREEN, false);
    public static final Definition MOLTEN_UNOBTAINIUM =
            create("molten_unobtainium", 8, ParticleTypes.DRIPPING_HONEY, DyeColor.PURPLE, false);

    private static Definition create(String name, int tickDelay, ParticleOptions drip, DyeColor color, boolean lava) {
        DeferredHolder<FluidType, FluidType> type = FLUID_TYPES.register(name, () -> new FluidType(
                FluidType.Properties.create()
                        .descriptionId("block." + Abracadabra.MODID + "." + name)
                        .lightLevel(15)
                        .density(3000)
                        .viscosity(6000)
                        .temperature(lava ? 6000 : 3000)
                        .fallDistanceModifier(0.0F)
                        .canExtinguish(false)
                        .supportsBoating(true)
                        .sound(SoundActions.BUCKET_FILL, lava ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL)
                        .sound(SoundActions.BUCKET_EMPTY, lava ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY)
                        .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH)));

        Definition[] self = new Definition[1];
        DeferredHolder<Fluid, ModFluid.Source> source =
                FLUIDS.register(name, () -> new ModFluid.Source(self[0]));
        DeferredHolder<Fluid, ModFluid.Flowing> flowing =
                FLUIDS.register("flowing_" + name, () -> new ModFluid.Flowing(self[0]));

        DeferredBlock<LiquidBlock> block = ModBlocks.BLOCKS.registerBlock(
                name,
                properties -> new LiquidBlock(flowing.get(), properties),
                () -> BlockBehaviour.Properties.of()
                        .mapColor(color)
                        .noCollision()
                        .replaceable()
                        .randomTicks()
                        .strength(100.0F)
                        .lightLevel(state -> 15)
                        .pushReaction(lava ? PushReaction.BLOCK : PushReaction.DESTROY)
                        .noLootTable()
                        .liquid()
                        .sound(SoundType.EMPTY));

        DeferredItem<BucketItem> bucket = ModItems.ITEMS.registerItem(
                name + "_bucket",
                properties -> new BucketItem(source.get(),
                        properties.craftRemainder(Items.BUCKET).stacksTo(1)));

        self[0] = new Definition(name, tickDelay, drip,
                type::get, source::get, flowing::get, block::get, bucket::get);
        ALL.add(self[0]);
        return self[0];
    }

    /** Soul lava meeting lava makes blackstone; meeting water makes obsidian. */
    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            FluidType soulLava = SOUL_LAVA.type().get();
            FluidInteractionRegistry.addInteraction(NeoForgeMod.LAVA_TYPE.value(),
                    new FluidInteractionRegistry.InteractionInformation(soulLava, state -> state.isSource()
                            ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                            : Blocks.BLACKSTONE.defaultBlockState()));
            FluidInteractionRegistry.addInteraction(NeoForgeMod.WATER_TYPE.value(),
                    new FluidInteractionRegistry.InteractionInformation(soulLava, state -> state.isSource()
                            ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                            : Blocks.OBSIDIAN.defaultBlockState()));
        });
    }

    /** Called once from the Abracadabra constructor. */
    public static void register(IEventBus modEventBus) {
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
        modEventBus.addListener(ModFluids::commonSetup);
    }
}
