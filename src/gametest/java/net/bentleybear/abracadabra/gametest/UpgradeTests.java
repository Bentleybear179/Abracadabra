package net.bentleybear.abracadabra.gametest;

import java.util.List;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Abilities;
import static net.bentleybear.abracadabra.gametest.GameTests.add;
import static net.bentleybear.abracadabra.gametest.GameTests.gear;
import static net.bentleybear.abracadabra.gametest.GameTests.player;

import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ActiveAbilities;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.ability.UpgradeStationMenu;
import net.bentleybear.abracadabra.registry.ModEquipment;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.bentleybear.abracadabra.entity.UpgradedArrow;
import net.bentleybear.abracadabra.gadget.Gadgets;
import net.bentleybear.abracadabra.item.GemGearItem;
import net.bentleybear.abracadabra.item.PotionCanisterItem;
import net.bentleybear.abracadabra.item.TimeCrystalItem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Tests for the tool, armor and bow upgrades. */
final class UpgradeTests {

    private UpgradeTests() {
    }

    static void register() {
        add("charged_gem_gear_stays_in_hand", helper -> {
            // The hand is down for as long as this is true, and it asks again each tick.
            for (String name : new String[]{"sapphire_pickaxe", "ruby_sword", "peridot_axe"}) {
                ItemStack held = gear(name);
                held.set(Gadgets.WAND_POWER.get(), 1000);
                ItemStack used = held.copy();
                used.set(Gadgets.WAND_POWER.get(), 999);
                ItemStack other = held.copy();
                other.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Other"));
                helper.assertFalse(held.getItem().shouldCauseReequipAnimation(held, held, false), name + " is never raised");
                helper.assertFalse(held.getItem().shouldCauseReequipAnimation(held, used, false), name + " bobs when it is used");
                helper.assertTrue(held.getItem().shouldCauseReequipAnimation(held, used, true), name + " isn't raised from another slot");
                helper.assertTrue(held.getItem().shouldCauseReequipAnimation(held, other, false), name + " doesn't change to another one");
            }
            helper.succeed();
        });
        add("smithing_keeps_own_templates", helper -> {
            ServerPlayer player = player(helper, 1.5, 1, 1.5);
            // The template, what it upgrades with what, and the result. The game's own template is still used up.
            String[][] all = {{"abracadabra:netherite", "minecraft:diamond_sword", "minecraft:netherite_ingot", "minecraft:netherite_sword"},
                    {"abracadabra:allthemodium", "minecraft:netherite_sword", "abracadabra:allthemodium_ingot", "abracadabra:allthemodium_sword"},
                    {"abracadabra:vibranium", "abracadabra:allthemodium_sword", "abracadabra:vibranium_ingot", "abracadabra:vibranium_sword"},
                    {"abracadabra:unobtainium", "abracadabra:vibranium_sword", "abracadabra:unobtainium_ingot", "abracadabra:unobtainium_sword"},
                    {"minecraft:netherite", "minecraft:diamond_sword", "minecraft:netherite_ingot", "minecraft:netherite_sword"}};
            for (String[] one : all) {
                for (var click : new net.minecraft.world.inventory.ContainerInput[] {net.minecraft.world.inventory.ContainerInput.PICKUP, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE}) {
                    var menu = new net.minecraft.world.inventory.SmithingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)));
                    ItemStack template = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(one[0] + "_upgrade_smithing_template")));
                    menu.getSlot(0).set(template.copy());
                    menu.getSlot(1).set(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(one[1]))));
                    menu.getSlot(2).set(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(one[2])), 2));
                    helper.assertTrue(menu.getSlot(3).getItem().is(BuiltInRegistries.ITEM.getValue(Identifier.parse(one[3]))), one[0] + " makes " + menu.getSlot(3).getItem());
                    menu.clicked(3, 0, click, player);
                    boolean kept = one[0].startsWith(Abracadabra.MODID);
                    helper.assertTrue(kept ? ItemStack.matches(menu.getSlot(0).getItem(), template) : menu.getSlot(0).getItem().isEmpty(), one[0] + " left " + menu.getSlot(0).getItem());
                    helper.assertTrue(menu.getSlot(1).getItem().isEmpty() && menu.getSlot(2).getItem().getCount() == 1, "ingredients not used up");
                }
            }
            helper.succeed();
        });
        add("bastions_hold_own_template", helper -> {
            var level = helper.getLevel();
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, helper.absoluteVec(net.minecraft.world.phys.Vec3.ZERO))
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            var own = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "netherite_upgrade_smithing_template"));
            for (String chest : List.of("treasure", "other", "bridge", "hoglin_stable")) {
                var table = level.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/bastion_" + chest)));
                int found = 0;
                int vanilla = 0;
                for (int seed = 1; seed <= 500; seed++) {
                    for (ItemStack stack : table.getRandomItems(params, (long) seed)) {
                        if (stack.is(own)) found++;
                        if (stack.is(net.minecraft.world.item.Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)) vanilla++;
                    }
                }
                boolean always = chest.equals("treasure");
                helper.assertTrue(always ? found == 500 : found > 20 && found < 90, chest + " held " + found + " of 500");
                helper.assertTrue(always ? vanilla == 500 : vanilla > 20 && vanilla < 90, chest + " held " + vanilla + " of the game's");
            }
            helper.succeed();
        });
        add("archaeology_pages", helper -> {
            var pages = net.bentleybear.abracadabra.worldgen.ArchaeologyLoot.of(helper.getLevel().getServer());
            helper.assertTrue(pages.size() == 8, pages.size() + " pages");
            for (var page : pages) {
                double chances = page.finds().stream().mapToDouble(net.bentleybear.abracadabra.worldgen.ArchaeologyLoot.Find::chance).sum();
                helper.assertTrue(Math.abs(chances - 1) < 0.001, page.table() + " adds up to " + chances);
            }
            helper.assertTrue(pages.get(0).finds().getFirst().item() == net.bentleybear.abracadabra.registry.ModItems.ALLTHEMODIUM_UPGRADE_SMITHING_TEMPLATE.get(), "clay");
            helper.assertTrue(pages.get(1).finds().getFirst().item() == net.bentleybear.abracadabra.registry.ModItems.VIBRANIUM_UPGRADE_SMITHING_TEMPLATE.get(), "soul sand");
            helper.succeed();
        });
        add("smithing_makes_own_templates", helper -> {
            ServerPlayer player = player(helper, 1.5, 1, 1.5);
            // What goes in the middle, the ingot, and the template. The slot for a template stays empty.
            String[][] all = {{"abracadabra:upgrade_blank", "minecraft:netherite", "netherite"}, {"minecraft:netherite_upgrade_smithing_template", "minecraft:netherite", "netherite"},
                    {"abracadabra:upgrade_blank", "abracadabra:allthemodium", "allthemodium"}, {"abracadabra:upgrade_blank", "abracadabra:vibranium", "vibranium"},
                    {"abracadabra:upgrade_blank", "abracadabra:unobtainium", "unobtainium"}};
            for (String[] one : all) {
                var menu = new net.minecraft.world.inventory.SmithingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)));
                ItemStack base = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(one[0])));
                ItemStack ingot = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(one[1] + "_ingot")));
                helper.assertTrue(menu.getSlot(1).mayPlace(base) && menu.getSlot(2).mayPlace(ingot), "slots refuse " + base + " or " + ingot);
                menu.getSlot(1).set(base);
                menu.getSlot(2).set(ingot);
                menu.clicked(3, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, player);
                helper.assertTrue(menu.getCarried().is(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Abracadabra.MODID, one[2] + "_upgrade_smithing_template"))), one[0] + " made " + menu.getCarried());
                helper.assertTrue(menu.getSlot(1).getItem().isEmpty() && menu.getSlot(2).getItem().isEmpty(), "ingredients not used up");
            }
            helper.succeed();
        });
        add("station_takes_every_gem", helper -> {
            ServerPlayer player = player(helper, 1.5, 1, 1.5);
            for (String gem : ModEquipment.GEMS) {
                var menu = new UpgradeStationMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)));
                ItemStack gems = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Abracadabra.MODID, gem)), 2);
                helper.assertTrue(menu.getSlot(UpgradeStationMenu.FUEL_SLOT).mayPlace(gems), gem + " doesn't go in");
                menu.getSlot(UpgradeStationMenu.GEAR_SLOT).set(new ItemStack(ModEquipment.EQUIPMENT.get(gem + "_pickaxe").get()));
                menu.getSlot(UpgradeStationMenu.FUEL_SLOT).set(gems);
                menu.getSlot(UpgradeStationMenu.UPGRADE_SLOT).set(new ItemStack(ModAbilities.UPGRADES.get(Ability.ORE_MINER).get()));
                helper.assertTrue(ModAbilities.get(menu.gear()).has(Ability.ORE_MINER), "not installed with " + gem);
                helper.assertTrue(menu.getSlot(UpgradeStationMenu.FUEL_SLOT).getItem().getCount() == 1, "didn't use one " + gem);
            }
            helper.succeed();
        });
        add("gem_gear_takes_first_tier", helper -> {
            for (String gem : ModEquipment.GEMS) {
                helper.assertTrue(Ability.ORE_MINER.fits(gear(gem + "_pickaxe")), "Ore Miner should fit a pickaxe");
                helper.assertTrue(Ability.TREE_FELLER.fits(gear(gem + "_axe")), "Tree Feller should fit an axe");
                helper.assertTrue(Ability.LAWNMOWER.fits(gear(gem + "_shovel")), "Lawnmower should fit a shovel");
                helper.assertTrue(Ability.FORTUNE.fits(gear(gem + "_hoe")), "Fortune should fit a hoe");
                helper.assertTrue(Ability.MOB_SCANNER.fits(gear(gem + "_sword")), "Mob Scanner should fit a sword");
                helper.assertTrue(Ability.MIND_FOG.fits(gear(gem + "_helmet")), "Mind Fog should fit a helmet");
                helper.assertTrue(Ability.INVULNERABILITY.fits(gear(gem + "_chestplate")), "Invulnerability should fit a chestplate");
                helper.assertTrue(Ability.RUN_SPEED.fits(gear(gem + "_leggings")), "Run speed should fit leggings");
                helper.assertTrue(Ability.JUMP_BOOST.fits(gear(gem + "_boots")), "Jump boost should fit boots");
                helper.assertFalse(Ability.HAMMER.fits(gear(gem + "_pickaxe")), "Hammer needs allthemodium");
                helper.assertFalse(Ability.FLIGHT.fits(gear(gem + "_chestplate")), "Flight needs unobtainium");
            }
            helper.succeed();
        });
        add("efficiency_adds_up", helper -> {
            for (var tool : java.util.Map.of("ruby_pickaxe", 3, "allthemodium_shovel", 5, "unobtainium_axe", 5).entrySet()) {
                ServerPlayer player = player(helper, 1.5, 1, 1.5);
                ItemStack stack = gear(tool.getKey());
                if (stack.getItem() instanceof GemGearItem) {
                    stack.set(Gadgets.WAND_POWER.get(), 1000);
                }
                for (int level = 1; level <= tool.getValue(); level++) {
                    stack = ModAbilities.install(stack, Ability.EFFICIENCY);
                    helper.assertFalse(stack.isEmpty(), tool.getKey() + " doesn't take level " + level);
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    player.doTick();
                    double speed = player.getAttributeValue(Attributes.MINING_EFFICIENCY);
                    helper.assertTrue(speed == level * level + 1, tool.getKey() + " level " + level + " adds " + speed);
                }
                helper.assertTrue(ModAbilities.install(stack, Ability.EFFICIENCY).isEmpty(), tool.getKey() + " takes too many");
                // Switched off, it does nothing.
                ItemStack off = stack.copy();
                off.set(ModAbilities.ABILITIES.get(), ModAbilities.get(off).with(Ability.EFFICIENCY, -tool.getValue()));
                player.setItemInHand(InteractionHand.MAIN_HAND, off);
                player.doTick();
                helper.assertTrue(player.getAttributeValue(Attributes.MINING_EFFICIENCY) == 0, "still faster while off");
            }
            helper.assertFalse(Ability.EFFICIENCY.fits(gear("ruby_sword")), "Efficiency should not fit a sword");
            helper.succeed();
        });
        add("efficiency_key_steps_through_levels", helper -> {
            Abilities abilities = ModAbilities.get(gear("ruby_pickaxe", Ability.EFFICIENCY, Ability.EFFICIENCY, Ability.EFFICIENCY));
            for (int expected : new int[] {0, 1, 2, 3, 0, 1}) {
                abilities = abilities.cycle(Ability.EFFICIENCY, 3);
                int level = Math.max(0, abilities.setting(Ability.EFFICIENCY));
                helper.assertTrue(level == expected, "level " + level + " instead of " + expected);
            }
            helper.succeed();
        });
        add("gem_tools_run_on_power", helper -> {
            helper.assertTrue(GemGearItem.power(gear("ruby_pickaxe")) == 0 && GemGearItem.isDead(gear("ruby_pickaxe")), "starts with power");
            helper.assertFalse(gear("ruby_pickaxe").isDamageableItem(), "has durability");
            helper.assertTrue(gear("ruby_pickaxe").getMaxStackSize() == 1, "stacks");
            ServerPlayer player = player(helper, 1.5, 1, 1.5);
            ItemStack pickaxe = gear("ruby_pickaxe");
            var access = ItemAccess.forStack(pickaxe);
            try (Transaction transaction = Transaction.openRoot()) {
                helper.assertTrue(access.getCapability(Capabilities.Energy.ITEM).insert(2, transaction) == 2, "doesn't charge");
                transaction.commit();
            }
            pickaxe = access.getResource().toStack();
            player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
            BlockPos ore = new BlockPos(1, 2, 4);
            // Two blocks' worth of power, then it is no better than a hand.
            for (int left : new int[] {1, 0, -1}) {
                player.doTick();
                boolean works = left >= 0;
                helper.assertTrue(pickaxe.getDestroySpeed(Blocks.IRON_ORE.defaultBlockState()) == (works ? 8 : 1), "wrong speed with " + left);
                helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) == (works ? 5 : 1), "wrong damage with " + left);
                helper.setBlock(ore, Blocks.IRON_ORE);
                player.gameMode.destroyBlock(helper.absolutePos(ore));
                helper.assertTrue(GemGearItem.power(pickaxe) == Math.max(0, left), "power " + GemGearItem.power(pickaxe));
                var drops = helper.getEntities(EntityTypes.ITEM);
                helper.assertTrue(drops.isEmpty() != works, "wrong drops with " + left);
                drops.forEach(net.minecraft.world.entity.Entity::discard);
            }
            helper.assertTrue(player.getMainHandItem() == pickaxe && !pickaxe.isEmpty(), "the pickaxe broke");
            helper.succeed();
        });
        add("gear_with_a_removed_upgrade_is_kept", helper -> {
            var ops = helper.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            ItemStack pickaxe = gear("sapphire_pickaxe", Ability.ORE_MINER);
            pickaxe.set(Gadgets.WAND_POWER.get(), 1234);
            var saved = (net.minecraft.nbt.CompoundTag) ItemStack.CODEC.encodeStart(ops, pickaxe).getOrThrow();
            // The battery, from when gem gear needed one.
            saved.getCompoundOrEmpty("components").getCompoundOrEmpty("abracadabra:abilities").putInt("fepower", 1);
            helper.assertTrue(saved.toString().contains("fepower"), "not in " + saved);
            helper.assertTrue(ItemStack.matches(ItemStack.CODEC.parse(ops, saved).getOrThrow(), pickaxe), "became " + ItemStack.CODEC.parse(ops, saved));
            helper.succeed();
        });
        add("gem_armor_runs_on_power", helper -> {
            ServerPlayer player = player(helper, 1.5, 1, 1.5);
            ItemStack boots = gear("sapphire_boots", Ability.STEP_HEIGHT);
            player.setItemSlot(EquipmentSlot.FEET, boots);
            player.doTick();
            double step = player.getAttributeValue(Attributes.STEP_HEIGHT);
            helper.assertTrue(player.getArmorValue() == 0, "protects without power");
            boots.set(Gadgets.WAND_POWER.get(), 1);
            player.doTick();
            helper.assertTrue(player.getArmorValue() == 3, "armor " + player.getArmorValue());
            helper.assertTrue(player.getAttributeValue(Attributes.STEP_HEIGHT) == step + 0.5, "Step Height doesn't work");
            player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
            player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().cactus(), 4);
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), "not hurt");
            helper.assertTrue(GemGearItem.power(boots) == 0, "a hit left " + GemGearItem.power(boots));
            player.doTick();
            helper.assertTrue(player.getArmorValue() == 0, "still protects");
            helper.assertTrue(player.getAttributeValue(Attributes.STEP_HEIGHT) == step, "Step Height still works");
            helper.succeed();
        });
        add("abilities_take_a_little_power", helper -> {
            ServerPlayer player = player(helper, 1.5, 1, 1.5);
            ItemStack pickaxe = gear("ruby_pickaxe", Ability.ORE_MINER, Ability.ORE_SCANNER);
            pickaxe.set(Gadgets.WAND_POWER.get(), 60_000); // more than fits, from before it held less
            helper.assertTrue(GemGearItem.power(pickaxe) == 5_000, "holds " + GemGearItem.power(pickaxe));
            player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
            for (int x = 1; x <= 4; x++) helper.setBlock(new BlockPos(x, 2, 4), Blocks.IRON_ORE);
            player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(1, 2, 4)));
            helper.assertTrue(GemGearItem.power(pickaxe) == 4_996, "4 ores left " + GemGearItem.power(pickaxe));
            ActiveAbilities.activate(player, pickaxe, Ability.ORE_SCANNER);
            helper.assertTrue(GemGearItem.power(pickaxe) == 4_986, "a scan left " + GemGearItem.power(pickaxe));
            pickaxe = ModAbilities.install(ModAbilities.install(pickaxe, Ability.FORTUNE), Ability.EFFICIENCY);
            player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
            helper.setBlock(new BlockPos(1, 2, 4), Blocks.STONE);
            player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(1, 2, 4)));
            helper.assertTrue(GemGearItem.power(pickaxe) == 4_983, "Fortune and Efficiency left " + GemGearItem.power(pickaxe));
            // Too little for the abilities: takes what is there.
            pickaxe.set(Gadgets.WAND_POWER.get(), 2);
            helper.setBlock(new BlockPos(1, 2, 4), Blocks.STONE);
            player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(1, 2, 4)));
            helper.assertTrue(GemGearItem.power(pickaxe) == 0, "left " + GemGearItem.power(pickaxe));
            helper.succeed();
        });
        add("ore_miner_keeps_power_for_the_last_block", helper -> {
            ServerPlayer player = player(helper, 1.5, 1, 1.5);
            ItemStack pickaxe = gear("ruby_pickaxe", Ability.ORE_MINER);
            pickaxe.set(Gadgets.WAND_POWER.get(), 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
            for (int x = 1; x <= 6; x++) helper.setBlock(new BlockPos(x, 2, 4), Blocks.IRON_ORE);
            player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(1, 2, 4)));
            int left = 0;
            for (int x = 1; x <= 6; x++) if (helper.getBlockState(new BlockPos(x, 2, 4)).is(Blocks.IRON_ORE)) left++;
            helper.assertTrue(left == 3, "3 ores should be left, not " + left);
            int drops = helper.getEntities(EntityTypes.ITEM).stream().mapToInt(item -> item.getItem().getCount()).sum();
            helper.assertTrue(drops == 3, drops + " drops");
            // Without power it only takes the block that was hit.
            player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(6, 2, 4)));
            helper.assertTrue(helper.getBlockState(new BlockPos(5, 2, 4)).is(Blocks.IRON_ORE), "Ore Miner works without power");
            helper.succeed();
        });

        add("bows_take_upgrades", helper -> {
            ItemStack bow = new ItemStack(gear("allthemodium_bow").getItem());
            helper.assertTrue(Ability.SPLASH.fits(bow), "Splash should fit the allthemodium bow");
            helper.assertFalse(Ability.EPIC_ARROW.fits(bow), "Epic Arrow should need unobtainium");
            helper.assertTrue(Ability.EPIC_ARROW.fits(gear("unobtainium_crossbow")), "Epic Arrow should fit the crossbow");
            helper.assertFalse(Ability.HAMMER.fits(gear("unobtainium_crossbow")), "Hammer should not fit a crossbow");
            helper.succeed();
        });

        add("tool_abilities_on_right_click", helper -> {
            ServerPlayer player = player(helper, 1.5, 1, 1.5);
            player.setHealth(4);
            ItemStack sword = gear("unobtainium_sword", Ability.CAUTERIZE_WOUNDS);
            player.setItemInHand(InteractionHand.MAIN_HAND, sword);
            // A shield goes first, and so does a key.
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            player.gameMode.useItem(player, helper.getLevel(), sword, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getHealth() == 4, "used instead of the shield");
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            sword.set(ModAbilities.ABILITY_KEYS.get(), Abilities.NONE.with(Ability.CAUTERIZE_WOUNDS, 71));
            player.gameMode.useItem(player, helper.getLevel(), sword, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getHealth() == 4, "used by right-click with a key set");
            sword.remove(ModAbilities.ABILITY_KEYS.get());
            player.gameMode.useItem(player, helper.getLevel(), sword, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "not used by right-click");
            player.setHealth(4);
            player.gameMode.useItem(player, helper.getLevel(), sword, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getHealth() == 4, "used while on cooldown");
            helper.succeed();
        });
        add("speed_keeps_its_level", helper -> {
            ItemStack legs = gear("unobtainium_leggings", Ability.WALK_SPEED);
            int max = ModAbilities.maxSetting(legs, Ability.WALK_SPEED);
            legs.set(ModAbilities.ABILITIES.get(), ModAbilities.get(legs).set(Ability.WALK_SPEED, 2).cycle(Ability.WALK_SPEED, max));
            ServerPlayer player = player(helper, 1.5, 1, 1.5);
            player.setItemSlot(EquipmentSlot.LEGS, legs);
            double normal = player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
            helper.runAfterDelay(3, () -> {
                player.doTick();
                helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - normal) < 1.0E-6, "changes the speed while off");
                legs.set(ModAbilities.ABILITIES.get(), ModAbilities.get(legs).cycle(Ability.WALK_SPEED, max));
                helper.assertTrue(ModAbilities.get(legs).setting(Ability.WALK_SPEED) == 2, "forgot its level");
                player.doTick();
                helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) > normal * 1.15, "no faster when on");
                helper.succeed();
            });
        });
        add("phase_walks_through_walls", helper -> walk(helper, true));
        add("no_phase_stops_at_walls", helper -> walk(helper, false));
        add("phase_stands_on_floor", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 5.5);
            player.setItemSlot(EquipmentSlot.LEGS, gear("unobtainium_leggings", Ability.PHASE));
            player.move(MoverType.SELF, new Vec3(0, -3, 0));
            helper.assertTrue(Math.abs(player.getY() - helper.absoluteVec(new Vec3(0, 1, 0)).y) < 0.01, "fell through the floor");
            helper.succeed();
        });
        add("phase_blocked_by_bedrock", helper -> {
            helper.setBlock(new BlockPos(7, 1, 5), Blocks.BEDROCK);
            helper.setBlock(new BlockPos(7, 2, 5), Blocks.BEDROCK);
            ServerPlayer player = player(helper, 5.5, 1, 5.5);
            player.setItemSlot(EquipmentSlot.LEGS, gear("unobtainium_leggings", Ability.PHASE));
            player.move(MoverType.SELF, new Vec3(4, 0, 0));
            helper.assertTrue(helper.relativeVec(player.position()).x < 7, "walked through bedrock");
            helper.succeed();
        });

        add("mind_fog_hides_from_far_mobs", helper -> {
            ServerPlayer player = player(helper, 2.5, 1, 5.5);
            player.setItemSlot(EquipmentSlot.HEAD, gear("unobtainium_helmet", Ability.MIND_FOG));
            Mob far = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(20, 1, 5));
            Mob near = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(5, 1, 5));
            far.setTarget(player);
            near.setTarget(player);
            helper.assertTrue(far.getTarget() == null, "far mob should not notice the player");
            helper.assertTrue(near.getTarget() == player, "near mob should notice the player");
            helper.succeed();
        });
        add("stupefy_makes_mob_forget", helper -> {
            ServerPlayer player = player(helper, 2.5, 1, 5.5);
            ItemStack helmet = gear("vibranium_helmet", Ability.STUPEFY);
            player.setItemSlot(EquipmentSlot.HEAD, helmet);
            Mob mob = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(8, 1, 5));
            mob.setTarget(player);
            helper.assertTrue(mob.getTarget() == player, "zombie should start with a target");
            ActiveAbilities.activate(player, helmet, Ability.STUPEFY);
            helper.assertTrue(mob.getTarget() == null, "zombie should forget the player");
            mob.setTarget(player);
            helper.assertTrue(mob.getTarget() == null, "zombie should not find the player again");
            helper.assertTrue(ModAbilities.cooldownLeft(helmet, Ability.STUPEFY, helper.getLevel().getGameTime()) > 0, "no cooldown");
            helper.succeed();
        });
        add("no_ai_freezes_mobs", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 5.5);
            ItemStack helmet = gear("unobtainium_helmet", Ability.NO_AI);
            player.setItemSlot(EquipmentSlot.HEAD, helmet);
            Mob near = helper.spawn(EntityTypes.COW, new BlockPos(7, 1, 5));
            Mob far = helper.spawn(EntityTypes.COW, new BlockPos(18, 1, 5));
            Mob boss = helper.spawn(EntityTypes.WARDEN, new BlockPos(5, 1, 8));
            ActiveAbilities.activate(player, helmet, Ability.NO_AI);
            helper.assertTrue(near.isNoAi(), "near cow should freeze");
            helper.assertFalse(far.isNoAi(), "far cow should not freeze");
            helper.assertFalse(boss.isNoAi(), "warden should not freeze");
            boss.discard();
            helper.succeed();
        });
        add("glowing_lights_up_mobs", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 5.5);
            ItemStack sword = gear("unobtainium_sword", Ability.GLOWING);
            player.setItemInHand(InteractionHand.MAIN_HAND, sword);
            Mob cow = helper.spawn(EntityTypes.COW, new BlockPos(12, 1, 5));
            ActiveAbilities.activate(player, sword, Ability.GLOWING);
            helper.assertTrue(cow.hasEffect(MobEffects.GLOWING), "cow should glow");
            helper.succeed();
        });
        add("smoker_cooks_drops", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 5.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, gear("vibranium_sword", Ability.SMOKER));
            Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(7, 1, 5));
            cow.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 1000);
            helper.succeedWhen(() -> {
                helper.assertItemEntityPresent(Items.COOKED_BEEF);
                helper.assertItemEntityNotPresent(Items.BEEF);
            });
        });
        add("time_protection_blocks_crystal", helper -> {
            Mob plain = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(5, 1, 5));
            Mob safe = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(8, 1, 5));
            safe.setItemSlot(EquipmentSlot.CHEST, gear("unobtainium_chestplate", Ability.TIME_PROTECTION));
            TimeCrystalItem.distort(helper.getLevel(), plain);
            TimeCrystalItem.distort(helper.getLevel(), safe);
            helper.assertFalse(plain.getActiveEffects().isEmpty(), "crystal should affect an unprotected mob");
            helper.assertTrue(safe.getActiveEffects().isEmpty(), "Time Protection should block it");
            helper.succeed();
        });

        add("hammers_have_their_own_durability_and_speed", helper -> {
            hammer(helper, "gold", 32, 12);
            hammer(helper, "copper", 190, 5);
            hammer(helper, "iron", 250, 6);
            hammer(helper, "bronze", 375, 6.5F);
            hammer(helper, "invar", 450, 7);
            hammer(helper, "platinum", 800, 7.25F);
            hammer(helper, "emerald", 1200, 7.5F);
            hammer(helper, "diamond", 1561, 8);
            hammer(helper, "netherite", 2031, 9);
            hammer(helper, "allthemodium", 0, 15);
            hammer(helper, "vibranium", 0, 20);
            hammer(helper, "unobtainium", 0, 25);
            helper.succeed();
        });
        add("vibration_dampening_hides_from_sculk", helper -> {
            var level = helper.getLevel();
            BlockPos sensorAt = new BlockPos(3, 1, 3);
            BlockPos shriekerAt = new BlockPos(6, 1, 3);
            helper.setBlock(sensorAt, Blocks.SCULK_SENSOR);
            helper.setBlock(shriekerAt, Blocks.SCULK_SHRIEKER);
            var sensor = helper.getBlockEntity(sensorAt, SculkSensorBlockEntity.class);
            BlockPos sensorPos = helper.absolutePos(sensorAt);
            BlockPos shriekerPos = helper.absolutePos(shriekerAt);
            ServerPlayer player = player(helper, 1.5, 1, 1.5);
            ItemStack boots = gear("allthemodium_boots", Ability.VIBRATION_DAMPENING);
            for (boolean on : new boolean[] {true, false}) {
                boots.set(ModAbilities.ABILITIES.get(), ModAbilities.get(boots).with(Ability.VIBRATION_DAMPENING, on ? 1 : 0));
                player.setItemSlot(EquipmentSlot.FEET, boots);
                var data = sensor.getVibrationData();
                data.getSelectionStrategy().startOver();
                level.getBlockState(sensorPos).getBlock().stepOn(level, sensorPos, level.getBlockState(sensorPos), player);
                helper.assertTrue(data.getSelectionStrategy().chosenCandidate(level.getGameTime() + 1).isPresent() != on, "standing on a sensor, on: " + on);
                boolean heard = sensor.getListener().handleGameEvent(level, GameEvent.BLOCK_PLACE, GameEvent.Context.of(player), player.position());
                helper.assertTrue(heard != on, "placing a block near a sensor, on: " + on);
                level.getBlockState(shriekerPos).getBlock().stepOn(level, shriekerPos,
                        level.getBlockState(shriekerPos).setValue(SculkShriekerBlock.CAN_SUMMON, true), player);
                helper.assertTrue(level.getBlockState(shriekerPos).getValue(SculkShriekerBlock.SHRIEKING) != on, "standing on a shrieker, on: " + on);
            }
            helper.succeed();
        });
        add("steady_ice_keeps_brittle_ice_whole", helper -> {
            for (int x : new int[] {1, 4}) helper.setBlock(new BlockPos(x, 2, 3), Blocks.BRITTLE_ICE);
            ServerPlayer safe = player(helper, 1.5, 3, 3.5);
            safe.setItemSlot(EquipmentSlot.FEET, gear("allthemodium_boots", Ability.STEADY_ICE));
            ServerPlayer plain = player(helper, 4.5, 3, 3.5);
            plain.setItemSlot(EquipmentSlot.FEET, gear("allthemodium_boots"));
            // Four cracks, 24 ticks apart.
            helper.onEachTick(() -> {
                for (ServerPlayer player : new ServerPlayer[] {safe, plain}) {
                    player.move(MoverType.SELF, new Vec3(0, -0.1, 0));
                    player.applyEffectsFromBlocks(player.position(), player.position());
                }
            });
            helper.runAfterDelay(120, () -> {
                helper.assertBlockProperty(new BlockPos(1, 2, 3), BlockStateProperties.AGE_3, 0);
                helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 2, 3));
                helper.succeed();
            });
        });
        add("potion_canister_fills_and_drains", helper -> {
            ItemStack canister = new ItemStack(ModAbilities.POTION_CANISTER.get());
            ItemStack poison = PotionContents.createItemStack(Items.POTION, Potions.POISON);
            for (int i = 0; i < 4; i++) helper.assertTrue(PotionCanisterItem.fill(canister, poison), "bottle " + i + " should fit");
            helper.assertFalse(PotionCanisterItem.fill(canister, poison), "a fifth bottle should not fit");
            PotionCanisterItem.drain(canister, 500);
            helper.assertFalse(PotionCanisterItem.fill(canister, PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS)), "potions should not mix");
            PotionCanisterItem.drain(canister, 500);
            helper.assertTrue(PotionCanisterItem.contents(canister).equals(PotionContents.EMPTY), "should be empty");
            helper.succeed();
        });
        add("potion_arrow_poisons", helper -> {
            Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(12, 1, 5));
            ServerPlayer player = shoot(helper, gear("unobtainium_crossbow", Ability.POTION_ARROW));
            helper.assertValueEqual(PotionCanisterItem.amount(player.getInventory().getItem(8)), 225, "potion left");
            helper.succeedWhen(() -> helper.assertTrue(golem.hasEffect(MobEffects.POISON), "golem should be poisoned"));
        });
        add("splash_arrow_hits_neighbours", helper -> {
            helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(12, 1, 5));
            Mob other = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(12, 1, 7));
            shoot(helper, gear("unobtainium_crossbow", Ability.SPLASH));
            helper.succeedWhen(() -> helper.assertTrue(other.hasEffect(MobEffects.POISON), "the cow next to it should be poisoned"));
        });
        add("lingering_arrow_leaves_cloud", helper -> {
            helper.setBlock(new BlockPos(12, 1, 5), Blocks.STONE);
            helper.setBlock(new BlockPos(12, 2, 5), Blocks.STONE);
            shoot(helper, gear("unobtainium_crossbow", Ability.LINGERING));
            helper.succeedWhen(() -> helper.assertTrue(!helper.getEntities(EntityTypes.AREA_EFFECT_CLOUD).isEmpty(), "no cloud"));
        });
        add("homing_arrow_turns", helper -> {
            // Off to the side of the shot, so only a homing arrow hits it.
            Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(12, 1, 10));
            shoot(helper, gear("unobtainium_crossbow", Ability.HOMING));
            helper.succeedWhen(() -> helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth() || !zombie.isAlive(), "husk not hit"));
        });
        add("homing_arrow_ignores_animals", helper -> {
            Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(12, 1, 10));
            shoot(helper, gear("unobtainium_crossbow", Ability.HOMING));
            helper.runAfterDelay(40, () -> {
                helper.assertTrue(cow.getHealth() == cow.getMaxHealth(), "cow should not be hit");
                helper.succeed();
            });
        });
        add("phase_arrow_flies_through_wall", helper -> {
            for (int z = 3; z < 9; z++) {
                for (int y = 1; y < 6; y++) helper.setBlock(new BlockPos(8, y, z), Blocks.STONE);
            }
            Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(12, 1, 5));
            shoot(helper, gear("unobtainium_crossbow", Ability.PHASE));
            helper.succeedWhen(() -> helper.assertTrue(cow.getHealth() < cow.getMaxHealth() || !cow.isAlive(), "cow not hit"));
        });
        add("epic_arrow_hits_several", helper -> {
            Mob[] mobs = new Mob[3];
            for (int i = 0; i < 3; i++) {
                mobs[i] = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(12, 1, 5 + 4 * i));
            }
            ItemStack crossbow = gear("unobtainium_crossbow", Ability.EPIC_ARROW);
            ServerPlayer player = player(helper, 3.5, 1, 5.5);
            ActiveAbilities.activate(player, crossbow, Ability.EPIC_ARROW);
            helper.assertTrue(crossbow.has(ModAbilities.EPIC_READY.get()), "epic arrow should be ready");
            shoot(helper, player, crossbow);
            helper.assertFalse(crossbow.has(ModAbilities.EPIC_READY.get()), "the shot should use it up");
            helper.assertTrue(ModAbilities.cooldownLeft(crossbow, Ability.EPIC_ARROW, helper.getLevel().getGameTime()) > 0, "no cooldown");
            helper.succeedWhen(() -> {
                for (Mob mob : mobs) helper.assertFalse(mob.isAlive(), "every husk should die");
            });
        });
        add("axe_strips_ancient_logs", helper -> {
            BlockPos pos = new BlockPos(7, 1, 5);
            helper.setBlock(pos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("abracadabra", "ancient_log")));
            GameTests.useOn(helper, player(helper, 5.5, 1, 5.5), new ItemStack(Items.IRON_AXE), pos, net.minecraft.core.Direction.WEST);
            helper.assertTrue(helper.getBlockState(pos).toString().contains("stripped_ancient_log"), "not stripped");
            helper.succeed();
        });
        for (String family : java.util.List.of("ancient", "soul", "demonic")) {
            add("leaves_hang_over_air_" + family, helper -> {
                BlockPos pos = new BlockPos(5, 3, 5);
                var leaves = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(Abracadabra.MODID, family + "_leaves"));
                var hanging = net.minecraft.world.level.block.state.properties.BlockStateProperties.HANGING;
                helper.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE);
                helper.setBlock(pos, leaves);
                helper.assertFalse(helper.getBlockState(pos).getValue(hanging), "hangs into stone");
                helper.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.AIR);
                helper.assertTrue(helper.getBlockState(pos).getValue(hanging), "doesn't hang over air");
                helper.setBlock(pos.below(), leaves);
                helper.assertFalse(helper.getBlockState(pos).getValue(hanging), "hangs into leaves");
                helper.succeed();
            });
        }
        add("plain_arrow_unchanged", helper -> {
            shoot(helper, gear("unobtainium_crossbow"));
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(UpgradedArrow.class, helper.getBounds()).isEmpty(), "should be a vanilla arrow");
            helper.succeed();
        });
    }

    /** Checks a hammer's durability (0: unbreakable) and speed, and that crafting with it wears it out on its last use. */
    private static void hammer(GameTestHelper helper, String metal, int durability, float speed) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Abracadabra.MODID, metal + "_ore_hammer")));
        helper.assertValueEqual(stack.getMaxDamage(), durability, metal + " durability");
        for (var block : new Block[] {Blocks.STONE, Blocks.OAK_LOG, Blocks.DIRT}) {
            helper.assertValueEqual(stack.getDestroySpeed(block.defaultBlockState()), speed, metal + " speed");
        }
        helper.assertTrue(stack.getCraftingRemainder() != null, metal + " hammer lost in crafting");
        if (durability > 0) {
            stack.setDamageValue(durability - 1);
            helper.assertTrue(stack.getCraftingRemainder() == null, metal + " hammer outlived its durability");
        }
    }

    private static void walk(GameTestHelper helper, boolean phase) {
        for (int x = 7; x < 9; x++) {
            helper.setBlock(new BlockPos(x, 1, 5), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 2, 5), Blocks.STONE);
        }
        ServerPlayer player = player(helper, 5.5, 1, 5.5);
        ItemStack leggings = gear("unobtainium_leggings", Ability.PHASE);
        if (!phase) leggings.set(ModAbilities.ABILITIES.get(), ModAbilities.get(leggings).with(Ability.PHASE, 0));
        player.setItemSlot(EquipmentSlot.LEGS, leggings);
        // First into the wall, then out of the far side.
        player.move(MoverType.SELF, new Vec3(2.5, -0.1, 0));
        helper.assertValueEqual(player.isInWall(), false, "suffocating");
        player.move(MoverType.SELF, new Vec3(2.5, -0.1, 0));
        double x = helper.relativeVec(player.position()).x;
        helper.assertTrue(phase ? x > 10 : x < 7, "ended at x=" + x);
        helper.assertTrue(Math.abs(helper.relativeVec(player.position()).y - 1) < 0.01, "did not stay on the floor");
        helper.succeed();
    }

    private static ServerPlayer shoot(GameTestHelper helper, ItemStack weapon) {
        ServerPlayer player = player(helper, 3.5, 1, 5.5);
        ItemStack canister = new ItemStack(ModAbilities.POTION_CANISTER.get());
        PotionCanisterItem.fill(canister, PotionContents.createItemStack(Items.POTION, Potions.POISON));
        player.getInventory().setItem(8, canister);
        shoot(helper, player, weapon);
        return player;
    }

    /** Shoots a loaded crossbow along +X, slightly down so it hits mobs shorter than the player. */
    private static void shoot(GameTestHelper helper, ServerPlayer player, ItemStack weapon) {
        player.setXRot(4);
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        weapon.set(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES,
                net.minecraft.world.item.component.ChargedProjectiles.ofNonEmpty(java.util.List.of(new ItemStack(Items.ARROW))));
        weapon.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    }
}
