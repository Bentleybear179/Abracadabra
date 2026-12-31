package net.bentleybear.abracadabra.gametest;

import java.util.List;

import static net.bentleybear.abracadabra.gametest.GameTests.add;
import static net.bentleybear.abracadabra.gametest.MachineTests.fill;
import static net.bentleybear.abracadabra.gametest.MachineTests.fluid;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import net.bentleybear.abracadabra.casting.Casting;
import net.bentleybear.abracadabra.casting.CastShape;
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

    /** Right-clicks a tank on the screen with an item, and returns what is in hand then. */
    private static ItemStack clickTank(GameTestHelper helper, MachineBlockEntity foundry, boolean molten, net.minecraft.world.level.ItemLike item) {
        ServerPlayer player = GameTests.player(helper, 2.5, 1, 2.5);
        var menu = foundry.createMenu(1, player.getInventory(), player);
        menu.setCarried(new ItemStack(item));
        menu.clickMenuButton(player, net.bentleybear.abracadabra.machine.MachineMenu.clickTankId(molten));
        return menu.getCarried();
    }

    private static final BlockPos AT = new BlockPos(5, 2, 5);

    /** The molten fluids of this mod that are only for items of other mods. */
    private static final List<String> OTHER_MODS = List.of("molten_certus_quartz", "molten_topaz", "molten_monazite", "molten_uraninite", "molten_tungsten");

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
        return MachineTests.place(helper, MachineType.FOUNDRY, AT, Direction.NORTH, null);
    }

    private static MachineBlockEntity hotFoundry(GameTestHelper helper) {
        MachineBlockEntity foundry = foundry(helper);
        fill(helper, AT, FluidResource.of(Fluids.LAVA), 8000);
        return foundry;
    }

    /** What has melted. */
    private static int molten(GameTestHelper helper) {
        return tanks(helper).getAmountAsInt(1);
    }

    private static net.neoforged.neoforge.transfer.ResourceHandler<FluidResource> tanks(GameTestHelper helper) {
        return helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK, helper.absolutePos(AT), null);
    }

    /** Checks what is in the tank from the bottom: fluids and amounts by turns. */
    private static void layers(GameTestHelper helper, Object... expected) {
        for (int i = 1; i < tanks(helper).size(); i++) {
            int at = 2 * (i - 1);
            Fluid fluid = at < expected.length ? (Fluid) expected[at] : Fluids.EMPTY;
            int amount = at < expected.length ? (int) expected[at + 1] : 0;
            helper.assertTrue(tanks(helper).getResource(i).getFluid() == fluid && tanks(helper).getAmountAsInt(i) == amount,
                    "layer " + i + " is " + tanks(helper).getAmountAsInt(i) + " " + tanks(helper).getResource(i));
        }
    }

    private static void run(GameTestHelper helper, MachineBlockEntity foundry, int ticks) {
        for (int i = 0; i < ticks; i++) MachineTests.tick(foundry, helper.getLevel());
    }

    /** Under the spouts on its right and left. */
    private static final BlockPos TABLE = AT.east().below();
    private static final BlockPos BASIN = AT.west().below();

    /** An open one. */
    private static void spout(GameTestHelper helper, Direction side) {
        helper.setBlock(AT.relative(side), Casting.SPOUT.get().defaultBlockState().setValue(net.bentleybear.abracadabra.casting.SpoutBlock.FACING, side)
                .setValue(net.bentleybear.abracadabra.casting.SpoutBlock.OPEN, true));
    }

    private static boolean isOpen(GameTestHelper helper, Direction side) {
        return helper.getBlockState(AT.relative(side)).getValue(net.bentleybear.abracadabra.casting.SpoutBlock.OPEN);
    }

    private static ItemStack result(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, CastingEntity.class).getItem(CastingEntity.OUTPUT);
    }

    private static void tickCasting(GameTestHelper helper, BlockPos pos, int ticks) {
        var level = helper.getLevel();
        CastingEntity casting = helper.getBlockEntity(pos, CastingEntity.class);
        BlockState state = casting.getBlockState();
        for (int i = 0; i < ticks; i++) ((CastingBlock) state.getBlock()).getTicker(level, state, Casting.ENTITY.get()).tick(level, casting.getBlockPos(), state, casting);
    }

    private static net.minecraft.world.level.block.state.BlockState table(CastShape shape) {
        return Casting.TABLE.get().defaultBlockState().setValue(CastingBlock.CAST, shape);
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
            // Its name doesn't tell, but the data map does.
            Foundry.Metal tin = Foundry.metal(otherFluid("hot_tin"));
            helper.assertTrue(tin != null && tin.name().equals("tin"), "hot tin is " + tin);
            // There are no ingots of glass, and prismarine doesn't melt.
            helper.assertTrue(Foundry.metal(otherFluid("molten_glass")) == null, "melts glass");
            helper.assertTrue(Foundry.melting(new ItemStack(Items.PRISMARINE_SHARD)) == null, "melts prismarine");
            helper.assertTrue(Foundry.metal(Fluids.LAVA) == null, "lava is a metal");
            helper.succeed();
        });
        add("seared_steel_recipes", helper -> {
            var level = helper.getLevel();
            var recipes = level.getServer().getRecipeManager();
            var steel = new net.minecraft.world.item.crafting.SingleRecipeInput(item("steel_ingot"));
            var smelted = recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, steel, level).orElseThrow().value().assemble(steel);
            helper.assertTrue(smelted.is(Casting.SEARED_STEEL.get()), "steel smelts into " + smelted);
            ItemStack brick = new ItemStack(Casting.SEARED_STEEL.get());
            ItemStack bricks = new ItemStack(Casting.SEARED_STEEL_BRICKS_ITEM.get());
            ItemStack redstone = new ItemStack(Items.REDSTONE_BLOCK);
            var square = net.minecraft.world.item.crafting.CraftingInput.of(2, 2, java.util.List.of(brick, brick, brick, brick));
            var grid = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, java.util.List.of(bricks, new ItemStack(Items.BLAST_FURNACE), bricks,
                    bricks, redstone, bricks, bricks, item("casting_basin"), bricks));
            var forger = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, java.util.List.of(bricks, item("unobtainium_block"), bricks,
                    redstone, new ItemStack(Items.ANVIL), redstone, bricks, item("foundry"), bricks));
            var type = net.minecraft.world.item.crafting.RecipeType.CRAFTING;
            helper.assertTrue(recipes.getRecipeFor(type, square, level).orElseThrow().value().assemble(square).is(bricks.getItem()), "no bricks block");
            helper.assertTrue(recipes.getRecipeFor(type, grid, level).orElseThrow().value().assemble(grid).is(item("foundry").getItem()), "no Foundry");
            helper.assertTrue(recipes.getRecipeFor(type, forger, level).orElseThrow().value().assemble(forger).is(item("forger").getItem()), "no Forger");
            var basin = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, java.util.List.of(brick, ItemStack.EMPTY, brick,
                    brick, new ItemStack(Items.CAULDRON), brick, brick, brick, brick));
            helper.assertTrue(recipes.getRecipeFor(type, basin, level).orElseThrow().value().assemble(basin).is(item("casting_basin").getItem()), "no basin");
            var table = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, java.util.List.of(bricks, item("blank_cast"), bricks,
                    brick, ItemStack.EMPTY, brick, brick, ItemStack.EMPTY, brick));
            helper.assertTrue(recipes.getRecipeFor(type, table, level).orElseThrow().value().assemble(table).is(item("casting_table").getItem()), "no table");
            var bucket = net.minecraft.world.item.crafting.CraftingInput.of(3, 2, java.util.List.of(brick, ItemStack.EMPTY, brick, ItemStack.EMPTY, brick, ItemStack.EMPTY));
            helper.assertTrue(recipes.getRecipeFor(type, bucket, level).orElseThrow().value().assemble(bucket).is(Casting.SPOUT_ITEM.get()), "no spout");
            helper.succeed();
        });
        add("foundry_melts_osmium", helper -> {
            MachineBlockEntity foundry = hotFoundry(helper);
            helper.assertFalse(foundry.canPlaceItem(0, new ItemStack(Items.DIRT)), "takes dirt");
            helper.assertTrue(foundry.canPlaceItem(0, item("osmium_ingot")), "doesn't take osmium");
            // All at once, so it takes no longer than a block does, and no more lava.
            String[] items = {"osmium_nugget", "osmium_ingot", "osmium_block", "raw_osmium", "raw_osmium_block"};
            for (int slot = 0; slot < items.length; slot++) foundry.setItem(slot, item(items[slot]));
            run(helper, foundry, 239);
            helper.assertTrue(molten(helper) == 190, "too soon: " + molten(helper));
            helper.assertTrue(helper.getBlockState(AT).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT), "no fire");
            run(helper, foundry, 1);
            helper.assertTrue(foundry.isEmpty() && molten(helper) == 1810, "melted " + molten(helper));
            helper.assertTrue(foundry.shownFluid() == ModFluids.MOLTEN_OSMIUM.fluid().get(), "shows " + foundry.shownFluid());
            run(helper, foundry, 1);
            helper.assertFalse(helper.getBlockState(AT).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT), "still burning");
            helper.assertTrue(tanks(helper).getResource(1).getFluid() == ModFluids.MOLTEN_OSMIUM.fluid().get(), "made " + tanks(helper).getResource(1));
            helper.assertTrue(fluid(helper, AT) == 8000 - 120, "lava left: " + fluid(helper, AT));
            // Another metal lies on top.
            foundry.setItem(0, new ItemStack(Items.IRON_INGOT));
            run(helper, foundry, 40);
            helper.assertTrue(foundry.isEmpty() && molten(helper) == 1810, "changed the osmium: " + molten(helper));
            helper.assertTrue(tanks(helper).getResource(2).getFluid() == ModFluids.MOLTEN_IRON.fluid().get() && tanks(helper).getAmountAsInt(2) == 90, "no iron on top");
            // Without room for it an item waits, and burns no lava.
            fill(helper, AT, FluidResource.of(ModFluids.MOLTEN_IRON.fluid().get()), 6000);
            int lava = fluid(helper, AT);
            foundry.setItem(0, item("osmium_block"));
            run(helper, foundry, 300);
            helper.assertTrue(foundry.getItem(0).getCount() == 1 && fluid(helper, AT) == lava, "melted without room");
            helper.succeed();
        });
        add("foundry_melts_own_fluids", helper -> {
            // Ingot, block and molten fluid.
            Object[][] all = {{Items.IRON_INGOT, Items.IRON_BLOCK, ModFluids.MOLTEN_IRON}, {Items.GOLD_INGOT, Items.GOLD_BLOCK, ModFluids.MOLTEN_GOLD},
                    {Items.COPPER_INGOT, BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("copper_block")), ModFluids.MOLTEN_COPPER},
                    {Items.NETHERITE_INGOT, Items.NETHERITE_BLOCK, ModFluids.MOLTEN_NETHERITE}, {Items.DIAMOND, Items.DIAMOND_BLOCK, ModFluids.MOLTEN_DIAMOND},
                    {Items.EMERALD, Items.EMERALD_BLOCK, ModFluids.MOLTEN_EMERALD}, {Items.LAPIS_LAZULI, Items.LAPIS_BLOCK, ModFluids.MOLTEN_LAPIS},
                    {Items.REDSTONE, Items.REDSTONE_BLOCK, ModFluids.MOLTEN_REDSTONE}, {Items.COAL, Items.COAL_BLOCK, ModFluids.MOLTEN_COAL},
                    {Items.QUARTZ, Items.QUARTZ_BLOCK, ModFluids.MOLTEN_QUARTZ}, {Items.GLOWSTONE_DUST, Items.GLOWSTONE, ModFluids.MOLTEN_GLOWSTONE},
                    {item("ruby").getItem(), item("ruby_block").getItem(), ModFluids.MOLTEN_RUBY}, {item("sapphire").getItem(), item("sapphire_block").getItem(), ModFluids.MOLTEN_SAPPHIRE},
                    {item("osmium_ingot").getItem(), item("osmium_block").getItem(), ModFluids.MOLTEN_OSMIUM},
                    {item("steel_ingot").getItem(), item("steel_block").getItem(), ModFluids.MOLTEN_STEEL},
                    {item("uranium_ingot").getItem(), item("uranium_block").getItem(), ModFluids.MOLTEN_URANIUM}};
            helper.setBlock(TABLE, table(CastShape.INGOT));
            helper.setBlock(BASIN, Casting.BASIN.get());
            ServerPlayer player = GameTests.player(helper, 2.5, 1, 2.5);
            for (Object[] one : all) {
                Item ingot = (Item) one[0];
                Item block = (Item) one[1];
                Fluid fluid = ((ModFluids.Definition) one[2]).fluid().get();
                String name = ingot.toString();
                boolean metal = name.endsWith("_ingot");
                int single = metal ? 90 : 100;
                int inBlock = metal ? 810 : block == Items.QUARTZ_BLOCK || block == Items.GLOWSTONE ? 400 : 900;
                MachineBlockEntity foundry = hotFoundry(helper);
                foundry.setItem(0, new ItemStack(ingot));
                foundry.setItem(1, new ItemStack(block));
                run(helper, foundry, 240);
                helper.assertTrue(foundry.isEmpty() && molten(helper) == single + inBlock && tanks(helper).getResource(1).getFluid() == fluid, name + " made " + molten(helper) + " " + tanks(helper).getResource(1));
                helper.setBlock(TABLE, table(metal ? CastShape.INGOT : CastShape.GEM));
                fill(helper, TABLE, FluidResource.of(fluid), single);
                fill(helper, BASIN, FluidResource.of(fluid), inBlock);
                tickCasting(helper, TABLE, 40);
                tickCasting(helper, BASIN, 240);
                helper.assertTrue(result(helper, TABLE).is(ingot) && result(helper, BASIN).is(block), name + " cast " + result(helper, TABLE) + ", " + result(helper, BASIN));
                click(helper, player, TABLE, ItemStack.EMPTY);
                click(helper, player, BASIN, ItemStack.EMPTY);
                helper.setBlock(AT, Blocks.AIR);
            }
            // The tags other mods look for.
            for (ModFluids.Definition fluid : ModFluids.ALL) {
                if (!fluid.name().startsWith("molten_")) continue;
                helper.assertTrue(fluid.fluid().get().defaultFluidState().is(net.minecraft.tags.TagKey.create(Registries.FLUID, Identifier.fromNamespaceAndPath("c", fluid.name()))), "no tag on " + fluid.name());
                // What melts into these is from AE2 and GeOre, which usually aren't here.
                if (OTHER_MODS.contains(fluid.name()) && Foundry.metal(fluid.fluid().get()) == null) continue;
                helper.assertTrue(Foundry.metal(fluid.fluid().get()) != null, "Foundry doesn't know " + fluid.name());
                var items = Foundry.metal(fluid.fluid().get()).items();
                helper.assertFalse(items.get(Foundry.Form.INGOT).isEmpty() || items.get(Foundry.Form.BLOCK).isEmpty() && fluid != ModFluids.MOLTEN_ECHO, "nothing to cast from " + fluid.name());
            }
            // A scrap and ancient debris are both worth one scrap or one ancient debris.
            Fluid debris = ModFluids.MOLTEN_DEBRIS.fluid().get();
            for (Item one : new Item[] {Items.NETHERITE_SCRAP, Items.ANCIENT_DEBRIS}) {
                var melting = Foundry.melting(new ItemStack(one));
                helper.assertTrue(melting != null && melting.amount() == 100 && melting.metal() == Foundry.metal(debris), one + " melts into " + melting);
            }
            var dust = Foundry.melting(item("netherite_dust"));
            helper.assertTrue(dust != null && dust.amount() == 90 && dust.metal() == Foundry.metal(ModFluids.MOLTEN_NETHERITE.fluid().get()), "netherite dust melts into " + dust);
            helper.setBlock(TABLE, table(CastShape.SCRAP));
            fill(helper, TABLE, FluidResource.of(debris), 100);
            fill(helper, BASIN, FluidResource.of(debris), 100);
            tickCasting(helper, TABLE, 40);
            tickCasting(helper, BASIN, 240);
            helper.assertTrue(result(helper, TABLE).is(Items.NETHERITE_SCRAP) && result(helper, BASIN).is(Items.ANCIENT_DEBRIS), "debris cast " + result(helper, TABLE) + ", " + result(helper, BASIN));
            helper.succeed();
        });
        // Only does something with GeOre in run/mods.
        add("geore_shards_make_budding_blocks", helper -> {
            if (!net.neoforged.fml.ModList.get().isLoaded("geore")) {
                helper.succeed();
                return;
            }
            helper.setBlock(BASIN, Casting.BASIN.get());
            helper.setBlock(TABLE, table(CastShape.BLANK));
            ServerPlayer player = GameTests.player(helper, 2.5, 1, 2.5);
            for (String name : List.of("topaz", "monazite", "uraninite", "tungsten")) {
                Item shard = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("geore", name + "_shard"));
                Item block = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("geore", name + "_block"));
                MachineBlockEntity foundry = hotFoundry(helper);
                foundry.setItem(0, new ItemStack(shard));
                foundry.setItem(1, new ItemStack(block));
                run(helper, foundry, 240);
                Fluid fluid = tanks(helper).getResource(1).getFluid();
                helper.assertTrue(foundry.isEmpty() && molten(helper) == 500 && fluid == BuiltInRegistries.FLUID.getValue(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "molten_" + name)), name + " made " + molten(helper));
                fill(helper, TABLE, FluidResource.of(fluid), 100);
                tickCasting(helper, TABLE, 40);
                helper.assertTrue(result(helper, TABLE).is(shard), name + " cast " + result(helper, TABLE));
                click(helper, player, TABLE, ItemStack.EMPTY);
                click(helper, player, BASIN, name.equals("tungsten") ? new ItemStack(Items.SAND) : item("sand_1x"));
                fill(helper, BASIN, FluidResource.of(fluid), 900);
                tickCasting(helper, BASIN, 240);
                helper.assertTrue(result(helper, BASIN).is(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("geore", "budding_" + name))), name + " made " + result(helper, BASIN));
                click(helper, player, BASIN, ItemStack.EMPTY);
                helper.setBlock(AT, Blocks.AIR);
            }
            helper.succeed();
        });
        // GeOre and AE2 aren't here, so their recipes don't load. This reads them with something else as the result.
        add("casting_recipes_for_other_mods", helper -> {
            var level = helper.getLevel();
            var ops = level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
            int found = 0;
            for (var entry : level.getServer().getResourceManager().listResources("recipe/compat", id -> id.getPath().contains("/casting/")).entrySet()) {
                String name = entry.getKey().getPath();
                try (var reader = entry.getValue().openAsReader()) {
                    var json = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                    json.getAsJsonObject("result").addProperty("id", "minecraft:stone");
                    if (json.get("ingredient").getAsString().startsWith("ae2:")) json.addProperty("ingredient", "minecraft:stone");
                    var recipe = net.bentleybear.abracadabra.casting.CastingRecipe.CODEC.codec().parse(ops, json).getOrThrow();
                    String metal = json.get("metal").getAsString();
                    helper.assertTrue(!recipe.fluids().isEmpty() || OTHER_MODS.contains("molten_" + metal), "nothing to pour for " + name);
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
                found++;
            }
            helper.assertTrue(found == 32, "found " + found);
            helper.succeed();
        });
        add("foundry_pours_the_bottom_metal", helper -> {
            MachineBlockEntity foundry = foundry(helper);
            Fluid iron = otherFluid("molten_iron");
            Fluid osmium = otherFluid("molten_osmium");
            Fluid vibranium = ModFluids.MOLTEN_VIBRANIUM.fluid().get();
            fill(helper, AT, FluidResource.of(iron), 1000);
            fill(helper, AT, FluidResource.of(osmium), 1000);
            fill(helper, AT, FluidResource.of(vibranium), 5000);
            layers(helper, iron, 1000, osmium, 1000, vibranium, 5000);
            // They share the room.
            try (var transaction = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
                helper.assertTrue(tanks(helper).insert(FluidResource.of(iron), 5000, transaction) == 1000, "holds more than eight buckets");
            }
            // The way a click on the screen does it. The others move up.
            ServerPlayer player = GameTests.player(helper, 2.5, 1, 2.5);
            var menu = foundry.createMenu(1, player.getInventory(), player);
            helper.assertTrue(menu.clickMenuButton(player, net.bentleybear.abracadabra.machine.MachineMenu.toBottomId(vibranium)), "click refused");
            layers(helper, vibranium, 5000, iron, 1000, osmium, 1000);
            menu.clickMenuButton(player, net.bentleybear.abracadabra.machine.MachineMenu.toBottomId(osmium));
            layers(helper, osmium, 1000, vibranium, 5000, iron, 1000);
            // A metal that isn't in there changes nothing.
            menu.clickMenuButton(player, net.bentleybear.abracadabra.machine.MachineMenu.toBottomId(Fluids.LAVA));
            layers(helper, osmium, 1000, vibranium, 5000, iron, 1000);
            spout(helper, Direction.EAST);
            // What has begun is finished with the same metal, and the next cast is of the one at the bottom.
            helper.setBlock(TABLE, table(CastShape.INGOT));
            run(helper, foundry, 4);
            menu.clickMenuButton(player, net.bentleybear.abracadabra.machine.MachineMenu.toBottomId(iron));
            run(helper, foundry, 20);
            layers(helper, iron, 1000, osmium, 910, vibranium, 5000);
            tickCasting(helper, TABLE, 40);
            helper.assertTrue(result(helper, TABLE).is(item("osmium_ingot").getItem()), "made " + result(helper, TABLE));
            click(helper, player, TABLE, ItemStack.EMPTY);
            spout(helper, Direction.EAST);
            run(helper, foundry, 20);
            layers(helper, iron, 910, osmium, 910, vibranium, 5000);
            // A bucket gets the one at the bottom too, here vibranium and not the rest of the iron.
            helper.assertTrue(clickTank(helper, foundry, true, Items.BUCKET).is(Items.BUCKET), "filled with too little iron");
            run(helper, foundry, 5);
            layers(helper, iron, 910, osmium, 910, vibranium, 5000);
            menu.clickMenuButton(player, net.bentleybear.abracadabra.machine.MachineMenu.toBottomId(vibranium));
            helper.assertTrue(clickTank(helper, foundry, true, Items.BUCKET).is(ModFluids.MOLTEN_VIBRANIUM.bucket().get()), "bucket not filled");
            layers(helper, vibranium, 4000, iron, 910, osmium, 910);
            // When one runs out the rest sinks, also after a reload.
            try (var transaction = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
                tanks(helper).extract(FluidResource.of(vibranium), 4000, transaction);
                transaction.commit();
            }
            var level = helper.getLevel();
            var copy = (MachineBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(foundry.getBlockPos(), foundry.getBlockState(),
                    foundry.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
            level.setBlockEntity(copy);
            run(helper, copy, 1);
            layers(helper, iron, 910, osmium, 910);
            helper.succeed();
        });
        add("foundry_needs_heat", helper -> {
            MachineBlockEntity foundry = foundry(helper);
            for (int i = 0; i < 4; i++) foundry.setItem(i, new ItemStack(Items.IRON_INGOT));
            run(helper, foundry, 100);
            helper.assertTrue(molten(helper) == 0, "melted without lava");
            fill(helper, AT, FluidResource.of(Fluids.WATER), 1000);
            helper.assertTrue(fluid(helper, AT) == 0, "took water");
            fill(helper, AT, FluidResource.of(ModFluids.SOUL_LAVA.fluid().get()), 100);
            // Four times as fast, and each millibucket lasts eight ticks.
            run(helper, foundry, 10);
            helper.assertTrue(molten(helper) == 4 * 90 && fluid(helper, AT) == 98, "melted " + molten(helper) + ", soul lava left " + fluid(helper, AT));
            // Pipes get the metal and not the fuel.
            try (var transaction = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
                helper.assertTrue(tanks(helper).extract(FluidResource.of(ModFluids.SOUL_LAVA.fluid().get()), 50, transaction) == 0, "took fuel out");
                helper.assertTrue(tanks(helper).extract(FluidResource.of(ModFluids.MOLTEN_IRON.fluid().get()), 50, transaction) == 50, "no metal out");
            }
            // Each slot takes one item, also from a hopper, a pipe or a player.
            foundry.setItem(0, new ItemStack(Items.IRON_INGOT));
            helper.assertFalse(foundry.canPlaceItemThroughFace(0, new ItemStack(Items.IRON_INGOT), Direction.UP), "two in one slot");
            helper.assertTrue(foundry.canPlaceItemThroughFace(1, new ItemStack(Items.IRON_INGOT), Direction.UP), "not in the empty slot");
            var items = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, helper.absolutePos(AT), Direction.UP);
            try (var transaction = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
                int in = items.insert(net.neoforged.neoforge.transfer.item.ItemResource.of(Items.IRON_INGOT), 64, transaction);
                helper.assertTrue(in == 11, "a pipe put in " + in);
            }
            ServerPlayer player = GameTests.player(helper, 2.5, 1, 2.5);
            var menu = foundry.createMenu(1, player.getInventory(), player);
            player.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT, 64));
            int from = 0;
            while (menu.getSlot(from).container != player.getInventory() || menu.getSlot(from).getContainerSlot() != 9) from++;
            menu.clicked(from, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
            helper.assertTrue(player.getInventory().getItem(9).getCount() == 53, "left " + player.getInventory().getItem(9));
            for (int i = 0; i < 12; i++) helper.assertTrue(foundry.getItem(i).getCount() == 1, "slot " + i + " has " + foundry.getItem(i));
            helper.succeed();
        });
        add("foundry_needs_soul_lava", helper -> {
            MachineBlockEntity foundry = hotFoundry(helper);
            String[] items = {"allthemodium_ingot", "vibranium_ingot", "unobtainium_ingot", "unobtainium_vibranium_alloy_ingot"};
            for (int i = 0; i < items.length; i++) foundry.setItem(i, item(items[i]));
            run(helper, foundry, 100);
            helper.assertTrue(molten(helper) == 0 && fluid(helper, AT) == 8000, "lava melted " + molten(helper) + ", left " + fluid(helper, AT));
            // Lava still melts the rest next to them.
            foundry.setItem(4, item("steel_ingot"));
            run(helper, foundry, 40);
            helper.assertTrue(molten(helper) == 90 && foundry.getItem(4).isEmpty() && !foundry.getItem(0).isEmpty(), "melted " + molten(helper));
            // An empty bucket takes the lava out, to make room for soul lava.
            helper.setBlock(AT, Blocks.AIR);
            MachineBlockEntity other = foundry(helper);
            fill(helper, AT, FluidResource.of(Fluids.LAVA), 1000);
            helper.assertTrue(clickTank(helper, other, false, Items.BUCKET).is(Items.LAVA_BUCKET) && fluid(helper, AT) == 0, "lava stays in");
            fill(helper, AT, FluidResource.of(ModFluids.SOUL_LAVA.fluid().get()), 1000);
            for (int i = 0; i < items.length; i++) other.setItem(i, item(items[i]));
            run(helper, other, 10);
            for (int i = 0; i < items.length; i++) helper.assertTrue(other.getItem(i).isEmpty(), "soul lava doesn't melt " + items[i]);
            helper.succeed();
        });
        add("foundry_pours_from_its_spout", helper -> {
            MachineBlockEntity foundry = foundry(helper);
            fill(helper, AT, FluidResource.of(otherFluid("molten_iron")), 1000);
            // Without a spout nothing pours.
            for (BlockPos pos : new BlockPos[] {TABLE, AT.below(), AT.north().below()}) helper.setBlock(pos, table(CastShape.INGOT));
            run(helper, foundry, 20);
            helper.assertTrue(molten(helper) == 1000, "poured without a spout");
            // The way a player puts one on: on the right, but not on the front.
            ServerPlayer builder = GameTests.player(helper, 2.5, 1, 2.5);
            ItemStack spouts = new ItemStack(Casting.SPOUT_ITEM.get(), 8);
            builder.setItemInHand(InteractionHand.MAIN_HAND, spouts);
            BlockPos at = helper.absolutePos(AT);
            for (Direction side : Direction.values()) {
                helper.assertTrue(net.bentleybear.abracadabra.casting.SpoutBlock.fitsOn(helper.getBlockState(AT), side) == (side.getAxis() == Direction.Axis.X), "wrong about a spout on " + side);
            }
            builder.gameMode.useItemOn(builder, helper.getLevel(), spouts, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).relative(Direction.EAST, 0.5), Direction.EAST, at, false));
            helper.assertTrue(helper.getBlockState(AT.east()).is(Casting.SPOUT.get()), "no spout on the right");
            run(helper, foundry, 20);
            helper.assertTrue(molten(helper) == 1000 && !isOpen(helper, Direction.EAST), "poured before a click");
            // A click opens it for one cast.
            click(helper, builder, AT.east(), ItemStack.EMPTY);
            run(helper, foundry, 20);
            helper.assertTrue(molten(helper) == 910 && fluid(helper, TABLE) == 90, "table has " + fluid(helper, TABLE));
            tickCasting(helper, TABLE, 40);
            helper.assertTrue(result(helper, TABLE).is(Items.IRON_INGOT), "made " + result(helper, TABLE));
            run(helper, foundry, 20);
            helper.assertTrue(molten(helper) == 910 && !isOpen(helper, Direction.EAST), "poured over the ingot, or didn't close");
            ServerPlayer player = GameTests.player(helper, 2.5, 1, 2.5);
            click(helper, player, TABLE, ItemStack.EMPTY);
            helper.assertTrue(result(helper, TABLE).isEmpty() && player.getInventory().contains(new ItemStack(Items.IRON_INGOT)), "not taken");
            run(helper, foundry, 20);
            helper.assertTrue(molten(helper) == 910, "poured a second one without a click");
            // A second click stops it halfway, and a third goes on.
            helper.setBlock(TABLE, Casting.BASIN.get());
            click(helper, builder, AT.east(), ItemStack.EMPTY);
            run(helper, foundry, 10);
            click(helper, builder, AT.east(), ItemStack.EMPTY);
            run(helper, foundry, 10);
            helper.assertTrue(molten(helper) == 810 && fluid(helper, TABLE) == 100, "didn't stop: " + fluid(helper, TABLE));
            click(helper, builder, AT.east(), ItemStack.EMPTY);
            run(helper, foundry, 100);
            helper.assertTrue(molten(helper) == 100, "left " + molten(helper));
            tickCasting(helper, TABLE, 240);
            helper.assertTrue(result(helper, TABLE).is(Items.IRON_BLOCK), "made " + result(helper, TABLE));
            // Both sides at once.
            spout(helper, Direction.EAST);
            spout(helper, Direction.WEST);
            helper.setBlock(TABLE, Blocks.AIR);
            helper.setBlock(TABLE, table(CastShape.INGOT));
            helper.setBlock(BASIN, table(CastShape.INGOT));
            fill(helper, AT, FluidResource.of(otherFluid("molten_iron")), 900);
            run(helper, foundry, 9);
            helper.assertTrue(fluid(helper, TABLE) == 90 && fluid(helper, BASIN) == 90 && molten(helper) == 820, "sides have " + fluid(helper, TABLE) + ", " + fluid(helper, BASIN));
            run(helper, foundry, 1);
            helper.assertFalse(isOpen(helper, Direction.EAST) || isOpen(helper, Direction.WEST), "didn't close");
            // With redstone it goes on by itself.
            helper.setBlock(TABLE, Blocks.AIR);
            helper.setBlock(TABLE, table(CastShape.INGOT));
            run(helper, foundry, 5);
            helper.assertTrue(fluid(helper, TABLE) == 0, "poured by itself");
            helper.setBlock(AT.east().above(), Blocks.REDSTONE_BLOCK);
            for (int cast = 0; cast < 2; cast++) {
                run(helper, foundry, 10);
                helper.assertTrue(fluid(helper, TABLE) == 90, "redstone doesn't pour");
                tickCasting(helper, TABLE, 40);
                click(helper, player, TABLE, ItemStack.EMPTY);
            }
            helper.assertFalse(isOpen(helper, Direction.EAST), "redstone left it open");
            // They fall off with the Foundry.
            helper.setBlock(AT, Blocks.AIR);
            helper.assertTrue(helper.getBlockState(AT.east()).isAir() && helper.getBlockState(AT.west()).isAir(), "spouts hang in the air");
            helper.succeed();
        });
        add("casting_table_has_casts", helper -> {
            ServerPlayer player = GameTests.player(helper, 2.5, 1, 2.5);
            helper.setBlock(TABLE, Casting.TABLE.get());
            FluidResource iron = FluidResource.of(otherFluid("molten_iron"));
            FluidResource diamond = FluidResource.of(ModFluids.MOLTEN_DIAMOND.fluid().get());
            // A new one is blank, and makes what suits the metal.
            Object[][] whole = {{iron.getFluid(), Items.IRON_INGOT, 90}, {diamond.getFluid(), Items.DIAMOND, 100}, {ModFluids.MOLTEN_AMETHYST.fluid().get(), Items.AMETHYST_SHARD, 100},
                    {ModFluids.MOLTEN_ECHO.fluid().get(), Items.ECHO_SHARD, 100}, {ModFluids.MOLTEN_DEBRIS.fluid().get(), Items.NETHERITE_SCRAP, 100}};
            for (Object[] one : whole) {
                fill(helper, TABLE, FluidResource.of((Fluid) one[0]), 1000);
                helper.assertTrue(fluid(helper, TABLE) == (int) one[2], "a blank one holds " + fluid(helper, TABLE));
                tickCasting(helper, TABLE, 40);
                helper.assertTrue(result(helper, TABLE).is((Item) one[1]), "a blank one made " + result(helper, TABLE));
                click(helper, player, TABLE, ItemStack.EMPTY);
                helper.assertTrue(helper.getBlockState(TABLE) == table(CastShape.BLANK), "not blank any more");
            }
            // The cast, and what it makes of iron and of diamond with how much that takes.
            Object[][] all = {{CastShape.INGOT, Items.IRON_INGOT, 90, null, 0}, {CastShape.PLATE, item("iron_plate").getItem(), 90, item("diamond_plate").getItem(), 100},
                    {CastShape.NUGGET, Items.IRON_NUGGET, 10, null, 0}, {CastShape.ROD, item("iron_rod").getItem(), 45, item("diamond_rod").getItem(), 50},
                    {CastShape.GEAR, item("iron_gear").getItem(), 360, item("diamond_gear").getItem(), 400},
                    {CastShape.GEM, null, 0, Items.DIAMOND, 100}};
            for (Object[] one : all) {
                click(helper, player, TABLE, ItemStack.EMPTY);
                helper.assertTrue(helper.getBlockState(TABLE) == table((CastShape) one[0]), "not " + one[0] + ": " + helper.getBlockState(TABLE));
                for (int i = 1; i < 5; i += 2) {
                    fill(helper, TABLE, i == 1 ? iron : diamond, 1000);
                    helper.assertTrue(fluid(helper, TABLE) == (int) one[i + 1], one[0] + " holds " + fluid(helper, TABLE));
                    if (one[i] == null) continue;
                    // It can't change now.
                    click(helper, player, TABLE, ItemStack.EMPTY);
                    helper.assertTrue(helper.getBlockState(TABLE) == table((CastShape) one[0]), "changed while full");
                    tickCasting(helper, TABLE, one[0] == CastShape.GEAR ? 120 : 40);
                    helper.assertTrue(result(helper, TABLE).is((Item) one[i]) && fluid(helper, TABLE) == 0, "made " + result(helper, TABLE));
                    fill(helper, TABLE, iron, 1000);
                    helper.assertTrue(fluid(helper, TABLE) == 0, "poured over the result");
                    click(helper, player, TABLE, ItemStack.EMPTY);
                }
            }
            // These are for one thing each, which the gem cast is not for.
            Object[][] single = {{CastShape.AMETHYST, Items.AMETHYST_SHARD, ModFluids.MOLTEN_AMETHYST}, {CastShape.ECHO, Items.ECHO_SHARD, ModFluids.MOLTEN_ECHO},
                    {CastShape.SCRAP, Items.NETHERITE_SCRAP, ModFluids.MOLTEN_DEBRIS}};
            for (Object[] one : single) {
                fill(helper, TABLE, FluidResource.of(((ModFluids.Definition) one[2]).fluid().get()), 1000);
                helper.assertTrue(fluid(helper, TABLE) == 0, "wrong cast for " + one[1]);
                click(helper, player, TABLE, ItemStack.EMPTY);
                fill(helper, TABLE, iron, 1000);
                fill(helper, TABLE, diamond, 1000);
                helper.assertTrue(fluid(helper, TABLE) == 0 && helper.getBlockState(TABLE) == table((CastShape) one[0]), "not " + one[0]);
                var melting = Foundry.melting(new ItemStack((Item) one[1]));
                helper.assertTrue(melting != null && melting.amount() == 100, "melts " + melting);
                fill(helper, TABLE, FluidResource.of(((ModFluids.Definition) one[2]).fluid().get()), 1000);
                helper.assertTrue(fluid(helper, TABLE) == 100, one[0] + " holds " + fluid(helper, TABLE));
                tickCasting(helper, TABLE, 40);
                helper.assertTrue(result(helper, TABLE).is((Item) one[1]), "made " + result(helper, TABLE));
                click(helper, player, TABLE, ItemStack.EMPTY);
            }
            helper.assertTrue(Foundry.melting(new ItemStack(Items.AMETHYST_BLOCK)).amount() == 400, "amethyst block");
            click(helper, player, TABLE, ItemStack.EMPTY);
            helper.assertTrue(helper.getBlockState(TABLE) == table(CastShape.BLANK), "doesn't start again");
            helper.assertTrue(Foundry.melting(item("iron_plate")) == null && Foundry.melting(item("iron_rod")) == null && Foundry.melting(item("iron_gear")) == null, "melts plates, rods or gears");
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
            helper.assertTrue(clickTank(helper, foundry, true, Items.LAVA_BUCKET).is(Items.LAVA_BUCKET), "lava in the metal tank");
            helper.assertTrue(clickTank(helper, foundry, false, Items.WATER_BUCKET).is(Items.WATER_BUCKET), "water in the lava tank");
            helper.assertTrue(clickTank(helper, foundry, false, Items.LAVA_BUCKET).is(Items.BUCKET), "bucket not emptied");
            foundry.setItem(0, item("steel_block"));
            run(helper, foundry, 240);
            foundry.setItem(0, item("steel_block"));
            run(helper, foundry, 60);
            helper.assertTrue(fluid(helper, AT) == 850, "lava: " + fluid(helper, AT));
            // Halfway the second block, across a reload.
            var level = helper.getLevel();
            var copy = (MachineBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(foundry.getBlockPos(), foundry.getBlockState(),
                    foundry.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
            level.setBlockEntity(copy);
            run(helper, copy, 181);
            helper.assertTrue(copy.getItem(0).isEmpty(), "lost progress");
            helper.assertTrue(clickTank(helper, copy, true, Items.BUCKET).is(ModFluids.MOLTEN_STEEL.bucket().get()) && molten(helper) == 620, "tank " + molten(helper));
            helper.assertTrue(clickTank(helper, copy, true, ModFluids.MOLTEN_STEEL.bucket().get()).is(Items.BUCKET) && molten(helper) == 1620, "not put back: " + molten(helper));
            helper.succeed();
        });
        add("foundry_clears_the_metal_at_the_bottom", helper -> {
            MachineBlockEntity foundry = foundry(helper);
            Fluid iron = ModFluids.MOLTEN_IRON.fluid().get();
            Fluid steel = ModFluids.MOLTEN_STEEL.fluid().get();
            fill(helper, AT, FluidResource.of(iron), 1000);
            fill(helper, AT, FluidResource.of(steel), 2000);
            fill(helper, AT, FluidResource.of(Fluids.LAVA), 500);
            ServerPlayer player = GameTests.player(helper, 2.5, 1, 2.5);
            var menu = foundry.createMenu(1, player.getInventory(), player);
            menu.clickMenuButton(player, net.bentleybear.abracadabra.machine.MachineMenu.clearTankId(true));
            run(helper, foundry, 1);
            layers(helper, steel, 2000);
            helper.assertTrue(fluid(helper, AT) == 500, "lava went too");
            menu.clickMenuButton(player, net.bentleybear.abracadabra.machine.MachineMenu.clearTankId(false));
            helper.assertTrue(fluid(helper, AT) == 0 && molten(helper) == 2000, "lava left " + fluid(helper, AT));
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
