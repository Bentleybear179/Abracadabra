package net.bentleybear.abracadabra.gametest;

import static net.bentleybear.abracadabra.gametest.GameTests.add;
import static net.bentleybear.abracadabra.gametest.MachineTests.fill;
import static net.bentleybear.abracadabra.gametest.MachineTests.fluid;
import static net.bentleybear.abracadabra.gametest.MachineTests.power;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import net.bentleybear.abracadabra.casting.Casting;
import net.bentleybear.abracadabra.casting.CastingBlock;
import net.bentleybear.abracadabra.casting.CastingEntity;
import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.fluid.ModFluids;
import net.bentleybear.abracadabra.machine.Foundry;
import net.bentleybear.abracadabra.machine.MachineBlockEntity;
import net.bentleybear.abracadabra.machine.MachineType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

/** The Foundry with this mod's metals and with those of another mod. */
@EventBusSubscriber(modid = Abracadabra.MODID)
final class FoundryTests {

    private FoundryTests() {
    }

    private static final BlockPos AT = new BlockPos(5, 2, 5);

    /** Stands in for another mod's molten metals. Only on the test server, so they aren't in the game when it's run to play. */
    @SubscribeEvent
    static void registerFluids(RegisterEvent event) {
        if (!FMLEnvironment.getDist().isDedicatedServer()) return;
        event.register(Registries.FLUID, helper -> {
            for (String name : new String[] {"molten_osmium", "molten_iron", "molten_glass", "hot_tin"}) {
                helper.register(other(name), new BaseFlowingFluid(Fluid.Properties.of(), () -> (LiquidBlock) Blocks.LAVA) {
                });
            }
        });
    }

    private static Identifier other(String name) {
        return Identifier.fromNamespaceAndPath("other_mod", name);
    }

    private static Fluid otherFluid(String name) {
        return BuiltInRegistries.FLUID.getValue(other(name));
    }

    private static ItemStack item(String name) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Abracadabra.MODID, name));
        if (item == Items.AIR) throw new IllegalArgumentException(name);
        return new ItemStack(item);
    }

    private static MachineBlockEntity foundry(GameTestHelper helper) {
        return MachineTests.place(helper, MachineType.FOUNDRY, AT, Direction.UP, null);
    }

    private static void run(GameTestHelper helper, MachineBlockEntity foundry, int ticks) {
        for (int i = 0; i < ticks; i++) MachineTests.tick(foundry, helper.getLevel());
    }

    private static Fluid inTank(GameTestHelper helper) {
        return helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK, helper.absolutePos(AT), null).getResource(0).getFluid();
    }

    private static final BlockPos TABLE = AT.east();
    private static final BlockPos BASIN = AT.north();

    private static ItemStack result(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, CastingEntity.class).getItem(CastingEntity.OUTPUT);
    }

    private static void tickCasting(GameTestHelper helper, BlockPos pos, int ticks) {
        var level = helper.getLevel();
        CastingEntity casting = helper.getBlockEntity(pos, CastingEntity.class);
        BlockState state = casting.getBlockState();
        for (int i = 0; i < ticks; i++) ((CastingBlock) state.getBlock()).getTicker(level, state, Casting.ENTITY.get()).tick(level, casting.getBlockPos(), state, casting);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, BlockPos pos, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos at = helper.absolutePos(pos);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    static void register() {
        add("foundry_finds_metals_of_other_mods", helper -> {
            for (String metal : new String[] {"osmium", "iron", "tin", "allthemodium", "vibranium", "unobtainium"}) {
                helper.assertTrue(Foundry.metals().stream().anyMatch(found -> found.name().equals(metal)), "no " + metal + " in " + Foundry.metals());
            }
            // There are no ingots of glass, and nobody has molten gold here.
            helper.assertTrue(Foundry.metal(otherFluid("molten_glass")) == null, "melts glass");
            helper.assertTrue(Foundry.melting(new ItemStack(Items.GOLD_INGOT)) == null, "melts gold");
            helper.assertTrue(Foundry.metal(Fluids.LAVA) == null, "lava is a metal");
            helper.succeed();
        });
        add("foundry_melts_osmium", helper -> {
            MachineBlockEntity foundry = foundry(helper);
            int full = power(helper, AT);
            helper.assertFalse(foundry.canPlaceItem(0, new ItemStack(Items.DIRT)), "takes dirt");
            helper.assertTrue(foundry.canPlaceItem(0, item("osmium_ingot")), "doesn't take osmium");
            int expected = 0;
            for (var entry : java.util.Map.of("osmium_nugget", 10, "osmium_ingot", 90, "osmium_block", 810, "raw_osmium", 90, "raw_osmium_block", 810).entrySet()) {
                foundry.setItem(0, item(entry.getKey()));
                run(helper, foundry, 240);
                expected += entry.getValue();
                helper.assertTrue(foundry.getItem(0).isEmpty() && fluid(helper, AT) == expected, entry.getKey() + ": " + fluid(helper, AT) + " instead of " + expected);
            }
            helper.assertTrue(inTank(helper) == otherFluid("molten_osmium"), "made " + inTank(helper));
            helper.assertTrue(full - power(helper, AT) == expected * 20, "used " + (full - power(helper, AT)));
            // Another metal has to wait.
            foundry.setItem(0, new ItemStack(Items.IRON_INGOT));
            run(helper, foundry, 100);
            helper.assertTrue(foundry.getItem(0).getCount() == 1 && fluid(helper, AT) == expected, "mixed metals");
            helper.succeed();
        });
        add("foundry_fills_table_and_basin", helper -> {
            MachineBlockEntity foundry = foundry(helper);
            fill(helper, AT, FluidResource.of(Fluids.LAVA), 1000);
            helper.assertTrue(fluid(helper, AT) == 0, "took lava");
            fill(helper, AT, FluidResource.of(otherFluid("molten_iron")), 1000);
            helper.setBlock(TABLE, Casting.TABLE.get());
            helper.setBlock(BASIN, Casting.BASIN.get());
            helper.runAfterDelay(20, () -> {
                run(helper, foundry, 200);
                helper.assertTrue(fluid(helper, AT) == 100, "left " + fluid(helper, AT));
                helper.assertTrue(result(helper, TABLE).isEmpty() && result(helper, BASIN).isEmpty(), "didn't cool");
            });
            helper.runAfterDelay(195, () -> {
                // The table is done and waits to be emptied. The basin's block needs longer than a test lasts.
                helper.assertTrue(result(helper, TABLE).is(Items.IRON_INGOT) && fluid(helper, AT) == 100, "table: " + result(helper, TABLE));
                tickCasting(helper, BASIN, 240);
                helper.assertTrue(result(helper, BASIN).is(Items.IRON_BLOCK), "basin: " + result(helper, BASIN));
                ServerPlayer player = GameTests.player(helper, 2.5, 1, 2.5);
                click(helper, player, TABLE, ItemStack.EMPTY);
                helper.assertTrue(result(helper, TABLE).isEmpty() && player.getInventory().contains(new ItemStack(Items.IRON_INGOT)), "not taken");
                run(helper, foundry, 20);
                helper.assertTrue(fluid(helper, AT) == 10, "second ingot: " + fluid(helper, AT));
                helper.succeed();
            });
        });
        add("casting_table_makes_nuggets", helper -> {
            ServerPlayer player = GameTests.player(helper, 2.5, 1, 2.5);
            helper.setBlock(TABLE, Casting.TABLE.get());
            click(helper, player, TABLE, ItemStack.EMPTY);
            fill(helper, TABLE, FluidResource.of(otherFluid("molten_iron")), 1000);
            helper.assertTrue(fluid(helper, TABLE) == 10, "holds " + fluid(helper, TABLE));
            // It can't change its mind now, and pipes can't have the metal back.
            click(helper, player, TABLE, ItemStack.EMPTY);
            helper.assertTrue(helper.getBlockState(TABLE).getValue(CastingBlock.ALTERNATE), "changed while full");
            tickCasting(helper, TABLE, 10);
            helper.assertTrue(result(helper, TABLE).is(Items.IRON_NUGGET) && fluid(helper, TABLE) == 0, "made " + result(helper, TABLE));
            fill(helper, TABLE, FluidResource.of(otherFluid("molten_iron")), 1000);
            helper.assertTrue(fluid(helper, TABLE) == 0, "poured over the nugget");
            helper.succeed();
        });
        add("casting_basin_pours_over_sand", helper -> {
            MachineTests.withRecipe(helper, """
                    {"type": "abracadabra:casting", "ingredient": "abracadabra:sand_1x", "metal": "iron", "amount": 400, "result": {"id": "minecraft:diamond_ore"}, "time": 50}""", () -> {
                ServerPlayer player = GameTests.player(helper, 2.5, 1, 2.5);
                helper.setBlock(BASIN, Casting.BASIN.get());
                CastingEntity basin = helper.getBlockEntity(BASIN, CastingEntity.class);
                FluidResource iron = FluidResource.of(otherFluid("molten_iron"));
                // Set to wait for an item.
                click(helper, player, BASIN, ItemStack.EMPTY);
                fill(helper, BASIN, iron, 1000);
                helper.assertTrue(fluid(helper, BASIN) == 0, "didn't wait");
                helper.assertFalse(basin.canPlaceItem(0, new ItemStack(Items.DIRT)), "takes dirt");
                ItemStack sand = item("sand_1x").copyWithCount(3);
                click(helper, player, BASIN, sand);
                helper.assertTrue(player.getMainHandItem().getCount() == 2 && basin.getItem(0).is(sand.getItem()), "sand not in: " + basin.getItem(0));
                fill(helper, BASIN, FluidResource.of(otherFluid("molten_osmium")), 1000);
                helper.assertTrue(fluid(helper, BASIN) == 0, "took the wrong metal");
                fill(helper, BASIN, iron, 1000);
                helper.assertTrue(fluid(helper, BASIN) == 400, "holds " + fluid(helper, BASIN));
                tickCasting(helper, BASIN, 49);
                helper.assertTrue(result(helper, BASIN).isEmpty(), "too soon");
                tickCasting(helper, BASIN, 1);
                helper.assertTrue(result(helper, BASIN).is(Items.DIAMOND_ORE) && basin.getItem(0).isEmpty() && fluid(helper, BASIN) == 0, "made " + result(helper, BASIN));
                helper.assertTrue(basin.canTakeItemThroughFace(1, result(helper, BASIN), Direction.DOWN), "hopper can't take it");
                basin.clearContent();
                // Sand that comes after the first metal, in a basin set to blocks.
                click(helper, player, BASIN, ItemStack.EMPTY);
                fill(helper, BASIN, iron, 300);
                click(helper, player, BASIN, sand);
                fill(helper, BASIN, iron, 1000);
                helper.assertTrue(fluid(helper, BASIN) == 400, "late sand: " + fluid(helper, BASIN));
            });
            helper.succeed();
        });
        add("foundry_buckets_and_reload", helper -> {
            MachineBlockEntity foundry = foundry(helper);
            int slot = MachineType.FOUNDRY.fluidSlot();
            helper.assertFalse(foundry.canPlaceItem(slot, new ItemStack(Items.LAVA_BUCKET)), "lava in the bucket slot");
            foundry.setItem(slot, new ItemStack(Items.BUCKET));
            foundry.setItem(0, item("vibranium_block").copyWithCount(2));
            run(helper, foundry, 300);
            // Halfway the second block, across a reload.
            var level = helper.getLevel();
            var copy = (MachineBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(foundry.getBlockPos(), foundry.getBlockState(),
                    foundry.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
            level.setBlockEntity(copy);
            run(helper, copy, 181);
            helper.assertTrue(copy.getItem(0).isEmpty(), "lost progress");
            helper.assertTrue(copy.getItem(slot).is(ModFluids.MOLTEN_VIBRANIUM.bucket().get()) && fluid(helper, AT) == 620, "bucket " + copy.getItem(slot) + ", tank " + fluid(helper, AT));
            helper.succeed();
        });
        add("forger_takes_foundry_metals", helper -> {
            MachineTests.place(helper, MachineType.FORGER, AT, Direction.UP, null);
            fill(helper, AT, FluidResource.of(otherFluid("molten_osmium")), 500);
            var tanks = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK, helper.absolutePos(AT), null);
            helper.assertTrue(tanks.getAmountAsInt(0) == 0 && tanks.getAmountAsInt(1) == 500, "osmium not in the molten tank");
            helper.succeed();
        });
    }
}
