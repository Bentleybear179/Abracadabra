package net.bentleybear.abracadabra.gametest;

import static net.bentleybear.abracadabra.gametest.GameTests.add;
import static net.bentleybear.abracadabra.gametest.GameTests.player;
import static net.bentleybear.abracadabra.gametest.GameTests.useOn;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import net.bentleybear.abracadabra.furnace.Augment;
import net.bentleybear.abracadabra.furnace.FurnaceMenu;
import net.bentleybear.abracadabra.furnace.FurnaceSetting;
import net.bentleybear.abracadabra.furnace.FurnaceTier;
import net.bentleybear.abracadabra.furnace.Furnaces;
import net.bentleybear.abracadabra.furnace.TierFurnaceBlock;
import net.bentleybear.abracadabra.furnace.TierFurnaceEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** The furnaces with their augments, upgrades and tools. */
final class FurnaceTests {

    private FurnaceTests() {
    }

    private static final BlockPos AT = new BlockPos(5, 2, 5);

    /** Facing north. */
    private static TierFurnaceEntity place(GameTestHelper helper, FurnaceTier tier, BlockPos pos, Player owner, Augment... augments) {
        helper.setBlock(pos, Furnaces.block(tier));
        BlockPos at = helper.absolutePos(pos);
        Furnaces.block(tier).setPlacedBy(helper.getLevel(), at, helper.getLevel().getBlockState(at), owner, ItemStack.EMPTY);
        TierFurnaceEntity furnace = helper.getBlockEntity(pos, TierFurnaceEntity.class);
        for (Augment augment : augments) furnace.setItem(augment.slot, new ItemStack(Furnaces.augment(augment)));
        return furnace;
    }

    private static TierFurnaceEntity place(GameTestHelper helper, FurnaceTier tier, Augment... augments) {
        return place(helper, tier, AT, null, augments);
    }

    private static int power(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(Capabilities.Energy.BLOCK, helper.absolutePos(pos), null).getAmountAsInt();
    }

    private static int charge(GameTestHelper helper, BlockPos pos) {
        try (Transaction transaction = Transaction.openRoot()) {
            int added = helper.getLevel().getCapability(Capabilities.Energy.BLOCK, helper.absolutePos(pos), null).insert(Integer.MAX_VALUE, transaction);
            transaction.commit();
            return added;
        }
    }

    private static void check(GameTestHelper helper, ItemStack stack, Item item, int count) {
        helper.assertTrue(stack.is(item) && stack.getCount() == count, "expected " + count + " " + item + ", got " + stack);
    }

    private static void check(GameTestHelper helper, String what, int value, int expected) {
        helper.assertTrue(value == expected, what + " is " + value + ", not " + expected);
    }

    /** Smelts raw iron with coal and checks that nothing is done a bit before the time is up, and as much as should be a bit after. */
    private static void speedTest(String name, FurnaceTier tier, Item input, Item result, int ticks, int count, Augment... augments) {
        add(name, helper -> {
            TierFurnaceEntity furnace = place(helper, tier, augments);
            furnace.setItem(TierFurnaceEntity.INPUT, new ItemStack(input, count));
            furnace.setItem(TierFurnaceEntity.FUEL, new ItemStack(Items.COAL, 4));
            if (ticks > 4) {
                helper.runAfterDelay(ticks - 3, () -> helper.assertTrue(furnace.getItem(TierFurnaceEntity.OUTPUT).isEmpty(), "too fast"));
            }
            helper.runAfterDelay(ticks + 3, () -> {
                check(helper, furnace.getItem(TierFurnaceEntity.OUTPUT), result, count);
                helper.succeed();
            });
        });
    }

    static void register() {
        speedTest("furnace_speed_iron", FurnaceTier.IRON, Items.RAW_IRON, Items.IRON_INGOT, 160, 1);
        speedTest("furnace_speed_diamond", FurnaceTier.DIAMOND, Items.RAW_IRON, Items.IRON_INGOT, 80, 1);
        speedTest("furnace_smelts_whole_batches", FurnaceTier.UNOBTAINIUM, Items.RAW_IRON, Items.IRON_INGOT, 1, 64);
        speedTest("furnace_speed_augment", FurnaceTier.DIAMOND, Items.RAW_IRON, Items.IRON_INGOT, 40, 1, Augment.SPEED);
        speedTest("furnace_fuel_augment", FurnaceTier.DIAMOND, Items.RAW_IRON, Items.IRON_INGOT, 100, 1, Augment.FUEL);
        speedTest("furnace_blasting_augment", FurnaceTier.DIAMOND, Items.RAW_IRON, Items.IRON_INGOT, 40, 1, Augment.BLASTING);
        speedTest("furnace_smoking_augment", FurnaceTier.DIAMOND, Items.BEEF, Items.COOKED_BEEF, 40, 1, Augment.SMOKING);

        // One coal smelts 8 things, 16 with the fuel augment and 4 with speed.
        for (Object[] row : new Object[][] {{"plain", 8, new Augment[0]}, {"speed", 4, new Augment[] {Augment.SPEED}}, {"fuel", 12, new Augment[] {Augment.FUEL}}}) {
            add("furnace_coal_lasts_" + row[0], helper -> {
                TierFurnaceEntity furnace = place(helper, FurnaceTier.NETHERITE, (Augment[]) row[2]);
                furnace.setItem(TierFurnaceEntity.INPUT, new ItemStack(Items.RAW_IRON, 64));
                furnace.setItem(TierFurnaceEntity.FUEL, new ItemStack(Items.COAL));
                helper.runAfterDelay(150, () -> {
                    int made = furnace.getItem(TierFurnaceEntity.OUTPUT).getCount();
                    int expected = (int) row[1];
                    // Rounding to whole ticks makes these fast ones a bit better with augments.
                    helper.assertTrue(made >= expected && made <= expected * 1.5, "made " + made);
                    helper.succeed();
                });
            });
        }
        add("furnace_augments_limit_what_goes_in", helper -> {
            TierFurnaceEntity furnace = place(helper, FurnaceTier.IRON, Augment.BLASTING);
            helper.assertTrue(furnace.canPlaceItem(TierFurnaceEntity.INPUT, new ItemStack(Items.RAW_IRON)), "ore");
            helper.assertFalse(furnace.canPlaceItem(TierFurnaceEntity.INPUT, new ItemStack(Items.BEEF)), "beef");
            furnace.setItem(TierFurnaceEntity.AUGMENT_RECIPES, new ItemStack(Furnaces.augment(Augment.SMOKING)));
            helper.assertFalse(furnace.canPlaceItem(TierFurnaceEntity.INPUT, new ItemStack(Items.RAW_IRON)), "ore in smoker");
            helper.assertTrue(furnace.canPlaceItem(TierFurnaceEntity.INPUT, new ItemStack(Items.BEEF)), "beef in smoker");
            helper.assertFalse(furnace.canPlaceItem(TierFurnaceEntity.AUGMENT_SPEED, new ItemStack(Furnaces.augment(Augment.FACTORY))), "wrong augment slot");
            helper.succeed();
        });
        add("furnace_dries_sponge_into_bucket", helper -> {
            TierFurnaceEntity furnace = place(helper, FurnaceTier.NETHERITE);
            furnace.setItem(TierFurnaceEntity.INPUT, new ItemStack(Items.WET_SPONGE));
            furnace.setItem(TierFurnaceEntity.FUEL, new ItemStack(Items.LAVA_BUCKET));
            helper.succeedWhen(() -> check(helper, furnace.getItem(TierFurnaceEntity.FUEL), Items.WATER_BUCKET, 1));
        });
        add("furnace_waits_for_redstone", helper -> {
            TierFurnaceEntity furnace = place(helper, FurnaceTier.NETHERITE);
            furnace.set(FurnaceSetting.REDSTONE, 2);
            furnace.setItem(TierFurnaceEntity.INPUT, new ItemStack(Items.RAW_IRON));
            furnace.setItem(TierFurnaceEntity.FUEL, new ItemStack(Items.COAL));
            helper.runAfterDelay(20, () -> {
                check(helper, furnace.getItem(TierFurnaceEntity.FUEL), Items.COAL, 1);
                helper.setBlock(AT.east(), Blocks.REDSTONE_BLOCK);
            });
            helper.runAfterDelay(40, () -> {
                check(helper, furnace.getItem(TierFurnaceEntity.OUTPUT), Items.IRON_INGOT, 1);
                helper.succeed();
            });
        });
        add("furnace_gives_experience", helper -> {
            TierFurnaceEntity furnace = place(helper, FurnaceTier.UNOBTAINIUM);
            furnace.setItem(TierFurnaceEntity.INPUT, new ItemStack(Items.RAW_GOLD, 64));
            furnace.setItem(TierFurnaceEntity.FUEL, new ItemStack(Items.COAL));
            helper.runAfterDelay(10, () -> {
                ServerPlayer player = player(helper, 5.5, 1, 3.5);
                FurnaceMenu menu = (FurnaceMenu) furnace.createMenu(1, player.getInventory(), player);
                player.containerMenu = menu;
                menu.clicked(TierFurnaceEntity.OUTPUT, 0, ContainerInput.QUICK_MOVE, player);
                check(helper, "ingots", player.getInventory().countItem(Items.GOLD_INGOT), 64);
                helper.assertEntityPresent(EntityTypes.EXPERIENCE_ORB);
                helper.succeed();
            });
        });

        // --------------------------------------------------
        // FACTORY AND GENERATOR
        // --------------------------------------------------

        add("factory_needs_power", helper -> {
            TierFurnaceEntity furnace = place(helper, FurnaceTier.OBSIDIAN, Augment.FACTORY);
            for (int i = 0; i < 6; i++) furnace.setItem(TierFurnaceEntity.FACTORY_INPUT + i, new ItemStack(Items.RAW_IRON));
            helper.runAfterDelay(40, () -> {
                helper.assertTrue(furnace.getItem(TierFurnaceEntity.FACTORY_OUTPUT).isEmpty(), "works without power");
                check(helper, "charge", charge(helper, AT), 1_000_000);
            });
            helper.runAfterDelay(70, () -> {
                for (int i = 0; i < 6; i++) check(helper, furnace.getItem(TierFurnaceEntity.FACTORY_OUTPUT + i), Items.IRON_INGOT, 1);
                check(helper, "power", power(helper, AT), 1_000_000 - 6 * 4000);
                helper.succeed();
            });
        });
        add("factory_splits_inputs", helper -> {
            TierFurnaceEntity furnace = place(helper, FurnaceTier.SILVER, Augment.FACTORY);
            furnace.set(FurnaceSetting.AUTO_SPLIT, 1);
            charge(helper, AT);
            furnace.setItem(TierFurnaceEntity.FACTORY_INPUT + 1, new ItemStack(Items.RAW_IRON, 41));
            helper.runAfterDelay(20, () -> {
                int[] counts = IntStream.range(0, 6).map(i -> furnace.getItem(TierFurnaceEntity.FACTORY_INPUT + i).getCount()).toArray();
                helper.assertTrue(counts[0] == 0 && counts[5] == 0 && IntStream.of(counts).sum() == 41
                        && IntStream.range(1, 5).allMatch(i -> counts[i] == 10 || counts[i] == 11), java.util.Arrays.toString(counts));
                helper.succeed();
            });
        });
        for (FurnaceTier tier : new FurnaceTier[] {FurnaceTier.ALLTHEMODIUM, FurnaceTier.VIBRANIUM, FurnaceTier.UNOBTAINIUM, FurnaceTier.RAINBOW}) {
            add("factory_splits_inputs_" + tier.name().toLowerCase(), helper -> {
                ServerPlayer player = player(helper, 5.5, 1, 3.5);
                TierFurnaceEntity furnace = place(helper, tier, Augment.FACTORY);
                var menu = furnace.createMenu(1, player.getInventory(), player);
                helper.assertTrue(menu.clickMenuButton(player, FurnaceMenu.buttonId(FurnaceSetting.AUTO_SPLIT, 1)), "no such button");
                furnace.setItem(TierFurnaceEntity.FACTORY_INPUT + 1, new ItemStack(Items.RAW_IRON, 64));
                // Without power they stay where they are.
                helper.runAfterDelay(5, () -> {
                    int[] counts = IntStream.range(0, 6).map(i -> furnace.getItem(TierFurnaceEntity.FACTORY_INPUT + i).getCount()).toArray();
                    helper.assertTrue(IntStream.of(counts).sum() == 64 && IntStream.of(counts).allMatch(count -> count == 10 || count == 11), java.util.Arrays.toString(counts));
                    charge(helper, AT);
                });
                helper.runAfterDelay(35, () -> {
                    int made = IntStream.range(0, 6).map(i -> furnace.getItem(TierFurnaceEntity.FACTORY_OUTPUT + i).getCount()).sum();
                    check(helper, "ingots", made, 64);
                    helper.succeed();
                });
            });
        }
        add("generator_burns_and_pushes_power", helper -> {
            // Below it, where its output is by default, a factory takes the power.
            place(helper, FurnaceTier.DIAMOND, AT.below(), null, Augment.FACTORY);
            TierFurnaceEntity furnace = place(helper, FurnaceTier.IRON, Augment.GENERATOR);
            furnace.setItem(TierFurnaceEntity.GENERATOR_FUEL, new ItemStack(Items.OAK_PLANKS));
            check(helper, "power taken by a generator", charge(helper, AT), 0);
            helper.runAfterDelay(180, () -> {
                check(helper, "power", power(helper, AT) + power(helper, AT.below()), 300 * 20);
                check(helper, "power left", power(helper, AT), 0);
                helper.succeed();
            });
        });
        for (Object[] row : new Object[][] {
                {"blasting", Items.IRON_INGOT, 20_000, new Augment[] {Augment.GENERATOR, Augment.BLASTING}},
                {"smoking", Items.APPLE, 4 * 800 * 20, new Augment[] {Augment.GENERATOR, Augment.SMOKING}},
                {"speed", Items.COAL, 16_000, new Augment[] {Augment.GENERATOR, Augment.SPEED}},
                {"fuel", Items.COAL, 64_000, new Augment[] {Augment.GENERATOR, Augment.FUEL}}}) {
            add("generator_fuel_" + row[0], helper -> {
                TierFurnaceEntity furnace = place(helper, FurnaceTier.NETHERITE, (Augment[]) row[3]);
                ItemStack fuel = new ItemStack((Item) row[1]);
                helper.assertTrue(furnace.canPlaceItem(TierFurnaceEntity.GENERATOR_FUEL, fuel), "not a fuel");
                helper.assertFalse(furnace.canPlaceItem(TierFurnaceEntity.GENERATOR_FUEL, new ItemStack(Items.STONE)), "stone is a fuel");
                furnace.setItem(TierFurnaceEntity.GENERATOR_FUEL, fuel);
                helper.runAfterDelay(120, () -> {
                    check(helper, "power", power(helper, AT), (int) row[2]);
                    helper.succeed();
                });
            });
        }
        add("furnace_mode_change_drops_items", helper -> {
            TierFurnaceEntity furnace = place(helper, FurnaceTier.IRON);
            furnace.setItem(TierFurnaceEntity.INPUT, new ItemStack(Items.RAW_IRON, 5));
            helper.runAfterDelay(5, () -> furnace.setItem(TierFurnaceEntity.AUGMENT_MODE, new ItemStack(Furnaces.augment(Augment.FACTORY))));
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(furnace.getItem(TierFurnaceEntity.INPUT).isEmpty(), "still in there");
                helper.assertItemEntityCountIs(Items.RAW_IRON, AT, 3, 5);
                helper.succeed();
            });
        });
        add("rainbow_power_needs_all_furnaces", helper -> {
            ServerPlayer player = player(helper, 1.5, 1, 8.5);
            place(helper, FurnaceTier.UNOBTAINIUM, AT.below(), player, Augment.FACTORY);
            TierFurnaceEntity rainbow = place(helper, FurnaceTier.RAINBOW, AT, player, Augment.GENERATOR);
            List<TierFurnaceEntity> others = new ArrayList<>();
            for (int i = 0; i < 9; i++) {
                others.add(place(helper, FurnaceTier.values()[i], new BlockPos(i % 5 * 2, 1, i / 5 * 2), player, Augment.GENERATOR));
            }
            for (int i = 0; i < 8; i++) others.get(i).setItem(TierFurnaceEntity.GENERATOR_FUEL, new ItemStack(Items.COAL_BLOCK));
            helper.runAfterDelay(20, () -> {
                check(helper, "power without all", power(helper, AT.below()), 0);
                others.get(8).setItem(TierFurnaceEntity.GENERATOR_FUEL, new ItemStack(Items.COAL_BLOCK));
            });
            helper.runAfterDelay(30, () -> {
                int power = power(helper, AT.below());
                helper.assertTrue(power >= 400_000 && power <= 550_000 && power % 50_000 == 0, "power " + power);
                helper.assertTrue(rainbow.getBlockState().toString().contains("rainbow_power=true"), "doesn't look like it");
                helper.succeed();
            });
        });

        // --------------------------------------------------
        // MOVING ITEMS
        // --------------------------------------------------

        add("furnace_sides", helper -> {
            TierFurnaceEntity furnace = place(helper, FurnaceTier.IRON);
            ItemStack ore = new ItemStack(Items.RAW_IRON);
            ItemStack coal = new ItemStack(Items.COAL);
            helper.assertTrue(furnace.canPlaceItemThroughFace(TierFurnaceEntity.INPUT, ore, Direction.UP), "top takes ore");
            helper.assertFalse(furnace.canPlaceItemThroughFace(TierFurnaceEntity.INPUT, ore, Direction.EAST), "side takes ore");
            helper.assertTrue(furnace.canPlaceItemThroughFace(TierFurnaceEntity.FUEL, coal, Direction.EAST), "side takes fuel");
            helper.assertTrue(furnace.canTakeItemThroughFace(TierFurnaceEntity.OUTPUT, ore, Direction.DOWN), "bottom gives");
            helper.assertFalse(furnace.canTakeItemThroughFace(TierFurnaceEntity.OUTPUT, ore, Direction.UP), "top gives");
            // It faces north, so west is on the right of someone looking at it.
            furnace.set(FurnaceSetting.SIDE_RIGHT, 2);
            helper.assertTrue(furnace.canTakeItemThroughFace(TierFurnaceEntity.OUTPUT, ore, Direction.WEST), "right gives");
            helper.assertFalse(furnace.canTakeItemThroughFace(TierFurnaceEntity.OUTPUT, ore, Direction.EAST), "left gives");
            helper.succeed();
        });
        add("furnace_auto_input_and_output", helper -> {
            TierFurnaceEntity furnace = place(helper, FurnaceTier.NETHERITE);
            furnace.set(FurnaceSetting.AUTO_INPUT, 1);
            furnace.set(FurnaceSetting.AUTO_OUTPUT, 1);
            helper.setBlock(AT.above(), Blocks.CHEST);
            helper.setBlock(AT.east(), Blocks.CHEST);
            helper.setBlock(AT.below(), Blocks.CHEST);
            helper.getBlockEntity(AT.above(), ChestBlockEntity.class).setItem(0, new ItemStack(Items.RAW_IRON, 10));
            helper.getBlockEntity(AT.east(), ChestBlockEntity.class).setItem(0, new ItemStack(Items.COAL, 2));
            helper.succeedWhen(() -> check(helper, helper.getBlockEntity(AT.below(), ChestBlockEntity.class).getItem(0), Items.IRON_INGOT, 10));
        });

        // --------------------------------------------------
        // ITEMS
        // --------------------------------------------------

        add("upgrades_keep_everything", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 3.5);
            helper.setBlock(AT, Blocks.FURNACE);
            FurnaceBlockEntity stone = helper.getBlockEntity(AT, FurnaceBlockEntity.class);
            stone.setItem(0, new ItemStack(Items.RAW_IRON, 32));
            stone.setItem(1, new ItemStack(Items.COAL, 3));
            stone.setItem(2, new ItemStack(Items.IRON_INGOT, 4));
            String[] steps = {"stone_to_copper", "copper_to_iron", "iron_to_silver", "silver_to_gold", "gold_to_diamond", "diamond_to_crystal", "crystal_to_obsidian",
                    "obsidian_to_netherite", "netherite_to_allthemodium", "allthemodium_to_vibranium", "vibranium_to_unobtainium"};
            for (String step : steps) {
                ItemStack kit = new ItemStack(Furnaces.kits().get("furnace_upgrade_" + step).get());
                useOn(helper, player, kit, AT, Direction.NORTH);
                helper.assertTrue(kit.isEmpty(), step + " isn't used up");
                TierFurnaceEntity furnace = helper.getBlockEntity(AT, TierFurnaceEntity.class);
                helper.assertTrue(step.endsWith("_" + furnace.tier().name().toLowerCase()), step + " made " + furnace.tier());
                check(helper, furnace.getItem(TierFurnaceEntity.INPUT), Items.RAW_IRON, 32);
                check(helper, furnace.getItem(TierFurnaceEntity.FUEL), Items.COAL, 3);
                check(helper, furnace.getItem(TierFurnaceEntity.OUTPUT), Items.IRON_INGOT, 4);
                furnace.set(FurnaceSetting.AUTO_SPLIT, 1);
            }
            helper.assertItemEntityNotPresent(Items.RAW_IRON);
            helper.succeed();
        });
        add("upgraded_furnace_holds_more_power", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 3.5);
            place(helper, FurnaceTier.IRON, Augment.FACTORY);
            check(helper, "charge", charge(helper, AT), 80_000);
            useOn(helper, player, new ItemStack(Furnaces.kits().get("furnace_upgrade_iron_to_gold").get()), AT, Direction.NORTH);
            check(helper, "charge after", charge(helper, AT), 120_000);
            helper.succeed();
        });
        add("wrong_upgrade_does_nothing", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 3.5);
            player.setShiftKeyDown(true);
            place(helper, FurnaceTier.IRON);
            ItemStack kit = new ItemStack(Furnaces.kits().get("furnace_upgrade_gold_to_diamond").get());
            useOn(helper, player, kit, AT, Direction.NORTH);
            helper.assertBlockPresent(Furnaces.block(FurnaceTier.IRON), AT);
            helper.assertFalse(kit.isEmpty(), "used up");
            helper.succeed();
        });
        add("augments_go_in_by_hand", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 3.5);
            TierFurnaceEntity furnace = place(helper, FurnaceTier.IRON);
            useOn(helper, player, new ItemStack(Furnaces.augment(Augment.SPEED)), AT, Direction.NORTH);
            check(helper, furnace.getItem(TierFurnaceEntity.AUGMENT_SPEED), Furnaces.augment(Augment.SPEED), 1);
            useOn(helper, player, new ItemStack(Furnaces.augment(Augment.FUEL), 2), AT, Direction.NORTH);
            check(helper, furnace.getItem(TierFurnaceEntity.AUGMENT_SPEED), Furnaces.augment(Augment.FUEL), 1);
            check(helper, "augments back", player.getInventory().countItem(Furnaces.augment(Augment.SPEED)), 1);
            check(helper, player.getMainHandItem(), Furnaces.augment(Augment.FUEL), 1);
            helper.succeed();
        });
        add("settings_linker_copies", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 3.5);
            place(helper, FurnaceTier.IRON).set(FurnaceSetting.SIDE_BACK, 3);
            TierFurnaceEntity other = place(helper, FurnaceTier.GOLD, AT.east(), null);
            ItemStack linker = new ItemStack(Furnaces.SETTINGS_LINKER.get());
            useOn(helper, player, linker, AT, Direction.NORTH);
            player.setShiftKeyDown(true);
            useOn(helper, player, linker, AT.east(), Direction.NORTH);
            check(helper, "back", other.get(FurnaceSetting.SIDE_BACK), 3);
            helper.succeed();
        });
        add("furnace_skins", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 3.5);
            place(helper, FurnaceTier.IRON);
            useOn(helper, player, new ItemStack(Furnaces.SPOOKY_SKIN.get()), AT, Direction.NORTH);
            helper.assertBlockProperty(AT, TierFurnaceBlock.SKIN, TierFurnaceBlock.Skin.SPOOKY);
            player.setShiftKeyDown(true);
            useOn(helper, player, ItemStack.EMPTY, AT, Direction.NORTH);
            helper.assertBlockProperty(AT, TierFurnaceBlock.SKIN, TierFurnaceBlock.Skin.NONE);
            helper.succeed();
        });
        add("rainbow_coal_comes_from_explosions", helper -> {
            place(helper, FurnaceTier.RAINBOW).setItem(TierFurnaceEntity.INPUT, new ItemStack(Items.RAW_IRON));
            BlockPos at = helper.absolutePos(AT);
            helper.getLevel().explode(null, at.getX() + 0.5, at.getY() + 1.5, at.getZ() + 0.5, 1, Level.ExplosionInteraction.TNT);
            helper.assertBlockPresent(Blocks.AIR, AT);
            helper.assertItemEntityPresent(Furnaces.RAINBOW_COAL.get());
            helper.assertItemEntityNotPresent(Furnaces.block(FurnaceTier.RAINBOW).asItem());
            helper.succeed();
        });
        add("rainbow_coal_wears_out", helper -> {
            TierFurnaceEntity furnace = place(helper, FurnaceTier.NETHERITE);
            furnace.setItem(TierFurnaceEntity.INPUT, new ItemStack(Items.RAW_IRON, 64));
            ItemStack coal = new ItemStack(Furnaces.RAINBOW_COAL.get());
            coal.setDamageValue(coal.getMaxDamage() - 3);
            furnace.setItem(TierFurnaceEntity.FUEL, coal);
            helper.runAfterDelay(60, () -> {
                check(helper, furnace.getItem(TierFurnaceEntity.OUTPUT), Items.IRON_INGOT, 3);
                helper.assertTrue(furnace.getItem(TierFurnaceEntity.FUEL).isEmpty(), "never wears out");
                helper.succeed();
            });
        });
        add("furnace_menu_shift_click", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 3.5);
            TierFurnaceEntity furnace = place(helper, FurnaceTier.IRON);
            FurnaceMenu menu = (FurnaceMenu) furnace.createMenu(1, player.getInventory(), player);
            player.containerMenu = menu;
            Item[] items = {Items.RAW_IRON, Items.COAL, Furnaces.augment(Augment.SPEED), Furnaces.augment(Augment.BLASTING)};
            int[] slots = {TierFurnaceEntity.INPUT, TierFurnaceEntity.FUEL, TierFurnaceEntity.AUGMENT_SPEED, TierFurnaceEntity.AUGMENT_RECIPES};
            for (int i = 0; i < items.length; i++) {
                player.getInventory().setItem(9, new ItemStack(items[i], 2));
                menu.clicked(TierFurnaceEntity.SLOTS, 0, ContainerInput.QUICK_MOVE, player);
                check(helper, furnace.getItem(slots[i]), items[i], furnace.getItem(slots[i]).is(Items.RAW_IRON) || i == 1 ? 2 : 1);
                player.getInventory().setItem(9, ItemStack.EMPTY);
            }
            menu.clickMenuButton(player, FurnaceMenu.buttonId(FurnaceSetting.REDSTONE, 2));
            check(helper, "redstone", furnace.get(FurnaceSetting.REDSTONE), 2);
            menu.clickMenuButton(player, FurnaceMenu.CLEAR_SIDES);
            check(helper, "top", furnace.get(FurnaceSetting.SIDE_UP), 0);
            check(helper, "redstone after clearing the sides", furnace.get(FurnaceSetting.REDSTONE), 2);
            helper.assertFalse(menu.clickMenuButton(player, FurnaceMenu.buttonId(FurnaceSetting.REDSTONE, 3)), "takes a value there isn't");
            helper.succeed();
        });
        add("furnace_recipes_have_no_twins", helper -> {
            var recipes = helper.getLevel().recipeAccess();
            int tested = 0;
            for (var holder : recipes.getRecipes()) {
                if (!holder.id().identifier().getPath().startsWith("furnaces/") || !(holder.value() instanceof CraftingRecipe recipe)) continue;
                List<ItemStack> grid = new ArrayList<>();
                int width = 3;
                if (recipe instanceof ShapedRecipe shaped) {
                    width = shaped.getWidth();
                    for (var ingredient : shaped.getIngredients()) grid.add(ingredient.map(FurnaceTests::first).orElse(ItemStack.EMPTY));
                } else {
                    for (var ingredient : recipe.placementInfo().ingredients()) grid.add(first(ingredient));
                    while (grid.size() % 3 != 0) grid.add(ItemStack.EMPTY);
                }
                CraftingInput input = CraftingInput.of(width, grid.size() / width, grid);
                var matches = recipes.getRecipes().stream().filter(other -> other.value().getType() == RecipeType.CRAFTING
                        && ((CraftingRecipe) other.value()).matches(input, helper.getLevel())).map(other -> other.id().identifier().toString()).toList();
                helper.assertTrue(matches.size() == 1, holder.id().identifier() + " matches " + matches);
                tested++;
            }
            check(helper, "recipes", tested, 44);
            helper.succeed();
        });
    }

    private static ItemStack first(net.minecraft.world.item.crafting.Ingredient ingredient) {
        return new ItemStack(ingredient.items().findFirst().orElseThrow());
    }
}
