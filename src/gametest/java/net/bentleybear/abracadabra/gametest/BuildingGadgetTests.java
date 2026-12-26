package net.bentleybear.abracadabra.gametest;

import static net.bentleybear.abracadabra.gametest.GameTests.add;
import static net.bentleybear.abracadabra.gametest.GameTests.player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCutPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Copy;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Cut;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Paste;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Surface;

import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** The gadgets of Building Gadgets 2. A block takes a second to place, and one placed over another takes two. */
final class BuildingGadgetTests {

    private BuildingGadgetTests() {
    }

    private static final BlockPos FLOOR = new BlockPos(8, 0, 8);
    private static final int POWER = 100_000;

    private static ItemStack hold(ServerPlayer player, Supplier<? extends Item> item, int power) {
        ItemStack gadget = new ItemStack(item.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, gadget);
        try (Transaction transaction = Transaction.openRoot()) {
            player.getMainHandItem().getCapability(Capabilities.Energy.ITEM, ItemAccess.forPlayerInteraction(player, InteractionHand.MAIN_HAND)).insert(power, transaction);
            transaction.commit();
        }
        return player.getMainHandItem();
    }

    private static int power(ServerPlayer player) {
        return player.getMainHandItem().getCapability(Capabilities.Energy.ITEM, null).getAmountAsInt();
    }

    /** Right-click the block with the held gadget. */
    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos at, boolean sneak) {
        player.setShiftKeyDown(sneak);
        // The floor is seen from above, where a line to a block's middle would hit the one before it.
        player.lookAt(Anchor.EYES, Vec3.atCenterOf(helper.absolutePos(at)).add(0, at.getY() == 0 ? 0.49 : 0, 0));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
    }

    private static void undo(GameTestHelper helper, ServerPlayer player) {
        ItemStack gadget = player.getMainHandItem();
        ((BaseGadget) gadget.getItem()).undo(helper.getLevel(), player, gadget);
    }

    private static int count(GameTestHelper helper, Block block, int y) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(1, y, 1, 22, y, 22)) {
            if (helper.getBlockState(pos).is(block)) count++;
        }
        return count;
    }

    private static void check(GameTestHelper helper, String what, Object expected, Object actual) {
        helper.assertTrue(expected.equals(actual), what + ": expected " + expected + ", got " + actual);
    }

    static void register() {
        add("building_gadget_builds_from_the_inventory_and_undoes", helper -> {
            ServerPlayer player = player(helper, 6.5, 1, 8.5);
            ItemStack gadget = hold(player, Registration.Building_Gadget, POWER);
            check(helper, "power", POWER, power(player));
            GadgetNBT.setMode(gadget, new Surface(false));
            GadgetNBT.setToolRange(gadget, 3);
            GadgetNBT.setGadgetBlockState(gadget, Blocks.GOLD_BLOCK.defaultBlockState());
            player.getInventory().setItem(9, new ItemStack(Items.GOLD_BLOCK, 7));
            use(helper, player, FLOOR, false);
            helper.runAfterDelay(50, () -> {
                // Nine places, but only blocks for seven.
                check(helper, "blocks placed", 7, count(helper, Blocks.GOLD_BLOCK, 1));
                check(helper, "blocks left", 0, player.getInventory().countItem(Items.GOLD_BLOCK));
                // All nine are paid for up front, as in Building Gadgets 2.
                check(helper, "power", POWER - 9 * 50, power(player));
                undo(helper, player);
            });
            helper.runAfterDelay(100, () -> {
                check(helper, "blocks after undoing", 0, count(helper, Blocks.GOLD_BLOCK, 1));
                check(helper, "blocks given back", 7, player.getInventory().countItem(Items.GOLD_BLOCK));
                helper.succeed();
            });
        });
        add("building_gadget_needs_power", helper -> {
            ServerPlayer player = player(helper, 6.5, 1, 8.5);
            ItemStack gadget = hold(player, Registration.Building_Gadget, 120);
            GadgetNBT.setMode(gadget, new Surface(false));
            GadgetNBT.setToolRange(gadget, 3);
            GadgetNBT.setGadgetBlockState(gadget, Blocks.GOLD_BLOCK.defaultBlockState());
            player.getInventory().setItem(9, new ItemStack(Items.GOLD_BLOCK, 64));
            use(helper, player, FLOOR, false);
            helper.runAfterDelay(50, () -> {
                check(helper, "blocks placed", 2, count(helper, Blocks.GOLD_BLOCK, 1));
                check(helper, "blocks left", 62, player.getInventory().countItem(Items.GOLD_BLOCK));
                helper.succeed();
            });
        });
        add("building_gadget_uses_a_bound_chest", helper -> {
            ServerPlayer player = player(helper, 6.5, 1, 8.5);
            ItemStack gadget = hold(player, Registration.Building_Gadget, POWER);
            BlockPos chest = new BlockPos(8, 1, 4);
            helper.setBlock(chest, Blocks.CHEST);
            helper.getBlockEntity(chest, ChestBlockEntity.class).setItem(0, new ItemStack(Items.GOLD_BLOCK, 20));
            GadgetNBT.toggleSetting(gadget, GadgetNBT.ToggleableSettings.BIND.getName());
            use(helper, player, chest, true);
            gadget = player.getMainHandItem();
            helper.assertTrue(GadgetNBT.getBoundPos(gadget) != null, "the chest wasn't bound");
            GadgetNBT.setMode(gadget, new Surface(false));
            GadgetNBT.setToolRange(gadget, 3);
            GadgetNBT.setGadgetBlockState(gadget, Blocks.GOLD_BLOCK.defaultBlockState());
            use(helper, player, FLOOR, false);
            helper.runAfterDelay(50, () -> {
                check(helper, "blocks placed", 9, count(helper, Blocks.GOLD_BLOCK, 1));
                check(helper, "blocks in the chest", 11, helper.getBlockEntity(chest, ChestBlockEntity.class).getItem(0).getCount());
                helper.succeed();
            });
        });
        add("exchanging_gadget_swaps_blocks", helper -> {
            ServerPlayer player = player(helper, 6.5, 1, 8.5);
            ItemStack gadget = hold(player, Registration.Exchanging_Gadget, POWER);
            GadgetNBT.setMode(gadget, new Surface(true));
            GadgetNBT.setToolRange(gadget, 3);
            GadgetNBT.setGadgetBlockState(gadget, Blocks.GOLD_BLOCK.defaultBlockState());
            helper.setBlock(FLOOR, Blocks.OAK_PLANKS);
            helper.setBlock(FLOOR.north(), Blocks.OAK_PLANKS);
            helper.setBlock(FLOOR.east(5), Blocks.OAK_PLANKS);
            player.getInventory().setItem(9, new ItemStack(Items.GOLD_BLOCK, 64));
            use(helper, player, FLOOR, false);
            helper.runAfterDelay(80, () -> {
                // Only the same kind of block changes.
                check(helper, "blocks placed", 2, count(helper, Blocks.GOLD_BLOCK, 0));
                check(helper, "blocks left", 62, player.getInventory().countItem(Items.GOLD_BLOCK));
                check(helper, "planks returned", 2, player.getInventory().countItem(Items.OAK_PLANKS));
                check(helper, "power", POWER - 2 * 100, power(player));
                helper.succeed();
            });
        });
        add("copy_paste_gadget_copies", helper -> {
            ServerPlayer player = player(helper, 6.5, 1, 8.5);
            ItemStack gadget = hold(player, Registration.CopyPaste_Gadget, POWER);
            // Nothing is copied yet, so nothing happens.
            GadgetNBT.setMode(gadget, new Paste());
            use(helper, player, FLOOR, false);
            GadgetNBT.setMode(player.getMainHandItem(), new Copy());
            BlockPos start = new BlockPos(8, 1, 3);
            helper.setBlock(start, Blocks.GOLD_BLOCK);
            helper.setBlock(start.east(), Blocks.OAK_PLANKS);
            use(helper, player, start, false);
            use(helper, player, start.east(), true);
            player.getInventory().setItem(9, new ItemStack(Items.GOLD_BLOCK));
            player.getInventory().setItem(10, new ItemStack(Items.OAK_PLANKS));
            GadgetNBT.setMode(player.getMainHandItem(), new Paste());
            use(helper, player, new BlockPos(8, 0, 12), false);
            helper.runAfterDelay(50, () -> {
                helper.assertBlockPresent(Blocks.GOLD_BLOCK, new BlockPos(8, 1, 12));
                helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(9, 1, 12));
                helper.assertBlockPresent(Blocks.GOLD_BLOCK, start);
                check(helper, "blocks left", 0, player.getInventory().countItem(Items.GOLD_BLOCK));
                check(helper, "power", POWER - 2 * 50, power(player));
                helper.succeed();
            });
        });
        add("cut_paste_gadget_moves_a_chest_with_its_items", helper -> {
            ServerPlayer player = player(helper, 6.5, 1, 8.5);
            ItemStack gadget = hold(player, Registration.CutPaste_Gadget, POWER);
            GadgetNBT.setMode(gadget, new Paste());
            use(helper, player, FLOOR, false);
            GadgetNBT.setMode(player.getMainHandItem(), new Cut());
            BlockPos start = new BlockPos(8, 1, 3);
            helper.setBlock(start, Blocks.CHEST);
            helper.getBlockEntity(start, ChestBlockEntity.class).setItem(5, new ItemStack(Items.DIAMOND, 3));
            use(helper, player, start, false);
            use(helper, player, start, true);
            ItemStack held = player.getMainHandItem();
            ((GadgetCutPaste) held.getItem()).cutAndStore(player, held);
            helper.runAfterDelay(50, () -> {
                helper.assertBlockPresent(Blocks.AIR, start);
                GadgetNBT.setMode(player.getMainHandItem(), new Paste());
                use(helper, player, new BlockPos(8, 0, 12), false);
            });
            helper.runAfterDelay(100, () -> {
                ItemStack moved = helper.getBlockEntity(new BlockPos(8, 1, 12), ChestBlockEntity.class).getItem(5);
                helper.assertTrue(moved.is(Items.DIAMOND) && moved.getCount() == 3, "the chest holds " + moved);
                helper.assertEntityNotPresent(net.minecraft.world.entity.EntityTypes.ITEM);
                helper.succeed();
            });
        });
        add("destruction_gadget_destroys_and_undoes", helper -> {
            ServerPlayer player = player(helper, 6.5, 1, 8.5);
            ItemStack gadget = hold(player, Registration.Destruction_Gadget, POWER);
            for (BlockPos pos : BlockPos.betweenClosed(10, 1, 6, 12, 3, 10)) helper.setBlock(pos, Blocks.GOLD_BLOCK);
            helper.setBlock(new BlockPos(11, 2, 8), Blocks.BEDROCK);
            GadgetNBT.setToolValue(gadget, 1, GadgetNBT.IntSettings.LEFT.getName());
            GadgetNBT.setToolValue(gadget, 1, GadgetNBT.IntSettings.RIGHT.getName());
            GadgetNBT.setToolValue(gadget, 2, GadgetNBT.IntSettings.DEPTH.getName());
            use(helper, player, new BlockPos(10, 2, 8), false);
            helper.runAfterDelay(50, () -> {
                check(helper, "gold left", 9, count(helper, Blocks.GOLD_BLOCK, 2));
                helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(11, 2, 8));
                check(helper, "drops", 0, player.getInventory().countItem(Items.GOLD_BLOCK));
                undo(helper, player);
            });
            helper.runAfterDelay(100, () -> {
                check(helper, "gold after undoing", 14, count(helper, Blocks.GOLD_BLOCK, 2));
                helper.succeed();
            });
        });
        add("gadget_builds_survive_saving", helper -> {
            GadgetData data = GadgetData.get(helper.getLevel().getServer().overworld());
            java.util.UUID id = java.util.UUID.randomUUID();
            ArrayList<StatePos> build = new ArrayList<>(List.of(new StatePos(Blocks.GOLD_BLOCK.defaultBlockState(), BlockPos.ZERO),
                    new StatePos(Blocks.OAK_STAIRS.defaultBlockState(), new BlockPos(1, 0, 0))));
            data.addToCopyPaste(id, build);
            var ops = helper.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            GadgetData loaded = GadgetData.CODEC.parse(ops, GadgetData.CODEC.encodeStart(ops, data).getOrThrow()).getOrThrow();
            check(helper, "the build", build, loaded.getCopyPasteList(id, false));
            data.getCopyPasteList(id, true);
            helper.succeed();
        });
        add("building_gadgets_have_recipes", helper -> {
            for (String name : List.of("gadget_building", "gadget_exchanging", "gadget_copy_paste", "gadget_cut_paste", "gadget_destruction", "template_manager")) {
                helper.assertTrue(helper.getLevel().getServer().getRecipeManager()
                        .byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(Abracadabra.MODID, name))).isPresent(), "no recipe for " + name);
            }
            helper.succeed();
        });
    }
}
