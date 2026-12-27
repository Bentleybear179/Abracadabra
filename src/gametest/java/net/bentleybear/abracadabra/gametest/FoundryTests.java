package net.bentleybear.abracadabra.gametest;

import static net.bentleybear.abracadabra.gametest.GameTests.add;
import static net.bentleybear.abracadabra.gametest.MachineTests.fill;
import static net.bentleybear.abracadabra.gametest.MachineTests.fluid;
import static net.bentleybear.abracadabra.gametest.MachineTests.power;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.fluid.ModFluids;
import net.bentleybear.abracadabra.machine.Foundry;
import net.bentleybear.abracadabra.machine.MachineBlockEntity;
import net.bentleybear.abracadabra.machine.MachineSetting;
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
        add("foundry_casts", helper -> {
            MachineBlockEntity foundry = foundry(helper);
            fill(helper, AT, FluidResource.of(Fluids.LAVA), 1000);
            helper.assertTrue(fluid(helper, AT) == 0, "took lava");
            fill(helper, AT, FluidResource.of(otherFluid("molten_iron")), 1000);
            foundry.set(MachineSetting.FOUNDRY_MODE, 2);
            run(helper, foundry, 500);
            helper.assertTrue(foundry.getItem(1).is(Items.IRON_BLOCK) && foundry.getItem(1).getCount() == 1 && fluid(helper, AT) == 190, "blocks: " + foundry.getItem(1));
            // Something else in the way.
            foundry.set(MachineSetting.FOUNDRY_MODE, 1);
            run(helper, foundry, 100);
            helper.assertTrue(fluid(helper, AT) == 190, "cast with a full output");
            foundry.setItem(1, ItemStack.EMPTY);
            run(helper, foundry, 200);
            helper.assertTrue(foundry.getItem(1).is(Items.IRON_INGOT) && foundry.getItem(1).getCount() == 2 && fluid(helper, AT) == 10, "ingots: " + foundry.getItem(1));
            foundry.setItem(1, ItemStack.EMPTY);
            foundry.set(MachineSetting.FOUNDRY_MODE, 3);
            run(helper, foundry, 30);
            helper.assertTrue(foundry.getItem(1).is(Items.IRON_NUGGET) && fluid(helper, AT) == 0, "nuggets: " + foundry.getItem(1));
            helper.assertTrue(foundry.canTakeItemThroughFace(1, foundry.getItem(1), Direction.DOWN), "hopper can't take the result");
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
