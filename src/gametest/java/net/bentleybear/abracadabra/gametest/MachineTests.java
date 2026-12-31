package net.bentleybear.abracadabra.gametest;

import static net.bentleybear.abracadabra.gametest.GameTests.add;
import static net.bentleybear.abracadabra.gametest.GameTests.player;

import net.minecraft.world.level.block.state.BlockState;
import net.bentleybear.abracadabra.registry.ModCrystals;
import net.bentleybear.abracadabra.gadget.WandItem;
import net.bentleybear.abracadabra.gadget.Gadgets;
import net.bentleybear.abracadabra.fluid.ModFluids;
import net.bentleybear.abracadabra.machine.MachineBlock;
import net.bentleybear.abracadabra.machine.MachineBlockEntity;
import net.bentleybear.abracadabra.machine.MachineMenu;
import net.bentleybear.abracadabra.machine.MachineSetting;
import net.bentleybear.abracadabra.machine.MachineType;
import net.bentleybear.abracadabra.machine.Machines;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Each machine doing its job, in its simple and advanced form, plus the screen. */
final class MachineTests {

    private MachineTests() {
    }

    private static final BlockPos AT = new BlockPos(5, 2, 5);
    private static final BlockPos FRONT = AT.east();

    /** A machine facing east, placed the way a player's would be, and full of power if it needs any. */
    static MachineBlockEntity place(GameTestHelper helper, MachineType type, BlockPos pos, Direction facing, Player owner) {
        Block block = Machines.block(type);
        helper.setBlock(pos, block.defaultBlockState().setValue(MachineBlock.FACING, facing));
        BlockPos at = helper.absolutePos(pos);
        block.setPlacedBy(helper.getLevel(), at, helper.getLevel().getBlockState(at), owner, new ItemStack(block));
        MachineBlockEntity machine = helper.getBlockEntity(pos, MachineBlockEntity.class);
        machine.set(MachineSetting.SPEED, 1);
        if (type.isAdvanced() || type == MachineType.FORGER) {
            var energy = helper.getLevel().getCapability(Capabilities.Energy.BLOCK, at, null);
            try (Transaction transaction = Transaction.openRoot()) {
                energy.insert(Integer.MAX_VALUE, transaction);
                transaction.commit();
            }
        }
        return machine;
    }

    private static MachineBlockEntity place(GameTestHelper helper, MachineType type) {
        return place(helper, type, AT, Direction.EAST, null);
    }

    /** One tick ahead of time. */
    static void tick(MachineBlockEntity machine, net.minecraft.server.level.ServerLevel level) {
        BlockState state = machine.getBlockState();
        ((MachineBlock) state.getBlock()).getTicker(level, state, Machines.ENTITY.get()).tick(level, machine.getBlockPos(), state, machine);
    }

    static int power(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(Capabilities.Energy.BLOCK, helper.absolutePos(pos), null).getAmountAsInt();
    }

    static void fill(GameTestHelper helper, BlockPos pos, FluidResource fluid, int amount) {
        var tank = helper.getLevel().getCapability(Capabilities.Fluid.BLOCK, helper.absolutePos(pos), null);
        try (Transaction transaction = Transaction.openRoot()) {
            tank.insert(fluid, amount, transaction);
            transaction.commit();
        }
    }

    static int fluid(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(Capabilities.Fluid.BLOCK, helper.absolutePos(pos), null).getAmountAsInt(0);
    }

    /** Does something while there is another recipe. Other tests look at all recipes, so it is gone after that. */
    static void withRecipe(GameTestHelper helper, String json, Runnable test) {
        var level = helper.getLevel();
        var id = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("abracadabra", "test"));
        var recipe = net.minecraft.world.item.crafting.Recipe.CODEC.parse(level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE),
                com.google.gson.JsonParser.parseString(json)).getOrThrow();
        var before = level.recipeAccess().recipeMap();
        var all = new java.util.ArrayList<>(before.values());
        all.add(new net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.Recipe<?>>(id, recipe.value()));
        setRecipes(helper, net.minecraft.world.item.crafting.RecipeMap.createClient(all));
        try {
            test.run();
        } finally {
            setRecipes(helper, before);
        }
    }

    private static void setRecipes(GameTestHelper helper, net.minecraft.world.item.crafting.RecipeMap map) {
        try {
            var recipes = net.minecraft.world.item.crafting.RecipeManager.class.getDeclaredField("recipes");
            recipes.setAccessible(true);
            recipes.set(helper.getLevel().recipeAccess(), map);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void useMoltenMetal(GameTestHelper helper) {
        var level = helper.getLevel();
        MachineBlockEntity forger = place(helper, MachineType.FORGER, AT, Direction.UP, null);
        ServerPlayer player = player(helper, 4.5, 1, 6.5);
        MachineMenu menu = menu(player, forger);
        var tanks = level.getCapability(Capabilities.Fluid.BLOCK, helper.absolutePos(AT), null);
        FluidResource experience = FluidResource.of(ModFluids.LIQUID_EXPERIENCE.fluid().get());
        FluidResource molten = FluidResource.of(ModFluids.MOLTEN_VIBRANIUM.fluid().get());
        // Buckets and pipes find the right tank.
        ItemStack bucket = new ItemStack(ModFluids.MOLTEN_VIBRANIUM.bucket().get());
        menu.setCarried(bucket);
        menu.clickMenuButton(player, MachineMenu.clickTankId(false));
        helper.assertTrue(menu.getCarried().is(bucket.getItem()), "molten metal in the other tank");
        menu.clickMenuButton(player, MachineMenu.clickTankId(true));
        helper.assertTrue(menu.getCarried().is(Items.BUCKET), "bucket not emptied");
        helper.assertTrue(tanks.getAmountAsInt(0) == 0 && tanks.getAmountAsInt(1) == 1000, "tanks " + tanks.getAmountAsInt(0) + " " + tanks.getAmountAsInt(1));
        fill(helper, AT, experience, 9000);
        helper.assertTrue(tanks.getAmountAsInt(0) == 8000 && tanks.getAmountAsInt(1) == 1000, "experience in the molten tank");
        forger.setItem(0, new ItemStack(Items.SPONGE, 2));
        for (int i = 0; i < 20; i++) tick(forger, level);
        helper.assertTrue(forger.getItem(3).isEmpty(), "worked with too little molten metal");
        fill(helper, AT, molten, 700);
        // The tanks are saved, too.
        var registries = level.registryAccess();
        var copy = (MachineBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(forger.getBlockPos(), forger.getBlockState(),
                forger.saveWithFullMetadata(registries), registries);
        level.setBlockEntity(copy);
        for (int i = 0; i < 20; i++) tick(copy, level);
        helper.assertTrue(copy.getItem(3).is(Items.WET_SPONGE) && copy.getItem(3).getCount() == 1, "made " + copy.getItem(3));
        tanks = level.getCapability(Capabilities.Fluid.BLOCK, helper.absolutePos(AT), null);
        helper.assertTrue(tanks.getAmountAsInt(0) == 7000 && tanks.getAmountAsInt(1) == 200, "left " + tanks.getAmountAsInt(0) + " " + tanks.getAmountAsInt(1));
    }

    private static void openedBy(GameTestHelper helper, ServerPlayer player, BlockPos pos, boolean sneaking) {
        player.setShiftKeyDown(sneaking);
        BlockPos at = helper.absolutePos(pos);
        player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        player.setShiftKeyDown(false);
    }

    /** Opens a machine's menu without the packet for its screen, which a test player can't receive. */
    private static MachineMenu menu(ServerPlayer player, MachineBlockEntity machine) {
        MachineMenu menu = (MachineMenu) machine.createMenu(1, player.getInventory(), player);
        player.containerMenu = menu;
        return menu;
    }

    static void register() {
        add("breaker_breaks_and_wears_tool", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.SIMPLE_BLOCK_BREAKER);
            helper.setBlock(FRONT, Blocks.STONE);
            helper.setBlock(AT.west(), Blocks.STONE);
            machine.setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
            helper.succeedWhen(() -> {
                helper.assertBlockPresent(Blocks.AIR, FRONT);
                helper.assertItemEntityPresent(Items.COBBLESTONE);
                helper.assertBlockPresent(Blocks.STONE, AT.west());
                helper.assertTrue(machine.getItem(0).getDamageValue() == 1, "damage " + machine.getItem(0).getDamageValue());
            });
        });
        add("breaker_needs_the_right_tool", helper -> {
            place(helper, MachineType.SIMPLE_BLOCK_BREAKER).setItem(0, new ItemStack(Items.WOODEN_PICKAXE));
            helper.setBlock(FRONT, Blocks.DIAMOND_ORE);
            helper.runAfterDelay(60, () -> {
                helper.assertBlockPresent(Blocks.DIAMOND_ORE, FRONT);
                helper.succeed();
            });
        });
        add("advanced_breaker_area_and_filter", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.ADVANCED_BLOCK_BREAKER);
            machine.setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
            machine.set(MachineSetting.RADIUS_Z, 1);
            helper.setBlock(FRONT, Blocks.STONE);
            helper.setBlock(FRONT.north(), Blocks.BRICKS);
            helper.setBlock(FRONT.south(), Blocks.STONE);
            ServerPlayer player = player(helper, 4.5, 1, 6.5);
            MachineMenu menu = menu(player, machine);
            // The first filter slot follows the tool slot.
            menu.setCarried(new ItemStack(Items.BRICKS, 5));
            menu.clicked(1, 0, ContainerInput.PICKUP, player);
            helper.assertTrue(menu.getCarried().getCount() == 5, "the filter took the item");
            helper.succeedWhen(() -> {
                helper.assertBlockPresent(Blocks.AIR, FRONT);
                helper.assertBlockPresent(Blocks.AIR, FRONT.south());
                helper.assertBlockPresent(Blocks.BRICKS, FRONT.north());
                helper.assertTrue(power(helper, AT) == MachineType.ADVANCED_CLICKER.energyCapacity() - 100, "power " + power(helper, AT));
            });
        });
        add("advanced_machine_needs_power", helper -> {
            helper.setBlock(AT, Machines.block(MachineType.ADVANCED_BLOCK_PLACER).defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST));
            MachineBlockEntity machine = helper.getBlockEntity(AT, MachineBlockEntity.class);
            machine.set(MachineSetting.OFFSET_X, 1);
            machine.setItem(0, new ItemStack(Items.STONE, 8));
            helper.runAfterDelay(40, () -> {
                helper.assertBlockPresent(Blocks.AIR, FRONT);
                helper.succeed();
            });
        });
        add("placer_places", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.SIMPLE_BLOCK_PLACER);
            machine.setItem(0, new ItemStack(Items.FURNACE, 3));
            helper.succeedWhen(() -> {
                helper.assertBlockPresent(Blocks.FURNACE, FRONT);
                helper.assertTrue(machine.getItem(0).getCount() == 2, "left " + machine.getItem(0));
            });
        });
        add("advanced_placer_fills_area", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.ADVANCED_BLOCK_PLACER);
            machine.set(MachineSetting.RADIUS_Z, 1);
            machine.setItem(0, new ItemStack(Items.STONE, 2));
            machine.setItem(3, new ItemStack(Items.BRICKS, 2));
            helper.succeedWhen(() -> {
                for (BlockPos pos : new BlockPos[] {FRONT, FRONT.north(), FRONT.south()}) helper.assertBlockNotPresent(Blocks.AIR, pos);
                helper.assertTrue(machine.getItem(0).isEmpty() && machine.getItem(3).getCount() == 1, "left " + machine.getItem(3));
            });
        });
        add("pulse_runs_once", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.SIMPLE_DROPPER);
            machine.set(MachineSetting.REDSTONE, 3);
            machine.setItem(0, new ItemStack(Items.EMERALD, 10));
            machine.set(MachineSetting.DROP_COUNT, 3);
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(machine.getItem(0).getCount() == 10, "ran without a pulse");
                helper.setBlock(AT.west(), Blocks.REDSTONE_BLOCK);
            });
            helper.runAfterDelay(40, () -> {
                helper.assertTrue(machine.getItem(0).getCount() == 7, "left " + machine.getItem(0).getCount());
                helper.assertItemEntityCountIs(Items.EMERALD, FRONT, 3, 3);
                helper.succeed();
            });
        });
        add("advanced_dropper_drops_at_offset", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.ADVANCED_DROPPER);
            machine.set(MachineSetting.OFFSET_X, 0);
            machine.set(MachineSetting.OFFSET_Z, 3);
            machine.setItem(4, new ItemStack(Items.EMERALD, 1));
            helper.succeedWhen(() -> helper.assertItemEntityCountIs(Items.EMERALD, AT.south(3), 1.5, 1));
        });
        add("clicker_uses_blocks", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.SIMPLE_CLICKER);
            machine.setItem(0, new ItemStack(Items.IRON_HOE));
            helper.setBlock(FRONT, Blocks.GRASS_BLOCK);
            helper.succeedWhen(() -> {
                helper.assertBlockPresent(Blocks.FARMLAND, FRONT);
                helper.assertTrue(machine.getItem(0).getDamageValue() == 1, "damage " + machine.getItem(0).getDamageValue());
            });
        });
        add("clicker_fills_bucket", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.SIMPLE_CLICKER);
            machine.setItem(0, new ItemStack(Items.BUCKET));
            helper.setBlock(FRONT.below(), Blocks.STONE);
            helper.setBlock(FRONT, Blocks.LAVA);
            helper.succeedWhen(() -> helper.assertTrue(machine.getItem(0).is(Items.LAVA_BUCKET), "holds " + machine.getItem(0)));
        });
        add("clicker_attacks_mobs", helper -> {
            helper.setBlock(FRONT.below(), Blocks.STONE);
            Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, FRONT);
            Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, FRONT);
            MachineBlockEntity machine = place(helper, MachineType.SIMPLE_CLICKER);
            machine.setItem(0, new ItemStack(Items.DIAMOND_SWORD));
            machine.set(MachineSetting.CLICK_TYPE, 1);
            machine.set(MachineSetting.CLICK_TARGET, 3); // monsters
            helper.succeedWhen(() -> {
                // More than a fist would do: the sword's damage counts.
                float lost = zombie.getMaxHealth() - zombie.getHealth();
                helper.assertTrue(lost >= 5, "lost " + lost);
                helper.assertTrue(cow.getHealth() == cow.getMaxHealth(), "hit the cow");
            });
        });
        add("advanced_clicker_breeds_animals", helper -> {
            helper.setBlock(FRONT.below(), Blocks.STONE);
            Animal one = (Animal) helper.spawnWithNoFreeWill(EntityTypes.COW, FRONT);
            Animal two = (Animal) helper.spawnWithNoFreeWill(EntityTypes.COW, FRONT.east());
            MachineBlockEntity machine = place(helper, MachineType.ADVANCED_CLICKER);
            machine.setItem(0, new ItemStack(Items.WHEAT, 8));
            machine.set(MachineSetting.RADIUS_X, 2);
            machine.set(MachineSetting.RADIUS_Y, 2);
            machine.set(MachineSetting.CLICK_TARGET, 5); // grown animals
            helper.succeedWhen(() -> {
                helper.assertTrue(one.isInLove() && two.isInLove(), "not both fed");
                helper.assertTrue(machine.getItem(0).getCount() == 6, "left " + machine.getItem(0));
            });
        });
        add("swapper_swaps_chest", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 7.5);
            BlockPos other = new BlockPos(5, 2, 9);
            MachineBlockEntity machine = place(helper, MachineType.SIMPLE_SWAPPER, AT, Direction.EAST, player);
            MachineBlockEntity second = place(helper, MachineType.SIMPLE_SWAPPER, other, Direction.EAST, player);
            machine.set(MachineSetting.REDSTONE, 3);
            second.set(MachineSetting.REDSTONE, 3);
            helper.setBlock(FRONT, Blocks.CHEST);
            helper.getBlockEntity(FRONT, net.minecraft.world.level.block.entity.ChestBlockEntity.class).setItem(4, new ItemStack(Items.DIAMOND, 7));
            helper.setBlock(other.east(), Blocks.BRICKS);
            openedBy(helper, player, AT, true);
            openedBy(helper, player, other, true);
            helper.runAfterDelay(5, () -> helper.setBlock(AT.west(), Blocks.REDSTONE_BLOCK));
            helper.runAfterDelay(30, () -> {
                helper.assertBlockPresent(Blocks.BRICKS, FRONT);
                helper.assertBlockPresent(Blocks.CHEST, other.east());
                Container chest = helper.getBlockEntity(other.east(), net.minecraft.world.level.block.entity.ChestBlockEntity.class);
                helper.assertTrue(chest.getItem(4).getCount() == 7, "chest has " + chest.getItem(4));
                helper.assertEntityNotPresent(EntityTypes.ITEM);
                helper.succeed();
            });
        });
        add("advanced_swapper_swaps_mobs", helper -> {
            ServerPlayer player = player(helper, 3.5, 1, 7.5);
            BlockPos other = new BlockPos(5, 2, 9);
            MachineBlockEntity machine = place(helper, MachineType.ADVANCED_SWAPPER, AT, Direction.EAST, player);
            MachineBlockEntity second = place(helper, MachineType.ADVANCED_SWAPPER, other, Direction.EAST, player);
            for (MachineBlockEntity swapper : new MachineBlockEntity[] {machine, second}) {
                swapper.set(MachineSetting.REDSTONE, 3);
                swapper.set(MachineSetting.SWAP_BLOCKS, 0);
                swapper.set(MachineSetting.SWAP_ENTITIES, 2);
                swapper.set(MachineSetting.RADIUS_Y, 1);
            }
            Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, FRONT.below());
            Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, other.east().below());
            openedBy(helper, player, AT, true);
            openedBy(helper, player, other, true);
            helper.runAfterDelay(5, () -> helper.setBlock(AT.west(), Blocks.REDSTONE_BLOCK));
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(helper.relativeVec(cow.position()).z > 8.5, "cow at " + helper.relativeVec(cow.position()));
                helper.assertTrue(helper.relativeVec(pig.position()).z < 6.5, "pig at " + helper.relativeVec(pig.position()));
                helper.succeed();
            });
        });
        add("sensor_powers_lamp", helper -> {
            place(helper, MachineType.SIMPLE_SENSOR);
            helper.setBlock(AT.west(), Blocks.REDSTONE_LAMP);
            helper.runAfterDelay(10, () -> {
                helper.assertBlockProperty(AT.west(), net.minecraft.world.level.block.RedstoneLampBlock.LIT, false);
                helper.setBlock(FRONT, Blocks.STONE);
            });
            helper.runAfterDelay(30, () -> {
                helper.assertBlockProperty(AT.west(), net.minecraft.world.level.block.RedstoneLampBlock.LIT, true);
                helper.setBlock(AT, Blocks.AIR);
            });
            helper.runAfterDelay(50, () -> {
                helper.assertBlockProperty(AT.west(), net.minecraft.world.level.block.RedstoneLampBlock.LIT, false);
                helper.succeed();
            });
        });
        add("advanced_sensor_counts_items", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.ADVANCED_SENSOR);
            machine.set(MachineSetting.RADIUS_X, 2);
            machine.set(MachineSetting.RADIUS_Y, 2);
            machine.set(MachineSetting.SENSE_TARGET, 8); // items
            machine.set(MachineSetting.COMPARE, 2);
            machine.set(MachineSetting.SENSE_AMOUNT, 5);
            helper.setBlock(AT.west(), Blocks.REDSTONE_LAMP);
            helper.spawnItem(Items.EMERALD, new Vec3(6.5, 1, 5.5)).getItem().setCount(5);
            helper.succeedWhen(() -> helper.assertBlockProperty(AT.west(), net.minecraft.world.level.block.RedstoneLampBlock.LIT, true));
        });
        add("sensor_filters_by_caught_creature", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.ADVANCED_SENSOR);
            machine.set(MachineSetting.RADIUS_X, 2);
            machine.set(MachineSetting.RADIUS_Y, 1);
            machine.set(MachineSetting.RADIUS_Z, 2);
            machine.set(MachineSetting.SPEED, 1);
            machine.set(MachineSetting.SENSE_TARGET, 2); // mobs and players
            machine.set(MachineSetting.FILTER_MODE, 1);
            var blue = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, AT.east(2).north());
            blue.setColor(net.minecraft.world.item.DyeColor.BLUE);
            var white = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, AT.east(2).south());
            white.setColor(net.minecraft.world.item.DyeColor.WHITE);
            helper.spawnWithNoFreeWill(EntityTypes.PIG, AT.east(2));
            var caught = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, AT.east(2));
            caught.setColor(net.minecraft.world.item.DyeColor.BLUE);
            ServerPlayer player = player(helper, 4.5, 1, 6.5);
            MachineMenu menu = menu(player, machine);
            menu.setCarried(net.bentleybear.abracadabra.gadget.CreatureCatcherItem.catchMob(caught));
            menu.clicked(0, 0, ContainerInput.PICKUP, player);
            helper.runAfterDelay(15, () -> {
                helper.assertTrue(menu.status() >> 1 == 2, "sheep found: " + (menu.status() >> 1));
                machine.set(MachineSetting.MATCH_COMPONENTS, 1);
            });
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(menu.status() >> 1 == 1, "blue sheep found: " + (menu.status() >> 1));
                machine.set(MachineSetting.FILTER_MODE, 0);
            });
            helper.runAfterDelay(45, () -> {
                helper.assertTrue(menu.status() >> 1 >= 2, "others found: " + (menu.status() >> 1));
                machine.set(MachineSetting.FILTER_MODE, 1);
                player.snapTo(helper.absoluteVec(new Vec3(6.5, 1, 5.5)));
                ItemStack tag = new ItemStack(Items.NAME_TAG);
                tag.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, player.getName());
                menu.setCarried(tag);
                menu.clicked(0, 0, ContainerInput.PICKUP, player);
            });
            helper.runAfterDelay(60, () -> {
                helper.assertTrue(menu.status() >> 1 == 1, "players found: " + (menu.status() >> 1));
                helper.succeed();
            });
        });
        add("item_collector_fills_chest", helper -> {
            helper.setBlock(AT.below(), Blocks.CHEST);
            MachineBlockEntity machine = place(helper, MachineType.ITEM_COLLECTOR, AT, Direction.DOWN, null);
            machine.set(MachineSetting.RADIUS_X, 3);
            helper.spawnItem(Items.EMERALD, new Vec3(7.5, 1, 7.5));
            Container chest = helper.getBlockEntity(AT.below(), net.minecraft.world.level.block.entity.ChestBlockEntity.class);
            helper.succeedWhen(() -> {
                helper.assertTrue(chest.getItem(0).is(Items.EMERALD), "chest has " + chest.getItem(0));
                helper.assertEntityNotPresent(EntityTypes.ITEM);
            });
        });
        add("fluid_collector_and_placer", helper -> {
            place(helper, MachineType.SIMPLE_FLUID_COLLECTOR);
            helper.setBlock(FRONT, Blocks.LAVA);
            BlockPos placer = new BlockPos(5, 2, 9);
            place(helper, MachineType.SIMPLE_FLUID_PLACER, placer, Direction.EAST, null);
            fill(helper, placer, FluidResource.of(net.minecraft.world.level.material.Fluids.LAVA), 2500);
            helper.succeedWhen(() -> {
                helper.assertTrue(fluid(helper, AT) == 1000, "collected " + fluid(helper, AT));
                helper.assertTrue(helper.getBlockState(placer.east()).getFluidState().isSource(), "nothing placed");
                helper.assertTrue(fluid(helper, placer) == 1500, "left " + fluid(helper, placer));
            });
        });
        add("advanced_fluid_collector_drains_area", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.ADVANCED_FLUID_COLLECTOR);
            machine.set(MachineSetting.RADIUS_Z, 1);
            for (BlockPos pos : new BlockPos[] {FRONT, FRONT.north(), FRONT.south()}) {
                helper.setBlock(pos.below(), Blocks.STONE);
                helper.setBlock(pos, Blocks.LAVA);
            }
            helper.succeedWhen(() -> helper.assertTrue(fluid(helper, AT) == 3000, "collected " + fluid(helper, AT)));
        });
        add("experience_holder_stores_and_keeps", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 6.5);
            helper.setBlock(AT.below(), Blocks.STONE);
            MachineBlockEntity machine = place(helper, MachineType.EXPERIENCE_HOLDER, AT, Direction.DOWN, player);
            player.giveExperienceLevels(30);
            MachineMenu menu = menu(player, machine);
            int store = MachineMenu.buttonId(menu.type.settings.indexOf(MachineSetting.STORE_XP), false, true);
            menu.clickMenuButton(player, store);
            helper.assertTrue(player.experienceLevel == 20, "player level " + player.experienceLevel);
            // Levels 21 to 30 take 1395 - 550 points.
            helper.assertTrue(menu.status() == 845, "stored " + menu.status());
            ExperienceOrb.award(helper.getLevel(), helper.absoluteVec(new Vec3(6.5, 1, 4.5)), 55);
            machine.set(MachineSetting.TARGET_LEVEL, 25);
            helper.runAfterDelay(20, () -> {
                helper.assertTrue(player.experienceLevel == 25, "now level " + player.experienceLevel);
                int kept = menu.status();
                helper.assertTrue(kept == 900 - (910 - 550), "kept " + kept);
                helper.getLevel().destroyBlock(helper.absolutePos(AT), true);
                ItemEntity drop = helper.getEntities(EntityTypes.ITEM).getFirst();
                helper.assertTrue(drop.getItem().getOrDefault(Machines.STORED_EXPERIENCE.get(), 0) == kept, "item has " + drop.getItem());
                helper.succeed();
            });
        });
        add("experience_holder_gives_fluid", helper -> {
            ServerPlayer player = player(helper, 5.5, 1, 6.5);
            helper.setBlock(AT.below(), Blocks.STONE);
            MachineBlockEntity machine = place(helper, MachineType.EXPERIENCE_HOLDER, AT, Direction.DOWN, player);
            player.giveExperienceLevels(10);
            MachineMenu menu = menu(player, machine);
            menu.clickMenuButton(player, MachineMenu.buttonId(menu.type.settings.indexOf(MachineSetting.STORE_XP), true, false));
            helper.assertTrue(menu.status() == 160 && fluid(helper, AT) == 3200, "stored " + menu.status());
            // A bucket takes 50 points, and gives them back.
            BlockPos at = helper.absolutePos(AT);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            for (int points : new int[] {110, 160}) {
                player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
                helper.assertTrue(menu.status() == points, "now " + menu.status());
                helper.assertTrue(player.getMainHandItem().is(points == 110 ? ModFluids.LIQUID_EXPERIENCE.bucket().get() : Items.BUCKET), "holding " + player.getMainHandItem());
            }
            // Half points stay, and a cancelled transfer changes nothing.
            var tank = helper.getLevel().getCapability(Capabilities.Fluid.BLOCK, at, null);
            try (Transaction transaction = Transaction.openRoot()) {
                helper.assertTrue(tank.extract(tank.getResource(0), 110, transaction) == 100, "wrong amount");
            }
            helper.assertTrue(menu.status() == 160, "cancelled, but " + menu.status());
            helper.succeed();
        });
        add("player_accessor_reaches_inventory", helper -> {
            ServerPlayer player = player(helper, 9.5, 1, 9.5);
            place(helper, MachineType.PLAYER_ACCESSOR, AT, Direction.UP, player).set(MachineSetting.SIDE_NORTH, 1);
            BlockPos at = helper.absolutePos(AT);
            var top = helper.getLevel().getCapability(Capabilities.Item.BLOCK, at, Direction.UP);
            var north = helper.getLevel().getCapability(Capabilities.Item.BLOCK, at, Direction.NORTH);
            try (Transaction transaction = Transaction.openRoot()) {
                helper.assertTrue(top.insert(ItemResource.of(Items.EMERALD), 5, transaction) == 5, "no room at the top");
                helper.assertTrue(north.insert(ItemResource.of(Items.EMERALD), 5, transaction) == 0, "emeralds in the armor slots");
                helper.assertTrue(north.insert(ItemResource.of(Items.IRON_HELMET), 1, transaction) == 1, "no helmet");
                transaction.commit();
            }
            helper.assertTrue(player.getInventory().countItem(Items.EMERALD) == 5, "no emeralds");
            helper.assertTrue(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.IRON_HELMET), "not wearing it");
            ServerPlayer stranger = player(helper, 4.5, 1, 6.5);
            openedBy(helper, stranger, AT, false);
            helper.assertTrue(stranger.containerMenu == stranger.inventoryMenu, "a stranger opened it");
            helper.succeed();
        });
        add("generators_power_machines", helper -> {
            place(helper, MachineType.FUEL_GENERATOR, AT, Direction.UP, null).setItem(0, new ItemStack(Items.COAL, 2));
            helper.setBlock(AT.east(), Machines.block(MachineType.ADVANCED_SENSOR));
            BlockPos lava = new BlockPos(5, 2, 9);
            place(helper, MachineType.LAVA_GENERATOR, lava, Direction.UP, null);
            fill(helper, lava, FluidResource.of(net.minecraft.world.level.material.Fluids.WATER), 1000);
            helper.assertTrue(fluid(helper, lava) == 0, "took water");
            fill(helper, lava, FluidResource.of(net.minecraft.world.level.material.Fluids.LAVA), 1000);
            helper.runAfterDelay(41, () -> {
                int made = power(helper, AT.east()) + power(helper, AT);
                helper.assertTrue(made >= 2100 && made <= 2520, "coal made " + made);
                int hot = power(helper, lava);
                helper.assertTrue(hot >= 15600 && hot <= 16800, "lava made " + hot);
                helper.succeed();
            });
        });
        add("fuel_generator_burns_coal_for_20_seconds", helper -> {
            MachineBlockEntity generator = place(helper, MachineType.FUEL_GENERATOR, AT, Direction.UP, null);
            generator.setItem(0, new ItemStack(Items.COAL, 2));
            for (int i = 0; i < 400; i++) tick(generator, helper.getLevel());
            helper.assertTrue(power(helper, AT) == 24_000, "a piece of coal made " + power(helper, AT));
            helper.assertTrue(generator.getItem(0).getCount() == 1, "left " + generator.getItem(0));
            tick(generator, helper.getLevel());
            helper.assertTrue(generator.getItem(0).isEmpty(), "the first is still burning");
            helper.succeed();
        });
        add("lava_generator_burns_soul_lava", helper -> {
            MachineBlockEntity generator = place(helper, MachineType.LAVA_GENERATOR, AT, Direction.UP, null);
            ServerPlayer player = player(helper, 4.5, 1, 6.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModFluids.SOUL_LAVA.bucket().get()));
            BlockPos at = helper.absolutePos(AT);
            player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "bucket not emptied");
            fill(helper, AT, FluidResource.of(net.minecraft.world.level.material.Fluids.LAVA), 1000);
            helper.assertTrue(fluid(helper, AT) == 1000, "mixed with lava: " + fluid(helper, AT));
            helper.runAfterDelay(80, () -> {
                int made = power(helper, AT);
                int left = fluid(helper, AT);
                // 3200 per tick, and one millibucket every 8 ticks.
                helper.assertTrue(made % 3200 == 0 && made >= 78 * 3200 && made <= 82 * 3200, "made " + made);
                helper.assertTrue(left == 1000 - (made / 3200 + 7) / 8, "left " + left + " after " + made);
                helper.succeed();
            });
        });
        add("generator_holds_a_million", helper -> {
            for (MachineType type : new MachineType[] {MachineType.FUEL_GENERATOR, MachineType.LAVA_GENERATOR}) {
                BlockPos pos = type == MachineType.FUEL_GENERATOR ? AT : new BlockPos(5, 2, 9);
                place(helper, type, pos, Direction.UP, null);
                var energy = helper.getLevel().getCapability(Capabilities.Energy.BLOCK, helper.absolutePos(pos), Direction.UP);
                helper.assertTrue(energy.getCapacityAsInt() == 1_000_000, "holds " + energy.getCapacityAsInt());
            }
            helper.succeed();
        });
        add("generator_charges_item_in_slot", helper -> {
            MachineBlockEntity generator = place(helper, MachineType.FUEL_GENERATOR, AT, Direction.UP, null);
            ServerPlayer player = player(helper, 4.5, 1, 6.5);
            MachineMenu menu = menu(player, generator);
            // Shift-click sorts them into the right slots.
            player.getInventory().setItem(0, new ItemStack(Gadgets.ALLTHEMODIUM_WAND.get()));
            player.getInventory().setItem(1, new ItemStack(Items.COAL, 3));
            for (int slot = menu.slots.size() - 9; slot < menu.slots.size() - 7; slot++) menu.quickMoveStack(player, slot);
            helper.assertTrue(generator.getItem(0).is(Items.COAL), "no coal: " + generator.getItem(0));
            helper.assertTrue(generator.getItem(1).is(Gadgets.ALLTHEMODIUM_WAND.get()), "no wand: " + generator.getItem(1));
            helper.assertFalse(generator.canTakeItemThroughFace(1, generator.getItem(1), Direction.DOWN), "hopper takes an empty wand");
            helper.assertFalse(generator.canPlaceItem(1, new ItemStack(Items.COAL)), "coal in the charging slot");
            helper.runAfterDelay(20, () -> {
                int power = WandItem.power(generator.getItem(1));
                helper.assertTrue(power >= 900 && power <= 1320, "charged " + power);
                generator.getItem(1).set(Gadgets.WAND_POWER.get(), 10_000);
                helper.assertTrue(generator.canTakeItemThroughFace(1, generator.getItem(1), Direction.DOWN), "hopper leaves a full wand");
                helper.succeed();
            });
        });
        add("generator_ignores_redstone", helper -> {
            // Saved with a setting from when it had one.
            MachineBlockEntity generator = place(helper, MachineType.FUEL_GENERATOR, AT, Direction.UP, null);
            var saved = generator.saveWithFullMetadata(helper.getLevel().registryAccess());
            var settings = new net.minecraft.nbt.CompoundTag();
            settings.putInt(MachineSetting.REDSTONE.id(), 2);
            saved.put("settings", settings);
            generator.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
            generator.setItem(0, new ItemStack(Items.COAL));
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(power(helper, AT) > 0, "waits for redstone");
                helper.succeed();
            });
        });
        add("generator_charges_gem_gear", helper -> {
            ServerPlayer player = player(helper, 4.5, 1, 6.5);
            BlockPos[] places = {AT, new BlockPos(5, 2, 9)};
            String[] gear = {"ruby_chestplate", "peridot_pickaxe"};
            for (int i = 0; i < places.length; i++) {
                MachineBlockEntity generator = place(helper, MachineType.FUEL_GENERATOR, places[i], Direction.UP, null);
                MachineMenu menu = menu(player, generator);
                player.getInventory().setItem(0, GameTests.gear(gear[i]));
                player.getInventory().setItem(1, new ItemStack(Items.COAL, 3));
                for (int slot = menu.slots.size() - 9; slot < menu.slots.size() - 7; slot++) menu.quickMoveStack(player, slot);
                helper.runAfterDelay(20, () -> {
                    int power = net.bentleybear.abracadabra.item.GemGearItem.power(generator.getItem(1));
                    helper.assertTrue(power >= 900 && power <= 1320, "charged " + power);
                });
            }
            helper.runAfterDelay(21, helper::succeed);
        });
        add("forger_makes_budding_time_crystal", helper -> {
            MachineBlockEntity forger = place(helper, MachineType.FORGER, AT, Direction.UP, null);
            ServerPlayer player = player(helper, 4.5, 1, 6.5);
            MachineMenu menu = menu(player, forger);
            // One more than it takes. Dirt isn't an ingredient of anything.
            ItemStack[] items = {new ItemStack(Items.BUDDING_AMETHYST, 2), new ItemStack(Items.DIRT)};
            for (int i = 0; i < items.length; i++) {
                player.getInventory().setItem(i, items[i]);
                menu.quickMoveStack(player, menu.slots.size() - 9 + i);
            }
            helper.assertTrue(player.getInventory().getItem(1).is(Items.DIRT), "took dirt");
            helper.assertTrue(forger.getItem(0).is(Items.BUDDING_AMETHYST), "not in");
            helper.assertFalse(forger.canPlaceItem(2, new ItemStack(Items.BUDDING_AMETHYST)), "the same item in two slots");
            helper.assertFalse(forger.canPlaceItem(3, new ItemStack(Items.AMETHYST_BLOCK)), "into the output");
            helper.assertFalse(forger.canTakeItemThroughFace(0, forger.getItem(0), Direction.DOWN), "hopper takes ingredients");
            helper.assertTrue(forger.canTakeItemThroughFace(3, ItemStack.EMPTY, Direction.DOWN), "hopper can't take the result");
            fill(helper, AT, FluidResource.of(net.minecraft.world.level.material.Fluids.WATER), 1000);
            helper.assertTrue(fluid(helper, AT) == 0, "took water");
            FluidResource experience = FluidResource.of(ModFluids.LIQUID_EXPERIENCE.fluid().get());
            fill(helper, AT, experience, 3999);
            for (int i = 0; i < 20; i++) tick(forger, helper.getLevel());
            helper.assertTrue(power(helper, AT) == MachineType.FORGER.energyCapacity(), "started with too little experience");
            fill(helper, AT, experience, 501);
            helper.runAfterDelay(20, () -> {
                var lit = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
                helper.assertTrue(helper.getBlockState(AT).getValue(lit), "no fire while forging");
                helper.assertTrue(forger.shownFluid() == ModFluids.LIQUID_EXPERIENCE.fluid().get(), "window shows " + forger.shownFluid());
                int used = MachineType.FORGER.energyCapacity() - power(helper, AT);
                helper.assertTrue(used >= 18_000 && used <= 22_000, "used " + used);
                // The rest of the thousand ticks at once, across a reload halfway.
                for (int i = 0; i < 400; i++) tick(forger, helper.getLevel());
                var registries = helper.getLevel().registryAccess();
                var copy = (MachineBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(forger.getBlockPos(), forger.getBlockState(),
                        forger.saveWithFullMetadata(registries), registries);
                helper.getLevel().setBlockEntity(copy);
                for (int i = 0; i < 600; i++) tick(copy, helper.getLevel());
                helper.assertTrue(copy.getItem(3).is(ModCrystals.BUDDING_TIME_CRYSTAL.get().asItem()) && copy.getItem(3).getCount() == 1, "made " + copy.getItem(3));
                helper.assertTrue(copy.getItem(0).getCount() == 1 && fluid(helper, AT) == 500, "ingredients left");
                tick(copy, helper.getLevel());
                helper.assertFalse(helper.getBlockState(AT).getValue(lit), "fire still burning");
                helper.assertTrue(power(helper, AT) == 0, "power left " + power(helper, AT));
                helper.succeed();
            });
        });
        add("forger_uses_molten_metal", helper -> {
            // No recipe of the mod needs any yet.
            withRecipe(helper, """
                    {"type": "abracadabra:forging", "ingredients": [{"ingredient": "minecraft:sponge"}], "fluid": {"ingredient": "#c:experience", "amount": 1000},
                    "molten": {"ingredient": "abracadabra:molten_vibranium", "amount": 1500}, "result": {"id": "minecraft:wet_sponge"}, "energy": 100, "time": 10}""",
                    () -> useMoltenMetal(helper));
            helper.succeed();
        });
        add("forger_waits_for_power", helper -> {
            helper.setBlock(AT, Machines.block(MachineType.FORGER));
            MachineBlockEntity forger = helper.getBlockEntity(AT, MachineBlockEntity.class);
            forger.setItem(0, new ItemStack(Items.BUDDING_AMETHYST));
            fill(helper, AT, FluidResource.of(ModFluids.LIQUID_EXPERIENCE.fluid().get()), 4000);
            for (int i = 0; i < 1100; i++) tick(forger, helper.getLevel());
            helper.assertTrue(forger.getItem(3).isEmpty() && fluid(helper, AT) == 4000, "worked without power");
            helper.succeed();
        });
        add("forger_recipes_of_missing_mods_are_left_out", helper -> {
            var recipes = helper.getLevel().recipeAccess().recipeMap().byType(Machines.FORGING.get());
            helper.assertTrue(recipes.size() == 2, "recipes: " + recipes);
            helper.succeed();
        });
        // GeOre's and AE2's budding blocks are for the Casting Basin.
        add("forger_has_no_recipes_of_other_mods", helper -> {
            var files = helper.getLevel().getServer().getResourceManager().listResources("recipe/compat", id -> id.getPath().contains("/forging/"));
            helper.assertTrue(files.isEmpty(), "found " + files.keySet());
            helper.succeed();
        });
        add("fluid_slot_empties_and_fills_buckets", helper -> {
            var level = helper.getLevel();
            FluidResource lava = FluidResource.of(net.minecraft.world.level.material.Fluids.LAVA);
            for (MachineType type : new MachineType[] {MachineType.SIMPLE_FLUID_PLACER, MachineType.ADVANCED_FLUID_PLACER, MachineType.SIMPLE_FLUID_COLLECTOR,
                    MachineType.ADVANCED_FLUID_COLLECTOR, MachineType.LAVA_GENERATOR}) {
                helper.setBlock(AT, Blocks.AIR);
                MachineBlockEntity machine = place(helper, type, AT, Direction.UP, null);
                // Keep it from working: a generator stops when it is full, the others wait for redstone.
                machine.set(MachineSetting.REDSTONE, 2);
                if (type.isGenerator()) {
                    var full = machine.saveWithFullMetadata(level.registryAccess());
                    var energy = new net.minecraft.nbt.CompoundTag();
                    energy.putInt("energy", type.energyCapacity());
                    full.put("energy", energy);
                    machine.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), full));
                    helper.assertTrue(power(helper, AT) == type.energyCapacity(), "not full: " + power(helper, AT));
                }
                int slot = type.fluidSlot();
                machine.setItem(slot, new ItemStack(Items.LAVA_BUCKET));
                helper.assertFalse(machine.canTakeItemThroughFace(slot, machine.getItem(slot), Direction.DOWN), type + ": hopper takes it too soon");
                tick(machine, level);
                helper.assertTrue(fluid(helper, AT) == 1000 && machine.getItem(slot).is(Items.BUCKET), type + ": " + fluid(helper, AT) + " and " + machine.getItem(slot));
                helper.assertTrue(machine.canTakeItemThroughFace(slot, machine.getItem(slot), Direction.DOWN), type + ": hopper leaves the empty bucket");
                // It isn't filled again, not even after the machine was saved and loaded.
                for (int i = 0; i < 5; i++) tick(machine, level);
                var registries = level.registryAccess();
                machine.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, registries, machine.saveWithFullMetadata(registries)));
                tick(machine, level);
                helper.assertTrue(fluid(helper, AT) == 1000 && machine.getItem(slot).is(Items.BUCKET), type + ": filled the bucket again");
                // A new empty one is filled, and stays full.
                machine.setItem(slot, ItemStack.EMPTY);
                tick(machine, level);
                machine.setItem(slot, new ItemStack(Items.BUCKET));
                for (int i = 0; i < 5; i++) tick(machine, level);
                helper.assertTrue(fluid(helper, AT) == 0 && machine.getItem(slot).is(Items.LAVA_BUCKET), type + ": not filled, " + fluid(helper, AT));
                helper.assertTrue(machine.canTakeItemThroughFace(slot, machine.getItem(slot), Direction.DOWN), type + ": hopper leaves the full bucket");
                // Where there is no room or not enough for a bucket, nothing happens.
                fill(helper, AT, lava, 7500);
                machine.setItem(slot, ItemStack.EMPTY);
                tick(machine, level);
                machine.setItem(slot, new ItemStack(Items.LAVA_BUCKET));
                tick(machine, level);
                helper.assertTrue(fluid(helper, AT) == 7500 && machine.getItem(slot).is(Items.LAVA_BUCKET), type + ": overfull, " + fluid(helper, AT));
                machine.setItem(slot, ItemStack.EMPTY);
            }
            helper.succeed();
        });
        add("fluid_slot_takes_one_from_pipes", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.SIMPLE_FLUID_COLLECTOR, AT, Direction.UP, null);
            var pipe = helper.getLevel().getCapability(Capabilities.Item.BLOCK, helper.absolutePos(AT), Direction.NORTH);
            try (Transaction transaction = Transaction.openRoot()) {
                helper.assertTrue(pipe.insert(ItemResource.of(Items.STONE), 1, transaction) == 0, "took a stone");
                helper.assertTrue(pipe.insert(ItemResource.of(Items.BUCKET), 16, transaction) == 1, "not one bucket");
                helper.assertTrue(pipe.insert(ItemResource.of(Items.BUCKET), 16, transaction) == 0, "a second bucket");
                transaction.commit();
            }
            fill(helper, AT, FluidResource.of(net.minecraft.world.level.material.Fluids.WATER), 2000);
            tick(machine, helper.getLevel());
            // Trying to take it out changes nothing.
            try (Transaction transaction = Transaction.openRoot()) {
                helper.assertTrue(pipe.extract(ItemResource.of(Items.WATER_BUCKET), 1, transaction) == 1, "no full bucket: " + machine.getItem(0));
            }
            tick(machine, helper.getLevel());
            helper.assertTrue(machine.getItem(0).is(Items.WATER_BUCKET) && fluid(helper, AT) == 1000, "now " + fluid(helper, AT));
            helper.succeed();
        });
        add("fluid_slot_of_experience_holder_and_time_wand", helper -> {
            MachineBlockEntity holder = place(helper, MachineType.EXPERIENCE_HOLDER, AT, Direction.UP, null);
            holder.setItem(0, new ItemStack(ModFluids.LIQUID_EXPERIENCE.bucket().get()));
            tick(holder, helper.getLevel());
            helper.assertTrue(fluid(helper, AT) == 1000 && holder.getItem(0).is(Items.BUCKET), "stored " + fluid(helper, AT));
            BlockPos other = new BlockPos(5, 2, 9);
            MachineBlockEntity placer = place(helper, MachineType.SIMPLE_FLUID_PLACER, other, Direction.UP, null);
            placer.set(MachineSetting.REDSTONE, 2);
            fill(helper, other, FluidResource.of(ModFluids.TIME_FLUID.fluid().get()), 3000);
            placer.setItem(0, new ItemStack(Gadgets.TIME_WAND.get()));
            tick(placer, helper.getLevel());
            int left = fluid(helper, other);
            // A new wand already has a bucket in it, but it can't give any back.
            helper.assertTrue(left == 0 && placer.getItem(0).getOrDefault(Gadgets.TIME_FLUID.get(), 0) == 4000, "left " + left);
            helper.succeed();
        });
        add("forger_takes_power_from_items", helper -> {
            MachineBlockEntity forger = place(helper, MachineType.FORGER, AT, Direction.UP, null);
            ServerPlayer player = player(helper, 4.5, 1, 6.5);
            MachineMenu menu = menu(player, forger);
            int slot = MachineType.FORGER.chargeSlot();
            var saved = forger.saveWithFullMetadata(helper.getLevel().registryAccess());
            saved.remove("energy");
            var none = new net.minecraft.nbt.CompoundTag();
            none.putInt("energy", 0);
            saved.put("energy", none);
            forger.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
            forger.setItem(3, new ItemStack(Items.BUDDING_AMETHYST));
            ItemStack wand = new ItemStack(Gadgets.ALLTHEMODIUM_WAND.get());
            helper.assertFalse(forger.canPlaceItem(slot, wand), "takes an empty wand");
            wand.set(Gadgets.WAND_POWER.get(), 5000);
            player.getInventory().setItem(0, new ItemStack(Items.BUDDING_AMETHYST));
            player.getInventory().setItem(1, wand);
            for (int i = 0; i < 2; i++) menu.quickMoveStack(player, menu.slots.size() - 9 + i);
            helper.assertTrue(forger.getItem(0).is(Items.BUDDING_AMETHYST) && forger.getItem(3).getCount() == 1, "ingredient in the wrong slot");
            helper.assertTrue(forger.getItem(slot).is(Gadgets.ALLTHEMODIUM_WAND.get()), "no wand: " + forger.getItem(slot));
            int before = power(helper, AT);
            tick(forger, helper.getLevel());
            helper.assertTrue(power(helper, AT) == before + 4000 && WandItem.power(forger.getItem(slot)) == 1000, "power " + before + " to " + power(helper, AT));
            helper.assertFalse(forger.canTakeItemThroughFace(slot, forger.getItem(slot), Direction.DOWN), "hopper takes it too soon");
            for (int i = 0; i < 3; i++) tick(forger, helper.getLevel());
            helper.assertTrue(power(helper, AT) == before + 5000 && WandItem.power(forger.getItem(slot)) == 0, "power " + power(helper, AT));
            helper.assertTrue(forger.canTakeItemThroughFace(slot, forger.getItem(slot), Direction.DOWN), "hopper leaves the empty wand");
            helper.succeed();
        });
        add("forger_tanks_can_be_clicked_and_cleared", helper -> {
            MachineBlockEntity forger = place(helper, MachineType.FORGER, AT, Direction.UP, null);
            ServerPlayer player = player(helper, 4.5, 1, 6.5);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            MachineMenu menu = menu(player, forger);
            var full = ModFluids.LIQUID_EXPERIENCE.bucket().get();
            menu.setCarried(new ItemStack(full));
            menu.clickMenuButton(player, MachineMenu.clickTankId(false));
            helper.assertTrue(fluid(helper, AT) == 1000 && menu.getCarried().is(Items.BUCKET), "not emptied: " + menu.getCarried());
            menu.setCarried(new ItemStack(Items.LAVA_BUCKET));
            menu.clickMenuButton(player, MachineMenu.clickTankId(false));
            helper.assertTrue(fluid(helper, AT) == 1000 && menu.getCarried().is(Items.LAVA_BUCKET), "took lava");
            // One of a stack is filled, and goes to the inventory.
            fill(helper, AT, FluidResource.of(ModFluids.LIQUID_EXPERIENCE.fluid().get()), 2000);
            menu.setCarried(new ItemStack(Items.BUCKET, 5));
            menu.clickMenuButton(player, MachineMenu.clickTankId(false));
            helper.assertTrue(fluid(helper, AT) == 2000 && menu.getCarried().is(Items.BUCKET) && menu.getCarried().getCount() == 4, "left " + menu.getCarried());
            helper.assertTrue(player.getInventory().countItem(full) == 1, "full buckets: " + player.getInventory().countItem(full));
            fill(helper, AT, FluidResource.of(ModFluids.MOLTEN_VIBRANIUM.fluid().get()), 500);
            var tanks = helper.getLevel().getCapability(Capabilities.Fluid.BLOCK, helper.absolutePos(AT), null);
            menu.clickMenuButton(player, MachineMenu.clearTankId(false));
            helper.assertTrue(tanks.getAmountAsInt(0) == 0 && tanks.getAmountAsInt(1) == 500, "cleared the wrong tank");
            menu.clickMenuButton(player, MachineMenu.clearTankId(true));
            helper.assertTrue(tanks.getAmountAsInt(1) == 0, "molten metal left");
            helper.succeed();
        });
        add("budding_amethyst_in_experience_becomes_time_crystal", helper -> {
            helper.setBlock(AT.below(), Blocks.GLASS);
            for (Direction side : Direction.Plane.HORIZONTAL) helper.setBlock(AT.relative(side), Blocks.GLASS);
            helper.setBlock(AT, ModFluids.LIQUID_EXPERIENCE.block().get());
            var at = net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(AT));
            var dropped = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.BUDDING_AMETHYST, 2));
            dropped.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            helper.getLevel().addFreshEntity(dropped);
            helper.runAfterDelay(20, () -> {
                // One source changes only one of the two.
                helper.assertBlockPresent(Blocks.AIR, AT);
                helper.assertItemEntityCountIs(ModCrystals.BUDDING_TIME_CRYSTAL.get().asItem(), AT, 2, 1);
                helper.assertItemEntityCountIs(Items.BUDDING_AMETHYST, AT, 2, 1);
                helper.succeed();
            });
        });
        add("budding_time_crystal_grows", helper -> {
            helper.setBlock(AT, ModCrystals.BUDDING_TIME_CRYSTAL.get());
            BlockPos at = helper.absolutePos(AT);
            for (int i = 0; i < 600; i++) helper.getLevel().getBlockState(at).randomTick(helper.getLevel(), at, helper.getLevel().getRandom());
            for (Direction side : Direction.values()) {
                BlockState state = helper.getBlockState(AT.relative(side));
                helper.assertTrue(state.is(ModCrystals.GROWTH.getLast().get()) && state.getValue(MachineBlock.FACING) == side, side + ": " + state);
            }
            for (boolean pickaxe : new boolean[] {true, false}) {
                var drops = Block.getDrops(helper.getBlockState(AT.above()), helper.getLevel(), at.above(), null, null,
                        pickaxe ? new ItemStack(Items.IRON_PICKAXE) : ItemStack.EMPTY);
                helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ModCrystals.TIME_SHARD.get()) && drops.getFirst().getCount() == (pickaxe ? 4 : 2), "drops " + drops);
            }
            helper.succeed();
        });
        add("machine_settings_survive_reload", helper -> {
            MachineBlockEntity machine = place(helper, MachineType.ADVANCED_CLICKER);
            ServerPlayer player = player(helper, 4.5, 1, 6.5);
            MachineMenu menu = menu(player, machine);
            // Shift-right-click on the speed goes ten down from 1, so it stays; then shift-left to 10.
            int speed = menu.type.settings.indexOf(MachineSetting.SPEED);
            menu.clickMenuButton(player, MachineMenu.buttonId(speed, true, true));
            helper.assertTrue(machine.get(MachineSetting.SPEED) == 1, "speed " + machine.get(MachineSetting.SPEED));
            menu.clickMenuButton(player, MachineMenu.buttonId(speed, false, true));
            menu.clickMenuButton(player, MachineMenu.buttonId(menu.type.settings.indexOf(MachineSetting.OFFSET_Y), true, false));
            menu.setCarried(new ItemStack(Items.STONE));
            menu.clicked(1, 0, ContainerInput.PICKUP, player);
            var registries = helper.getLevel().registryAccess();
            var tag = machine.saveWithFullMetadata(registries);
            var copy = (MachineBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(machine.getBlockPos(), machine.getBlockState(), tag, registries);
            helper.assertTrue(copy.get(MachineSetting.SPEED) == 10 && copy.get(MachineSetting.OFFSET_Y) == -1 && copy.get(MachineSetting.OFFSET_X) == 1, "settings lost");
            helper.assertTrue(copy.saveWithFullMetadata(registries).equals(tag), "saved " + tag);
            helper.succeed();
        });
    }
}
