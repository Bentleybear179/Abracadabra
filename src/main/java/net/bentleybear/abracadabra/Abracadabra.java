
package net.bentleybear.abracadabra;

import com.mojang.logging.LogUtils;
import net.bentleybear.abracadabra.casting.Casting;
import net.bentleybear.abracadabra.buildinggadgets.BuildingGadgets;
import net.bentleybear.abracadabra.entity.ModEntities;
import net.bentleybear.abracadabra.fluid.ModFluids;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.gadget.Gadgets;
import net.bentleybear.abracadabra.furnace.FurnaceTier;
import net.bentleybear.abracadabra.furnace.Furnaces;
import net.bentleybear.abracadabra.machine.Machines;
import net.bentleybear.abracadabra.registry.ModCompressedBlocks;
import net.bentleybear.abracadabra.registry.ModCrystals;
import net.bentleybear.abracadabra.registry.ModEquipment;
import net.bentleybear.abracadabra.registry.ModTweaks;
import net.bentleybear.abracadabra.registry.ModItems;
import net.bentleybear.abracadabra.spawner.Spawners;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

import java.util.function.Predicate;

@Mod(Abracadabra.MODID)
public class Abracadabra {

    public static final String MODID = "abracadabra";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public Abracadabra(IEventBus modEventBus, ModContainer container) {

        ModBlocks.register();
        ModTweaks.register();
        ModCrystals.register();
        ModCompressedBlocks.register();
        ModEquipment.register();
        ModFluids.register(modEventBus);
        ModEntities.register(modEventBus);
        ModAbilities.register(modEventBus);
        Gadgets.register(modEventBus);
        Machines.register(modEventBus);
        Casting.register(modEventBus);
        Spawners.register(modEventBus);
        Furnaces.register(modEventBus);
        BuildingGadgets.register(modEventBus, container);

        ModItems.ITEMS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.BLOCK_ENTITIES.register(modEventBus);

        CREATIVE_MODE_TABS.register(modEventBus);
    }

    static {

        // --------------------------------------------------
        // TAB 1: MATERIALS
        // --------------------------------------------------

        CREATIVE_MODE_TABS.register(
                "materials",
                () -> CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.abracadabra.materials"))
                        .icon(() -> {
                            var platinumOre =
                                    ModBlocks.getMaterialBlockItem("platinum_ore");

                            if (platinumOre == null) {
                                LOGGER.error("Could not find platinum_ore block item!");
                                return new ItemStack(ModItems.DIAMOND_ORE_HAMMER.get());
                            }

                            return new ItemStack(platinumOre.get());
                        })
                        .displayItems((parameters, output) -> {

                            // ORES: STONE.
                            addBlockItems(output, name ->
                                    name.endsWith("_ore")
                                            && !name.startsWith("deepslate_")
                                            && !name.startsWith("nether_")
                                            && !name.startsWith("end_")
                                            && !name.startsWith("other_"));

                            // ORES: DEEPSLATE.
                            addBlockItems(output, name ->
                                    name.startsWith("deepslate_")
                                            && name.endsWith("_ore"));

                            // ORES: NETHER.
                            addBlockItems(output, name ->
                                    name.startsWith("nether_")
                                            && name.endsWith("_ore"));

                            // ORES: END.
                            addBlockItems(output, name ->
                                    name.startsWith("end_")
                                            && name.endsWith("_ore"));

                            // ORES: OTHER.
                            addBlockItems(output, name ->
                                    name.startsWith("other_")
                                            && name.endsWith("_ore"));

                            // ALL RAW MATERIALS.
                            addMaterialItems(output, name ->
                                    name.startsWith("raw_"));

                            // ALL DUSTS.
                            addMaterialItems(output, name ->
                                    name.endsWith("_dust"));

                            // ALL NUGGETS.
                            addMaterialItems(output, name ->
                                    name.endsWith("_nugget"));

                            // ALL INGOTS.
                            addMaterialItems(output, name ->
                                    name.endsWith("_ingot"));

                            // ALL GEMS AND OTHER MATERIAL ITEMS.
                            addMaterialItems(output, name ->
                                    !name.startsWith("raw_")
                                            && !name.endsWith("_dust")
                                            && !name.endsWith("_nugget")
                                            && !name.endsWith("_ingot")
                                            && !isComponentItem(name));

                            // RAW STORAGE BLOCKS.
                            addBlockItems(output, name ->
                                    name.startsWith("raw_")
                                            && name.endsWith("_block"));

                            // TERRAIN AND DECORATIVE BLOCKS.
                            addBlockItems(output, name ->
                                    !name.endsWith("_ore") && !name.endsWith("_block"));

                            // NORMAL STORAGE BLOCKS.
                            addBlockItems(output, name ->
                                    name.endsWith("_block")
                                            && !name.startsWith("raw_"));

                        })
                        .build()
        );

        // --------------------------------------------------
        // TAB 2: HAMMERS
        // --------------------------------------------------

        CREATIVE_MODE_TABS.register(
                "hammers",
                () -> CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.abracadabra.hammers"))
                        .icon(() -> new ItemStack(ModItems.DIAMOND_ORE_HAMMER.get()))
                        .displayItems((parameters, output) -> {
                        //Hammers
                            output.accept(ModItems.COPPER_ORE_HAMMER.get());
                            output.accept(ModItems.BRONZE_ORE_HAMMER.get());
                            output.accept(ModItems.INVAR_ORE_HAMMER.get());
                            output.accept(ModItems.PLATINUM_ORE_HAMMER.get());
                            output.accept(ModItems.IRON_ORE_HAMMER.get());
                            output.accept(ModItems.GOLD_ORE_HAMMER.get());
                            output.accept(ModItems.EMERALD_ORE_HAMMER.get());
                            output.accept(ModItems.DIAMOND_ORE_HAMMER.get());
                            output.accept(ModItems.NETHERITE_ORE_HAMMER.get());
                            output.accept(ModItems.ALLTHEMODIUM_ORE_HAMMER.get());
                            output.accept(ModItems.VIBRANIUM_ORE_HAMMER.get());
                            output.accept(ModItems.UNOBTAINIUM_ORE_HAMMER.get());

                        // SMITHING TEMPLATES.
                            output.accept(ModItems.NETHERITE_UPGRADE_SMITHING_TEMPLATE.get());
                            output.accept(ModItems.ALLTHEMODIUM_UPGRADE_SMITHING_TEMPLATE.get());
                            output.accept(ModItems.UNOBTAINIUM_UPGRADE_SMITHING_TEMPLATE.get());
                            output.accept(ModItems.VIBRANIUM_UPGRADE_SMITHING_TEMPLATE.get());
                        })
                        .build()
        );

        // --------------------------------------------------
        // TAB 3: COMPONENTS
        // --------------------------------------------------

        CREATIVE_MODE_TABS.register(
                "components",
                () -> CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.abracadabra.components"))
                        .icon(() -> {
                            var aluminumGear =
                                    ModItems.getMaterialItem("aluminum_gear");

                            return new ItemStack(
                                    aluminumGear != null
                                            ? aluminumGear.get()
                                            : ModItems.DIAMOND_ORE_HAMMER.get()
                            );
                        })
                        .displayItems((parameters, output) -> {

                            // ALL GEARS.
                            addMaterialItems(output, name ->
                                    name.endsWith("_gear"));

                            // ALL RODS.
                            addMaterialItems(output, name ->
                                    name.endsWith("_rod"));

                            // ALL PLATES.
                            addMaterialItems(output, name ->
                                    name.endsWith("_plate"));
                        })
                        .build()
        );

        // --------------------------------------------------
        // TAB 4: EQUIPMENT
        // --------------------------------------------------

        CREATIVE_MODE_TABS.register(
                "equipment",
                () -> CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.abracadabra.equipment"))
                        .icon(() -> new ItemStack(
                                ModEquipment.EQUIPMENT.get("allthemodium_pickaxe").get()))
                        .displayItems((parameters, output) -> {
                            ModEquipment.EQUIPMENT.values()
                                    .forEach(item -> output.accept(item.get()));
                            output.accept(ModAbilities.UPGRADE_STATION_ITEM.get());
                            output.accept(ModBlocks.PLANT_POT_ITEM.get());
                            output.accept(ModBlocks.GROWTH_UPGRADE.get());
                            output.accept(ModBlocks.ALLTHEMODIUM_GROWTH_UPGRADE.get());
                            output.accept(ModBlocks.VIBRANIUM_GROWTH_UPGRADE.get());
                            output.accept(ModBlocks.UNOBTAINIUM_GROWTH_UPGRADE.get());
                            output.accept(ModAbilities.POTION_CANISTER.get());
                            Gadgets.items().forEach(item -> output.accept(item.get()));
                            output.accept(ModCrystals.TIME_SHARD.get());
                            ModCrystals.ITEMS.forEach(item -> output.accept(item.get()));
                            output.accept(Spawners.ITEM.get());
                            Machines.items().forEach(item -> output.accept(item.get()));
                            output.accept(Casting.SEARED_STEEL.get());
                            output.accept(Casting.SEARED_STEEL_BRICKS_ITEM.get());
                            output.accept(Casting.SPOUT_ITEM.get());
                            output.accept(Casting.BLANK_CAST.get());
                            output.accept(Casting.TABLE_ITEM.get());
                            output.accept(Casting.BASIN_ITEM.get());
                            output.accept(ModAbilities.BLANK.get());
                            ModAbilities.UPGRADES.values().forEach(item -> output.accept(item.get()));
                            output.accept(ModItems.ALLTHEMODIUM_APPLE.get());
                            output.accept(ModItems.ALLTHEMODIUM_CARROT.get());
                            output.accept(ModItems.SOUL_BERRIES.get());
                            output.accept(ModItems.PIGLICH_HEART.get());
                            output.accept(ModItems.PIGLICH_SPAWN_EGG.get());
                            ModFluids.ALL.forEach(fluid -> output.accept(fluid.bucket().get()));
                        })
                        .build()
        );

        // --------------------------------------------------
        // TAB 5: TWEAKS (AllTheTweaks items and storage blocks)
        // --------------------------------------------------

        CREATIVE_MODE_TABS.register(
                "tweaks",
                () -> CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.abracadabra.tweaks"))
                        .icon(() -> new ItemStack(ModTweaks.ATM_STAR.get()))
                        .displayItems((parameters, output) ->
                                ModTweaks.ITEMS.forEach(item -> output.accept(item.get())))
                        .build()
        );

        // --------------------------------------------------
        // TAB 6: FURNACES
        // --------------------------------------------------

        CREATIVE_MODE_TABS.register(
                "furnaces",
                () -> CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.abracadabra.furnaces"))
                        .icon(() -> new ItemStack(Furnaces.block(FurnaceTier.IRON)))
                        .displayItems((parameters, output) ->
                                Furnaces.items().forEach(item -> output.accept(item.get())))
                        .build()
        );

        // --------------------------------------------------
        // TAB 7: COMPRESSED BLOCKS
        // --------------------------------------------------

        CREATIVE_MODE_TABS.register(
                "compressed",
                () -> CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.abracadabra.compressed"))
                        .icon(() -> new ItemStack(ModCompressedBlocks.ALL.get("cobblestone_9x").block().get()))
                        .displayItems((parameters, output) ->
                                ModCompressedBlocks.ALL.values().forEach(block -> output.accept(block.block().get())))
                        .build()
        );
    }

    // --------------------------------------------------
    // CREATIVE TAB HELPER METHODS
    // --------------------------------------------------

    private static void addMaterialItems(
            CreativeModeTab.Output output,
            Predicate<String> filter
    ) {
        ModItems.MATERIAL_ITEMS.forEach((name, deferredItem) -> {
            if (filter.test(name)) {
                output.accept(deferredItem.get());
            }
        });
    }

    private static void addBlockItems(
            CreativeModeTab.Output output,
            Predicate<String> filter
    ) {
        ModBlocks.MATERIAL_BLOCK_ITEMS.forEach((name, deferredItem) -> {
            if (filter.test(name)) {
                output.accept(deferredItem.get());
            }
        });
    }

    private static boolean isComponentItem(String name) {
        return name.endsWith("_gear")
                || name.endsWith("_rod")
                || name.endsWith("_plate");
    }
}
