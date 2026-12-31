package net.bentleybear.abracadabra.gametest;

import static net.bentleybear.abracadabra.gametest.GameTests.add;
import static net.bentleybear.abracadabra.gametest.GameTests.player;
import static net.bentleybear.abracadabra.gametest.GameTests.useOn;

import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.SimpleContainer;
import net.bentleybear.abracadabra.fluid.ModFluids;
import java.util.List;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ActiveAbilities;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.gadget.WandItem;
import net.bentleybear.abracadabra.gadget.CreatureCatcherItem;
import net.bentleybear.abracadabra.gadget.Gadgets;
import net.bentleybear.abracadabra.gadget.GunPortal;
import net.bentleybear.abracadabra.gadget.TimeWandItem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Tests for the wands and gadgets. */
final class GadgetTests {

    private GadgetTests() {
    }

    private static ItemStack item(String id) {
        var key = net.minecraft.resources.Identifier.parse(id.contains(":") ? id : "abracadabra:" + id);
        return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(key).orElseThrow(() -> new IllegalArgumentException(id)));
    }

    /** Each line is an item and then the grid it is crafted in. */
    private static void assertCrafted(GameTestHelper helper, String[][] recipes) {
        for (String[] recipe : recipes) {
            java.util.List<ItemStack> grid = new java.util.ArrayList<>();
            for (int slot = 1; slot < recipe.length; slot++) grid.add(recipe[slot].isEmpty() ? ItemStack.EMPTY : item(recipe[slot]));
            var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, grid);
            var found = helper.getLevel().getServer().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, helper.getLevel());
            helper.assertTrue(found.isPresent() && found.get().value().assemble(input).is(item(recipe[0]).getItem()), recipe[0] + " is " + found);
        }
    }

    static void register() {
        add("wands_are_crafted_with_rods", helper -> {
            String[][] recipes = {
                    {"diamond_wand", "", "minecraft:gold_ingot", "minecraft:diamond", "", "gold_rod", "minecraft:gold_ingot", "gold_rod", "", ""},
                    {"allthemodium_wand", "", "", "allthemodium_ingot", "", "diamond_wand", "", "allthemodium_rod", "", ""},
                    {"vibranium_wand", "", "", "vibranium_ingot", "", "allthemodium_wand", "", "vibranium_rod", "", ""},
                    {"polymorphic_wand", "", "", "allthemodium_ingot", "", "minecraft:gold_ingot", "", "gold_rod", "", ""},
                    {"time_wand", "", "allthemodium_ingot", "time_crystal", "", "gold_rod", "allthemodium_ingot", "gold_rod", "", ""},
            };
            assertCrafted(helper, recipes);
            helper.succeed();
        });
        add("upgrades_start_with_steel", helper -> {
            String s = "steel_ingot";
            assertCrafted(helper, new String[][] {
                    {"upgrade_blank", "", s, "", s, "", s, "", s, ""},
                    {"upgrade_station", s, s, s, s, "minecraft:smithing_table", s, s, s, s},
            });
            helper.succeed();
        });
        add("time_wand_speeds_up_furnace", helper -> {
            BlockPos pos = new BlockPos(5, 1, 5);
            helper.setBlock(pos, Blocks.FURNACE);
            FurnaceBlockEntity furnace = helper.getBlockEntity(pos, FurnaceBlockEntity.class);
            furnace.setItem(0, new ItemStack(Items.RAW_IRON, 2));
            furnace.setItem(1, new ItemStack(Items.COAL));
            ItemStack wand = new ItemStack(Gadgets.TIME_WAND.get());
            ServerPlayer player = player(helper, 3.5, 1, 5.5);
            for (int i = 0; i < 4; i++) useOn(helper, player, wand, pos, Direction.UP);
            helper.assertTrue(TimeWandItem.fluid(wand) == 1000 - 4 - 8 - 16 - 32, "wrong cost: " + TimeWandItem.fluid(wand));
            // 200 ticks an ingot, 16 times as fast.
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(furnace.getItem(2).getCount() == 2, "smelted " + furnace.getItem(2));
                helper.succeed();
            });
        });
        add("time_crystal_makes_time_fluid", helper -> {
            BlockPos pos = new BlockPos(5, 1, 5);
            for (BlockPos side : List.of(pos.north(), pos.south(), pos.east(), pos.west())) helper.setBlock(side, Blocks.STONE);
            helper.setBlock(pos, ModFluids.LIQUID_EXPERIENCE.block().get());
            Vec3 above = helper.absoluteVec(new Vec3(5.5, 2.5, 5.5));
            helper.getLevel().addFreshEntity(new ItemEntity(helper.getLevel(), above.x, above.y, above.z, new ItemStack(ModAbilities.TIME_CRYSTAL.get(), 3), 0, 0, 0));
            helper.runAfterDelay(40, () -> {
                helper.assertBlockPresent(ModFluids.TIME_FLUID.block().get(), pos);
                helper.assertTrue(helper.getEntities(EntityTypes.ITEM).getFirst().getItem().getCount() == 2, "crystals left");
                // The wand picks it up, not the block below, even if that could be sped up.
                helper.setBlock(pos.below(), Blocks.GRASS_BLOCK);
                ServerPlayer player = player(helper, 5.5, 2, 5.5);
                player.setXRot(90);
                ItemStack wand = new ItemStack(Gadgets.TIME_WAND.get());
                useOn(helper, player, wand, pos.below(), Direction.UP);
                helper.assertTrue(TimeWandItem.fluid(wand) == 2000, "wand has " + TimeWandItem.fluid(wand));
                helper.assertBlockPresent(Blocks.AIR, pos);
                helper.assertEntityNotPresent(Gadgets.TIME_ACCELERATOR.get());
                // A full one leaves it.
                helper.setBlock(pos, ModFluids.TIME_FLUID.block().get());
                wand.set(Gadgets.TIME_FLUID.get(), TimeWandItem.CAPACITY - 999);
                use(helper, player, wand);
                helper.assertBlockPresent(ModFluids.TIME_FLUID.block().get(), pos);
                helper.succeed();
            });
        });
        add("time_wand_fills_from_tanks", helper -> {
            ItemStack wand = new ItemStack(Gadgets.TIME_WAND.get());
            // From an older world: two crystals' worth.
            wand.set(Gadgets.TIME_CHARGE.get(), 1024);
            helper.assertTrue(TimeWandItem.fluid(wand) == 2048, "old wand has " + TimeWandItem.fluid(wand));
            SimpleContainer inventory = new SimpleContainer(wand);
            var tank = ItemAccess.forHandlerIndex(VanillaContainerWrapper.of(inventory), 0).getCapability(Capabilities.Fluid.ITEM);
            FluidResource time = FluidResource.of(ModFluids.TIME_FLUID.fluid().get());
            try (Transaction transaction = Transaction.openRoot()) {
                helper.assertTrue(tank.insert(FluidResource.of(ModFluids.LIQUID_EXPERIENCE.fluid().get()), 100, transaction) == 0, "took experience");
                helper.assertTrue(tank.insert(time, 10_000, transaction) == TimeWandItem.CAPACITY - 2048, "wrong amount");
                helper.assertTrue(tank.extract(time, 100, transaction) == 0, "gave some back");
                transaction.commit();
            }
            helper.assertTrue(TimeWandItem.fluid(inventory.getItem(0)) == TimeWandItem.CAPACITY, "now " + TimeWandItem.fluid(inventory.getItem(0)));
            helper.succeed();
        });
        add("time_wand_needs_charge", helper -> {
            BlockPos pos = new BlockPos(5, 1, 5);
            helper.setBlock(pos, Blocks.FURNACE);
            ItemStack wand = new ItemStack(Gadgets.TIME_WAND.get());
            wand.set(Gadgets.TIME_FLUID.get(), 3);
            useOn(helper, player(helper, 3.5, 1, 5.5), wand, pos, Direction.UP);
            helper.assertEntityNotPresent(Gadgets.TIME_ACCELERATOR.get());
            useOn(helper, player(helper, 3.5, 1, 5.5), new ItemStack(Gadgets.TIME_WAND.get()), new BlockPos(5, 0, 7), Direction.UP);
            helper.assertEntityNotPresent(Gadgets.TIME_ACCELERATOR.get());
            helper.succeed();
        });

        add("portals_link_and_teleport", helper -> {
            helper.setBlock(new BlockPos(12, 1, 5), Blocks.STONE);
            helper.setBlock(new BlockPos(12, 2, 5), Blocks.STONE);
            ServerPlayer player = player(helper, 4.5, 1, 5.5);
            ItemStack gun = new ItemStack(Gadgets.PORTAL_GUN.get());
            shoot(helper, player, gun, 0);
            // The second one goes on the floor behind the player.
            helper.runAfterDelay(15, () -> {
                player.setYRot(90);
                shoot(helper, player, gun, 40);
            });
            helper.runAfterDelay(30, () -> {
                helper.assertEntitiesPresent(Gadgets.GUN_PORTAL.get(), 2);
                Entity pig = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(11.7, 1, 5.5));
                helper.runAfterDelay(5, () -> {
                    helper.assertTrue(helper.relativeVec(pig.position()).x < 4.5, "did not travel: " + helper.relativeVec(pig.position()));
                    player.setShiftKeyDown(true);
                    gun.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
                    helper.runAfterDelay(3, () -> {
                        helper.assertEntityNotPresent(Gadgets.GUN_PORTAL.get());
                        helper.succeed();
                    });
                });
            });
        });
        add("portals_keep_speed", helper -> {
            for (int y = 1; y < 4; y++) helper.setBlock(new BlockPos(12, y, 5), Blocks.STONE);
            ServerPlayer player = player(helper, 4.5, 1, 5.5);
            ItemStack gun = new ItemStack(Gadgets.PORTAL_GUN.get());
            shoot(helper, player, gun, 0);
            helper.runAfterDelay(15, () -> shoot(helper, player, gun, 60));
            helper.runAfterDelay(30, () -> {
                helper.assertEntitiesPresent(Gadgets.GUN_PORTAL.get(), 2);
                GunPortal floor = helper.getEntities(Gadgets.GUN_PORTAL.get()).stream().filter(portal -> portal.facing() == Direction.UP).findFirst().orElseThrow();
                Vec3 at = helper.relativeVec(floor.position());
                Entity stand = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(at.x, 8, at.z));
                helper.succeedWhen(() -> {
                    Vec3 now = helper.relativeVec(stand.position());
                    // Falls in, flies out of the wall towards -X.
                    helper.assertTrue(stand.getDeltaMovement().x < -0.3 && now.x > at.x, "at " + now + " moving " + stand.getDeltaMovement());
                });
            });
        });

        add("creature_catcher_round_trip", helper -> {
            Mob sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, new BlockPos(8, 1, 5));
            sheep.setCustomName(Component.literal("Dolly"));
            ServerPlayer player = player(helper, 4.5, 1, 5.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gadgets.CREATURE_CATCHER.get()));
            player.setXRot(10);
            player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            // It hangs in the air for a second before it drops.
            helper.runAfterDelay(10, () -> {
                helper.assertEntityNotPresent(EntityTypes.SHEEP);
                helper.assertEntityNotPresent(EntityTypes.ITEM);
            });
            helper.runAfterDelay(35, () -> {
                var drop = helper.getEntities(EntityTypes.ITEM).getFirst();
                ItemStack full = drop.getItem().copy();
                drop.discard();
                helper.assertTrue(CreatureCatcherItem.caught(full) == EntityTypes.SHEEP, "holds " + CreatureCatcherItem.caught(full));
                player.setItemInHand(InteractionHand.MAIN_HAND, full);
                player.setXRot(40);
                player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
                helper.runAfterDelay(35, () -> {
                    helper.assertEntitiesPresent(EntityTypes.SHEEP, 1);
                    helper.assertTrue("Dolly".equals(helper.getEntities(EntityTypes.SHEEP).getFirst().getName().getString()), "lost its name");
                    helper.assertTrue(CreatureCatcherItem.caught(helper.getEntities(EntityTypes.ITEM).getFirst().getItem()) == null, "still full");
                    helper.succeed();
                });
            });
        });

        add("voidshift_stops_at_wall", helper -> {
            for (int y = 1; y < 4; y++) helper.setBlock(new BlockPos(15, y, 5), Blocks.STONE);
            ServerPlayer player = player(helper, 4.5, 1, 5.5);
            ItemStack wand = charged(Gadgets.ALLTHEMODIUM_WAND.get());
            use(helper, player, wand);
            Vec3 at = helper.relativeVec(player.position());
            helper.assertTrue(at.x > 14 && at.x < 15, "went to " + at);
            helper.assertTrue(helper.getLevel().noCollision(player), "stuck in a block");
            // Ten blocks at 50 each, and no Air Burst, which starts on left-click.
            helper.assertTrue(WandItem.power(wand) == 10_000 - 10 * 50, "power left: " + WandItem.power(wand));
            helper.assertTrue(player.getDeltaMovement().length() < 0.01, "launched too");
            helper.succeed();
        });
        add("diamond_wand_launches", helper -> {
            ServerPlayer player = player(helper, 4.5, 1, 5.5);
            ItemStack wand = new ItemStack(Gadgets.DIAMOND_WAND.get());
            use(helper, player, wand);
            helper.assertTrue(Math.abs(player.getDeltaMovement().x - 2.5) < 0.1, "moved " + player.getDeltaMovement());
            helper.assertTrue(wand.getDamageValue() == 2, "damage " + wand.getDamageValue());
            // Switched off: nothing happens, but it remembers its strength.
            wand.set(ModAbilities.ABILITIES.get(), ModAbilities.get(wand).cycle(Ability.AIR_BURST, 2));
            player.setDeltaMovement(Vec3.ZERO);
            use(helper, player, wand);
            helper.assertTrue(player.getDeltaMovement().length() < 0.01, "moved while off");
            wand.set(ModAbilities.ABILITIES.get(), ModAbilities.get(wand).cycle(Ability.AIR_BURST, 2));
            helper.assertTrue(ModAbilities.get(wand).setting(Ability.AIR_BURST) == 2, "forgot its strength");
            helper.succeed();
        });

        add("wands_prevent_fall_damage", helper -> {
            ServerPlayer player = player(helper, 4.5, 1, 5.5);
            player.connection.markClientLoaded(); // or nothing hurts them yet
            ItemStack wand = charged(Gadgets.ALLTHEMODIUM_WAND.get());
            for (InteractionHand hand : InteractionHand.values()) {
                player.setItemInHand(hand, wand);
                fall(helper, player, 15, 20);
                player.setItemInHand(hand, ItemStack.EMPTY);
            }
            helper.assertTrue(WandItem.power(wand) == 10_000 - 2 * WandItem.FALL_POWER, "power left: " + WandItem.power(wand));
            player.setItemInHand(InteractionHand.MAIN_HAND, wand);
            // A short drop is free.
            fall(helper, player, 2, 20);
            helper.assertTrue(WandItem.power(wand) == 10_000 - 2 * WandItem.FALL_POWER, "paid for a hop");
            ItemStack diamond = new ItemStack(Gadgets.DIAMOND_WAND.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, diamond);
            fall(helper, player, 100, 20);
            helper.assertTrue(diamond.getDamageValue() == 1, "damage " + diamond.getDamageValue());
            // Without power it doesn't work.
            wand.set(Gadgets.WAND_POWER.get(), WandItem.FALL_POWER - 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, wand);
            fall(helper, player, 8, 15);
            helper.succeed();
        });
        add("wand_needs_power", helper -> {
            ServerPlayer player = player(helper, 4.5, 1, 5.5);
            ItemStack wand = new ItemStack(Gadgets.ALLTHEMODIUM_WAND.get());
            Vec3 before = player.position();
            use(helper, player, wand);
            helper.assertTrue(player.position().equals(before), "worked without power");
            helper.succeed();
        });
        add("wand_left_click_ability", helper -> {
            ServerPlayer player = player(helper, 4.5, 1, 5.5);
            ItemStack wand = charged(Gadgets.VIBRANIUM_WAND.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, wand);
            helper.assertTrue(ModAbilities.usedBy(wand, Ability.AIR_BURST, ModAbilities.LEFT_CLICK), "not on left-click");
            helper.assertFalse(ModAbilities.usedBy(wand, Ability.AIR_BURST, ModAbilities.RIGHT_CLICK), "on right-click too");
            ActiveAbilities.activate(player, wand, Ability.AIR_BURST);
            helper.assertTrue(Math.abs(player.getDeltaMovement().x - 5.5) < 0.1, "moved " + player.getDeltaMovement());
            helper.assertTrue(WandItem.power(wand) == 100_000 - 8 * 250, "power left: " + WandItem.power(wand));
            helper.succeed();
        });
        add("diamond_wand_repaired_by_lava", helper -> {
            for (BlockPos pos : BlockPos.betweenClosed(5, 1, 5, 7, 1, 7)) helper.setBlock(pos, Blocks.STONE);
            BlockPos lava = new BlockPos(6, 1, 6);
            helper.setBlock(lava, Blocks.LAVA);
            ItemStack wand = new ItemStack(Gadgets.DIAMOND_WAND.get());
            wand.setDamageValue(150);
            var drop = helper.getLevel().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(),
                    helper.absoluteVec(new Vec3(6.5, 1.5, 6.5)).x, helper.absoluteVec(new Vec3(6.5, 1.5, 6.5)).y,
                    helper.absoluteVec(new Vec3(6.5, 1.5, 6.5)).z, wand, 0, 0, 0));
            helper.assertTrue(drop, "not dropped");
            helper.runAfterDelay(90, () -> {
                helper.assertBlockPresent(Blocks.OBSIDIAN, lava);
                helper.assertTrue(helper.getEntities(EntityTypes.ITEM).getFirst().getItem().getDamageValue() == 0, "not repaired");
                helper.succeed();
            });
        });

        add("eclipsegate_opens_and_restores", helper -> {
            for (BlockPos pos : BlockPos.betweenClosed(6, 1, 3, 9, 4, 7)) helper.setBlock(pos, Blocks.STONE);
            helper.setBlock(new BlockPos(7, 2, 5), Blocks.CHEST);
            helper.setBlock(new BlockPos(8, 2, 5), Blocks.BEDROCK);
            ServerPlayer player = player(helper, 4.5, 1, 5.5);
            useOn(helper, player, charged(Gadgets.VIBRANIUM_WAND.get()), new BlockPos(6, 2, 5), Direction.WEST);
            helper.assertBlockPresent(Gadgets.ECLIPSE_GATE.get(), new BlockPos(6, 2, 5));
            helper.assertBlockPresent(Gadgets.ECLIPSE_GATE.get(), new BlockPos(9, 3, 6));
            helper.assertBlockPresent(Blocks.CHEST, new BlockPos(7, 2, 5));
            helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(8, 2, 5));
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(6, 4, 5));
            helper.runAfterDelay(110, () -> {
                helper.assertBlockPresent(Blocks.STONE, new BlockPos(6, 2, 5));
                helper.assertBlockPresent(Blocks.STONE, new BlockPos(9, 3, 6));
                helper.assertEntityNotPresent(EntityTypes.ITEM);
                helper.succeed();
            });
        });

        add("polymorph_keeps_kind", helper -> {
            Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(6, 1, 5));
            ServerPlayer player = player(helper, 4.5, 1, 5.5);
            ItemStack wand = new ItemStack(Gadgets.POLYMORPHIC_WAND.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, wand);
            player.interactOn(cow, InteractionHand.MAIN_HAND, Vec3.ZERO);
            helper.assertTrue(cow.isRemoved(), "the cow is still there");
            helper.assertEntityNotPresent(EntityTypes.COW);
            Mob next = helper.getLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(4)).getFirst();
            helper.assertTrue(next.is(Gadgets.POLYMORPH_PEACEFUL), "became " + next);
            helper.succeed();
        });
        add("polymorph_into_chosen", helper -> {
            Mob creeper = helper.spawnWithNoFreeWill(EntityTypes.CREEPER, new BlockPos(6, 1, 5));
            Mob spider = helper.spawnWithNoFreeWill(EntityTypes.SPIDER, new BlockPos(6, 1, 7));
            ServerPlayer player = player(helper, 4.5, 1, 5.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gadgets.POLYMORPHIC_WAND.get()));
            player.setShiftKeyDown(true);
            player.interactOn(spider, InteractionHand.MAIN_HAND, Vec3.ZERO);
            player.setShiftKeyDown(false);
            player.interactOn(creeper, InteractionHand.MAIN_HAND, Vec3.ZERO);
            helper.assertEntitiesPresent(EntityTypes.SPIDER, 2);
            helper.assertEntityNotPresent(EntityTypes.CREEPER);
            helper.succeed();
        });

        add("death_recall_returns", helper -> {
            ServerPlayer player = player(helper, 7.5, 1, 9.5);
            player.getInventory().setItem(12, new ItemStack(Gadgets.TOTEM_OF_DEATH_RECALL.get()));
            player.die(player.damageSources().genericKill());
            ServerPlayer respawned = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
            // Normally done by the packet handler that asks for the respawn.
            respawned.connection.player = respawned;
            helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(respawned));
            ItemStack totem = ItemStack.EMPTY;
            for (ItemStack stack : respawned.getInventory()) if (stack.is(Gadgets.TOTEM_OF_DEATH_RECALL.get())) totem = stack;
            GlobalPos point = totem.get(Gadgets.DEATH_POINT.get());
            helper.assertTrue(point != null && point.pos().equals(helper.absolutePos(new BlockPos(7, 1, 9))), "bound to " + point);
            totem.finishUsingItem(helper.getLevel(), respawned);
            helper.assertTrue(helper.relativeVec(respawned.position()).distanceTo(new Vec3(7.5, 1, 9.5)) < 0.1, "at " + helper.relativeVec(respawned.position()));
            helper.assertTrue(totem.isEmpty(), "not used up");
            helper.succeed();
        });
    }

    private static void fall(GameTestHelper helper, ServerPlayer player, double blocks, float healthAfter) {
        player.causeFallDamage(blocks, 1.0F, player.damageSources().fall());
        helper.assertTrue(player.getHealth() == healthAfter, "fell " + blocks + ", health " + player.getHealth());
    }

    private static ItemStack charged(WandItem wand) {
        ItemStack stack = new ItemStack(wand);
        stack.set(Gadgets.WAND_POWER.get(), wand.capacity());
        return stack;
    }

    private static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItem(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND);
    }

    private static void shoot(GameTestHelper helper, ServerPlayer player, ItemStack gun, float pitch) {
        player.setXRot(pitch);
        // Cooldowns don't run down for a test player.
        player.getCooldowns().removeCooldown(Gadgets.PORTAL_GUN.getId());
        use(helper, player, gun);
    }
}
