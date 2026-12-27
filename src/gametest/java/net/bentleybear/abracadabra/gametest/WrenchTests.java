package net.bentleybear.abracadabra.gametest;

import static net.bentleybear.abracadabra.gametest.GameTests.add;
import static net.bentleybear.abracadabra.gametest.GameTests.player;
import static net.bentleybear.abracadabra.gametest.GameTests.useOn;

import java.util.ArrayList;
import java.util.List;

import net.bentleybear.abracadabra.furnace.Augment;
import net.bentleybear.abracadabra.furnace.FurnaceSetting;
import net.bentleybear.abracadabra.furnace.FurnaceTier;
import net.bentleybear.abracadabra.furnace.Furnaces;
import net.bentleybear.abracadabra.furnace.TierFurnaceBlock;
import net.bentleybear.abracadabra.furnace.TierFurnaceEntity;
import net.bentleybear.abracadabra.machine.MachineBlock;
import net.bentleybear.abracadabra.machine.MachineBlockEntity;
import net.bentleybear.abracadabra.machine.MachineSetting;
import net.bentleybear.abracadabra.machine.MachineType;
import net.bentleybear.abracadabra.machine.Machines;
import net.bentleybear.abracadabra.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Picking machines up with a wrench, which is a stick in these tests, and putting them back down. */
final class WrenchTests {

    private WrenchTests() {
    }

    private static final BlockPos AT = new BlockPos(5, 2, 5);

    private static BaseContainerBlockEntity entity(GameTestHelper helper) {
        return helper.getBlockEntity(AT, BaseContainerBlockEntity.class);
    }

    private static CompoundTag data(GameTestHelper helper) {
        return entity(helper).saveCustomOnly(helper.getLevel().registryAccess());
    }

    private static ServerPlayer sneaking(GameTestHelper helper) {
        ServerPlayer player = player(helper, 2.5, 1, 2.5);
        player.setShiftKeyDown(true);
        helper.setBlock(AT.below(), Blocks.STONE);
        return player;
    }

    private static List<ItemStack> takeDrops(GameTestHelper helper) {
        List<ItemStack> drops = new ArrayList<>();
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(AT)).inflate(4))) {
            drops.add(item.getItem());
            item.discard();
        }
        return drops;
    }

    /** Take the block and check that it is all that drops. */
    private static ItemStack wrench(GameTestHelper helper, ServerPlayer player) {
        Block block = helper.getBlockState(AT).getBlock();
        useOn(helper, player, new ItemStack(Items.STICK), AT, Direction.NORTH);
        helper.assertBlockPresent(Blocks.AIR, AT);
        List<ItemStack> drops = takeDrops(helper);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1, block + " dropped " + drops);
        return drops.getFirst();
    }

    private static void placeBack(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        Block block = Block.byItem(stack.getItem());
        useOn(helper, player, stack, AT.below(), Direction.UP);
        helper.assertBlockPresent(block, AT);
    }

    private static void putDown(GameTestHelper helper, ServerPlayer player, Block block) {
        // Whatever was there from before drops its contents.
        helper.setBlock(AT, Blocks.AIR);
        takeDrops(helper);
        helper.setBlock(AT, block);
        BlockPos at = helper.absolutePos(AT);
        block.setPlacedBy(helper.getLevel(), at, helper.getLevel().getBlockState(at), player, new ItemStack(block));
    }

    /** Pick it up and put it down again, and check that nothing about it changed. */
    private static void roundTrip(GameTestHelper helper, ServerPlayer player) {
        CompoundTag before = data(helper);
        ItemStack stack = wrench(helper, player);
        placeBack(helper, player, stack);
        CompoundTag after = data(helper);
        helper.assertTrue(before.equals(after), "before: " + before + ", after: " + after);
    }

    private static void fill(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(AT);
        var energy = level.getCapability(Capabilities.Energy.BLOCK, at, null);
        var fluids = level.getCapability(Capabilities.Fluid.BLOCK, at, null);
        try (Transaction transaction = Transaction.openRoot()) {
            if (energy != null) energy.insert(12_345, transaction);
            if (fluids != null) {
                for (var fluid : List.of(Fluids.WATER, Fluids.LAVA, net.bentleybear.abracadabra.fluid.ModFluids.LIQUID_EXPERIENCE.fluid().get())) {
                    fluids.insert(FluidResource.of(fluid), 3000, transaction);
                }
            }
            transaction.commit();
        }
    }

    static void register() {
        add("wrench_keeps_everything_in_machines", helper -> {
            ServerPlayer player = sneaking(helper);
            for (MachineType type : MachineType.values()) {
                putDown(helper, player, Machines.block(type));
                MachineBlockEntity machine = helper.getBlockEntity(AT, MachineBlockEntity.class);
                for (int slot = 0; slot < machine.getContainerSize(); slot++) machine.setItem(slot, new ItemStack(Items.COAL, 5 + slot));
                machine.set(MachineSetting.REDSTONE, 1);
                machine.set(MachineSetting.OFFSET_X, 3);
                fill(helper);
                BlockState state = machine.getBlockState();
                for (int i = 0; i < 3; i++) {
                    ((MachineBlock) state.getBlock()).getTicker(helper.getLevel(), state, Machines.ENTITY.get()).tick(helper.getLevel(), machine.getBlockPos(), state, machine);
                }
                roundTrip(helper, player);
            }
            helper.succeed();
        });
        add("wrench_keeps_everything_in_furnaces", helper -> {
            ServerPlayer player = sneaking(helper);
            for (FurnaceTier tier : FurnaceTier.values()) {
                for (Augment mode : new Augment[] {null, Augment.FACTORY, Augment.GENERATOR}) {
                    putDown(helper, player, Furnaces.block(tier));
                    TierFurnaceEntity furnace = helper.getBlockEntity(AT, TierFurnaceEntity.class);
                    furnace.setItem(TierFurnaceEntity.AUGMENT_SPEED, new ItemStack(Furnaces.augment(Augment.SPEED)));
                    if (mode != null) furnace.setItem(TierFurnaceEntity.AUGMENT_MODE, new ItemStack(Furnaces.augment(mode)));
                    if (mode == null) {
                        furnace.setItem(TierFurnaceEntity.INPUT, new ItemStack(Items.RAW_IRON, 64));
                        furnace.setItem(TierFurnaceEntity.FUEL, new ItemStack(Items.COAL, 9));
                    } else if (mode == Augment.FACTORY) {
                        furnace.setItem(TierFurnaceEntity.FACTORY_INPUT + 2, new ItemStack(Items.RAW_IRON, 64));
                    } else {
                        furnace.setItem(TierFurnaceEntity.GENERATOR_FUEL, new ItemStack(Items.COAL, 9));
                    }
                    furnace.set(FurnaceSetting.AUTO_INPUT, 1);
                    furnace.set(FurnaceSetting.SIDE_UP, 4);
                    fill(helper);
                    BlockState state = furnace.getBlockState();
                    for (int i = 0; i < 7; i++) {
                        ((TierFurnaceBlock) state.getBlock()).getTicker(helper.getLevel(), state, Furnaces.ENTITY.get())
                                .tick(helper.getLevel(), furnace.getBlockPos(), state, furnace);
                    }
                    roundTrip(helper, player);
                }
            }
            helper.succeed();
        });
        add("wrench_keeps_furnace_skin", helper -> {
            ServerPlayer player = sneaking(helper);
            helper.setBlock(AT, Furnaces.block(FurnaceTier.IRON).defaultBlockState().setValue(TierFurnaceBlock.SKIN, TierFurnaceBlock.Skin.SPOOKY));
            placeBack(helper, player, wrench(helper, player));
            helper.assertTrue(helper.getBlockState(AT).getValue(TierFurnaceBlock.SKIN) == TierFurnaceBlock.Skin.SPOOKY, "lost its skin");
            helper.succeed();
        });
        add("wrench_keeps_plant_pot", helper -> {
            ServerPlayer player = sneaking(helper);
            putDown(helper, player, ModBlocks.PLANT_POT.get());
            entity(helper).setItem(0, new ItemStack(Items.DIRT));
            entity(helper).setItem(1, new ItemStack(Items.WHEAT_SEEDS));
            entity(helper).setItem(3, new ItemStack(Items.WHEAT, 7));
            helper.runAfterDelay(5, () -> {
                roundTrip(helper, player);
                helper.succeed();
            });
        });
        add("wrench_gives_plain_item_for_untouched", helper -> {
            ServerPlayer player = sneaking(helper);
            List<Block> blocks = new ArrayList<>(List.of(ModBlocks.PLANT_POT.get()));
            blocks.addAll(net.bentleybear.abracadabra.casting.Casting.blocks());
            for (MachineType type : MachineType.values()) blocks.add(Machines.block(type));
            for (FurnaceTier tier : FurnaceTier.values()) blocks.add(Furnaces.block(tier));
            for (Block block : blocks) {
                putDown(helper, player, block);
                ItemStack stack = wrench(helper, player);
                helper.assertTrue(ItemStack.isSameItemSameComponents(stack, new ItemStack(block)), stack + " has " + stack.getComponentsPatch());
            }
            helper.succeed();
        });
        add("wrenched_machine_works_in_front_again", helper -> {
            ServerPlayer player = sneaking(helper);
            helper.setBlock(AT, Machines.block(MachineType.ADVANCED_BLOCK_BREAKER).defaultBlockState().setValue(MachineBlock.FACING, Direction.UP));
            helper.getBlockEntity(AT, MachineBlockEntity.class).set(MachineSetting.REDSTONE, 1);
            placeBack(helper, player, wrench(helper, player));
            MachineBlockEntity machine = helper.getBlockEntity(AT, MachineBlockEntity.class);
            helper.assertTrue(machine.facing() != Direction.UP, "faces the same way, so this tests nothing");
            helper.assertTrue(machine.center().equals(machine.getBlockPos().relative(machine.facing())), "doesn't work in front");
            helper.assertTrue(machine.isSet(MachineSetting.REDSTONE), "lost a setting");
            helper.succeed();
        });
        add("wrench_leaves_others_accessor_alone", helper -> {
            ServerPlayer owner = player(helper, 8.5, 1, 8.5);
            ServerPlayer player = sneaking(helper);
            putDown(helper, owner, Machines.block(MachineType.PLAYER_ACCESSOR));
            useOn(helper, player, new ItemStack(Items.STICK), AT, Direction.NORTH);
            helper.assertBlockPresent(Machines.block(MachineType.PLAYER_ACCESSOR), AT);
            owner.setShiftKeyDown(true);
            wrench(helper, owner);
            helper.succeed();
        });
    }
}
