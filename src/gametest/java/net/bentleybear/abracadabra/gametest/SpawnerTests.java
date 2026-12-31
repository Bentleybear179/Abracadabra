package net.bentleybear.abracadabra.gametest;

import static net.bentleybear.abracadabra.gametest.GameTests.add;
import static net.bentleybear.abracadabra.gametest.GameTests.player;

import java.util.List;

import net.bentleybear.abracadabra.spawner.ArcaneSpawnerBlock;
import net.bentleybear.abracadabra.spawner.ArcaneSpawnerEntity;
import net.bentleybear.abracadabra.spawner.SpawnerModifier;
import net.bentleybear.abracadabra.spawner.Spawners;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Tests for the Arcane Spawner. */
final class SpawnerTests {

    private static final BlockPos AT = new BlockPos(5, 2, 5);

    private SpawnerTests() {
    }

    private static ArcaneSpawnerEntity spawner(GameTestHelper helper, EntityType<?> mob) {
        helper.setBlock(AT, Spawners.BLOCK.get());
        ArcaneSpawnerEntity spawner = helper.getBlockEntity(AT, ArcaneSpawnerEntity.class);
        if (mob != null) spawner.setEntityId(mob, helper.getLevel().getRandom());
        return spawner;
    }

    private static ServerPlayer survivor(GameTestHelper helper) {
        ServerPlayer player = player(helper, 2.5, 1, 2.5);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    /** Clicks as the game does, with what is in hand. */
    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, boolean sneaking, int times) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(sneaking);
        BlockPos at = helper.absolutePos(AT);
        for (int i = 0; i < times; i++) {
            player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        }
    }

    private static CompoundTag saved(GameTestHelper helper) {
        return helper.getBlockEntity(AT, ArcaneSpawnerEntity.class).saveCustomOnly(helper.getLevel().registryAccess());
    }

    private static CompoundTag tag(String text) {
        try {
            return net.minecraft.nbt.TagParser.parseCompoundFully(text);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private static String mob(CompoundTag saved) {
        return saved.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").getStringOr("id", "");
    }

    private static List<ItemStack> drops(GameTestHelper helper, ItemStack tool) {
        BlockPos at = helper.absolutePos(AT);
        return Block.getDrops(helper.getLevel().getBlockState(at), helper.getLevel(), at, helper.getLevel().getBlockEntity(at), null, tool);
    }

    private static void tick(GameTestHelper helper, int times) {
        BlockPos at = helper.absolutePos(AT);
        for (int i = 0; i < times; i++) {
            var state = helper.getLevel().getBlockState(at);
            state.getTicker(helper.getLevel(), Spawners.ENTITY.get()).tick(helper.getLevel(), at, state, helper.getBlockEntity(AT, ArcaneSpawnerEntity.class));
        }
    }

    private static List<Mob> mobs(GameTestHelper helper, Class<? extends Mob> type) {
        return helper.getLevel().getEntitiesOfClass(Mob.class, new AABB(helper.absolutePos(AT)).inflate(20), mob -> type.isInstance(mob) && mob.isAlive());
    }

    static void register() {
        add("silk_touch_takes_a_vanilla_spawner", helper -> {
            helper.setBlock(AT, Blocks.SPAWNER);
            helper.getBlockEntity(AT, SpawnerBlockEntity.class).setEntityId(EntityTypes.BLAZE, helper.getLevel().getRandom());
            helper.assertTrue(drops(helper, new ItemStack(Items.DIAMOND_PICKAXE)).isEmpty(), "drops without Silk Touch");
            ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
            silk.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
            List<ItemStack> drops = drops(helper, silk);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(Spawners.ITEM.get()), "drops " + drops);
            // A survival player places it, and it is still a blaze one.
            helper.setBlock(AT, Blocks.AIR);
            helper.setBlock(AT.below(), Blocks.STONE);
            ServerPlayer player = survivor(helper);
            player.setItemInHand(InteractionHand.MAIN_HAND, drops.getFirst());
            BlockPos below = helper.absolutePos(AT.below());
            player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(below), Direction.UP, below, false));
            helper.assertTrue(mob(saved(helper)).equals("minecraft:blaze"), "holds " + saved(helper));
            helper.succeed();
        });
        add("vanilla_spawner_becomes_ours_when_changed", helper -> {
            helper.setBlock(AT, Blocks.SPAWNER);
            SpawnerBlockEntity vanilla = helper.getBlockEntity(AT, SpawnerBlockEntity.class);
            net.minecraft.world.item.component.TypedEntityData.of(vanilla.getType(), tag("{Delay:300,SpawnCount:6,MinSpawnDelay:100,MaxSpawnDelay:100,SpawnData:{entity:{id:\"minecraft:blaze\"}},SpawnPotentials:[{weight:1,data:{entity:{id:\"minecraft:husk\"}}}]}")).loadInto(vanilla, helper.getLevel().registryAccess());
            ServerPlayer player = survivor(helper);
            // None of these change it: nothing to take back, a clock that does nothing, and another item.
            click(helper, player, new ItemStack(Items.GHAST_TEAR), true, 1);
            click(helper, player, new ItemStack(Items.CLOCK), false, 1);
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "took the clock");
            click(helper, player, new ItemStack(Items.STICK), false, 1);
            helper.assertBlockPresent(Blocks.SPAWNER, AT);
            click(helper, player, new ItemStack(Items.FERMENTED_SPIDER_EYE, 3), false, 1);
            helper.assertBlockPresent(Spawners.BLOCK.get(), AT);
            CompoundTag saved = saved(helper);
            helper.assertTrue(mob(saved).equals("minecraft:blaze") && saved.getListOrEmpty("SpawnPotentials").size() == 1 && saved.getIntOr("MinSpawnDelay", 0) == 100, "holds " + saved);
            helper.assertTrue(helper.getBlockEntity(AT, ArcaneSpawnerEntity.class).number(SpawnerModifier.SPAWN_COUNT) == 7 && player.getMainHandItem().getCount() == 2, "count " + saved);
            helper.succeed();
        });
        add("spawn_egg_makes_a_vanilla_spawner_ours", helper -> {
            helper.setBlock(AT, Blocks.SPAWNER);
            SpawnerBlockEntity vanilla = helper.getBlockEntity(AT, SpawnerBlockEntity.class);
            net.minecraft.world.item.component.TypedEntityData.of(vanilla.getType(), tag("{SpawnCount:6,SpawnData:{entity:{id:\"minecraft:blaze\"}},SpawnPotentials:[{weight:1,data:{entity:{id:\"minecraft:husk\"}}}]}")).loadInto(vanilla, helper.getLevel().registryAccess());
            ItemStack egg = new ItemStack(Items.PIG_SPAWN_EGG, 2);
            click(helper, survivor(helper), egg, false, 1);
            helper.assertBlockPresent(Spawners.BLOCK.get(), AT);
            CompoundTag saved = saved(helper);
            helper.assertTrue(mob(saved).equals("minecraft:pig") && saved.getListOrEmpty("SpawnPotentials").isEmpty() && saved.getIntOr("SpawnCount", 0) == 6 && egg.getCount() == 1, "holds " + saved);
            helper.assertTrue(mobs(helper, net.minecraft.world.entity.animal.pig.Pig.class).isEmpty(), "spawned a pig too");
            helper.succeed();
        });
        add("creaking_heart_gives_the_best_levels", helper -> {
            ArcaneSpawnerEntity spawner = spawner(helper, EntityTypes.PIG);
            ServerPlayer player = survivor(helper);
            click(helper, player, new ItemStack(Items.FERMENTED_SPIDER_EYE, 2), false, 2);
            click(helper, player, new ItemStack(Items.CREAKING_HEART), false, 1);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "heart not used");
            int[] best = {20, 20, 16, 32, 48, 16, 10};
            for (int i = 0; i < best.length; i++) helper.assertTrue(spawner.number(SpawnerModifier.values()[i]) == best[i], SpawnerModifier.values()[i] + " is " + spawner.number(SpawnerModifier.values()[i]));
            // Nothing is wasted on it now.
            for (var useless : List.of(Items.SUGAR, Items.CLOCK, Items.ECHO_SHARD, Items.CREAKING_HEART)) {
                click(helper, player, new ItemStack(useless), false, 1);
                helper.assertTrue(player.getMainHandItem().getCount() == 1, "used " + useless);
            }
            // Its mobs have the least health and echo, and no switch is on by itself.
            helper.setBlock(AT.below(), Blocks.GRASS_BLOCK);
            click(helper, player, new ItemStack(Items.CONDUIT), false, 1);
            var pigs = net.minecraft.world.entity.animal.pig.Pig.class;
            for (int i = 0; i < 100 && mobs(helper, pigs).isEmpty(); i++) tick(helper, 1);
            var spawned = mobs(helper, pigs);
            helper.assertFalse(spawned.isEmpty(), "nothing spawned");
            for (Mob pig : spawned) helper.assertTrue(pig.getMaxHealth() < 1.1 && pig.getPersistentData().getIntOr("abracadabra:echoing", 0) == 3 && !pig.isNoAi() && !pig.isSilent(), "pig with " + pig.getMaxHealth());
            spawned.forEach(Entity::discard);
            // The levels from before come back with the heart.
            player.getInventory().clearContent();
            click(helper, player, new ItemStack(Items.CREAKING_HEART), true, 1);
            helper.assertTrue(player.getInventory().countItem(Items.CREAKING_HEART) == 2, "no heart back");
            helper.assertTrue(spawner.number(SpawnerModifier.SPAWN_COUNT) == 6 && spawner.number(SpawnerModifier.MAX_DELAY) == 800 && spawner.number(SpawnerModifier.ECHOING) == 0, "stays changed");
            helper.succeed();
        });
        add("spawner_steps_forth_and_back", helper -> {
            ArcaneSpawnerEntity spawner = spawner(helper, EntityTypes.ZOMBIE);
            ServerPlayer player = survivor(helper);
            int[] ends = {20, 20, 16, 32, 48, 16, 10};
            int[] starts = {200, 800, 4, 6, 16, 4, 100};
            for (SpawnerModifier modifier : SpawnerModifier.values()) {
                if (modifier == SpawnerModifier.MAX_LEVEL) continue;
                click(helper, player, new ItemStack(modifier.item, 64), false, modifier.maxSteps + 2);
                helper.assertTrue(player.getMainHandItem().getCount() == 64 - modifier.maxSteps && spawner.steps(modifier) == modifier.maxSteps, modifier + " used " + player.getMainHandItem());
                if (!modifier.isSwitch()) helper.assertTrue(spawner.number(modifier) == (modifier == SpawnerModifier.ECHOING ? 3 : ends[modifier.ordinal()]), modifier + " is " + spawner.number(modifier));
            }
            // What vanilla saves stays as it was, below the changes.
            helper.assertTrue(saved(helper).getIntOr("SpawnCount", 0) == 4 && saved(helper).getIntOr("MaxSpawnDelay", 0) == 800, "saved " + saved(helper));
            // It keeps them when it is moved, with any pickaxe.
            CompoundTag before = saved(helper);
            ItemStack item = drops(helper, new ItemStack(Items.WOODEN_PICKAXE)).getFirst();
            helper.setBlock(AT, Blocks.AIR);
            spawner = spawner(helper, null);
            item.get(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA).loadInto(spawner, helper.getLevel().registryAccess());
            CompoundTag after = saved(helper);
            before.remove("Delay");
            after.remove("Delay");
            helper.assertTrue(after.equals(before) && spawner.number(SpawnerModifier.SPAWN_COUNT) == 16, "became " + after);
            for (SpawnerModifier modifier : SpawnerModifier.values()) {
                if (modifier == SpawnerModifier.MAX_LEVEL) continue;
                player.getInventory().clearContent();
                click(helper, player, new ItemStack(modifier.item), true, modifier.maxSteps + 2);
                helper.assertTrue(player.getInventory().countItem(modifier.item) == 1 + modifier.maxSteps && !spawner.has(modifier), modifier + " gave " + player.getInventory().countItem(modifier.item));
                if (!modifier.isSwitch()) helper.assertTrue(spawner.number(modifier) == (modifier == SpawnerModifier.ECHOING ? 0 : starts[modifier.ordinal()]), modifier + " is back at " + spawner.number(modifier));
            }
            helper.succeed();
        });
        add("spawner_returns_the_item_it_took", helper -> {
            ArcaneSpawnerEntity spawner = spawner(helper, EntityTypes.PIG);
            ServerPlayer player = survivor(helper);
            click(helper, player, new ItemStack(Items.NETHER_STAR), false, 1);
            helper.assertTrue(spawner.has(SpawnerModifier.IGNORE_CONDITIONS) && player.getMainHandItem().isEmpty(), "no star");
            // It knows after it is moved, and a conduit doesn't become a star or the other way round.
            ItemStack item = drops(helper, new ItemStack(Items.WOODEN_PICKAXE)).getFirst();
            helper.setBlock(AT, Blocks.AIR);
            spawner = spawner(helper, null);
            item.get(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA).loadInto(spawner, helper.getLevel().registryAccess());
            click(helper, player, new ItemStack(Items.CONDUIT), true, 1);
            helper.assertTrue(player.getInventory().countItem(Items.NETHER_STAR) == 1 && player.getInventory().countItem(Items.CONDUIT) == 1, "kept the star");
            player.getInventory().clearContent();
            click(helper, player, new ItemStack(Items.CONDUIT), false, 1);
            click(helper, player, new ItemStack(Items.NETHER_STAR), true, 1);
            helper.assertTrue(player.getInventory().countItem(Items.NETHER_STAR) == 1 && player.getInventory().countItem(Items.CONDUIT) == 1, "kept the conduit");
            helper.succeed();
        });
        add("spawner_mob_changes_with_an_egg", helper -> {
            ArcaneSpawnerEntity spawner = spawner(helper, EntityTypes.ZOMBIE);
            ServerPlayer player = survivor(helper);
            click(helper, player, new ItemStack(Items.SUGAR), false, 1);
            // One from a map that has several mobs.
            CompoundTag several = tag("{SpawnPotentials:[{weight:1,data:{entity:{id:\"minecraft:blaze\"}}},{weight:1,data:{entity:{id:\"minecraft:husk\"}}}]}");
            net.minecraft.world.item.component.TypedEntityData.of(Spawners.ENTITY.get(), several).loadInto(spawner, helper.getLevel().registryAccess());
            ItemStack egg = new ItemStack(Items.PIG_SPAWN_EGG, 2);
            click(helper, player, egg, false, 1);
            CompoundTag saved = saved(helper);
            helper.assertTrue(mob(saved).equals("minecraft:pig") && egg.getCount() == 1, "holds " + saved);
            helper.assertTrue(saved.getListOrEmpty("SpawnPotentials").isEmpty() && spawner.has(SpawnerModifier.MIN_DELAY), "saved " + saved);
            helper.succeed();
        });
        add("spawner_changes_its_mobs", helper -> {
            ArcaneSpawnerEntity spawner = spawner(helper, EntityTypes.ZOMBIE);
            ServerPlayer player = survivor(helper);
            // It isn't dark, so only the lantern lets zombies spawn. And redstone stops it until there is some.
            click(helper, player, new ItemStack(Items.LANTERN), false, 1);
            click(helper, player, new ItemStack(Items.COMPARATOR), false, 1);
            click(helper, player, new ItemStack(Items.CHORUS_FRUIT), false, 1);
            click(helper, player, new ItemStack(Items.WOOL.red()), false, 1);
            click(helper, player, new ItemStack(Items.POINTED_DRIPSTONE, 10), false, 10);
            click(helper, player, new ItemStack(Items.ECHO_SHARD, 3), false, 3);
            tick(helper, 60);
            helper.assertTrue(mobs(helper, net.minecraft.world.entity.monster.zombie.Zombie.class).isEmpty() && !helper.getBlockState(AT).getValue(ArcaneSpawnerBlock.ACTIVE), "works without redstone");
            helper.setBlock(AT.above(), Blocks.REDSTONE_BLOCK);
            for (int i = 0; i < 400 && mobs(helper, net.minecraft.world.entity.monster.zombie.Zombie.class).isEmpty(); i++) tick(helper, 1);
            helper.assertTrue(helper.getBlockState(AT).getValue(ArcaneSpawnerBlock.ACTIVE), "eyes don't glow");
            var spawned = mobs(helper, net.minecraft.world.entity.monster.zombie.Zombie.class);
            helper.assertFalse(spawned.isEmpty(), "nothing spawned");
            for (Mob mob : spawned) {
                double full = mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).getBaseValue();
                helper.assertTrue(mob.isNoAi() && mob.isSilent(), "moves or sounds");
                // A few zombies are leaders with more.
                helper.assertTrue(mob.getHealth() == mob.getMaxHealth() && mob.getMaxHealth() >= full * 0.49 && (mob.getMaxHealth() <= full * 0.51 || mob.getMaxHealth() > full), "health " + mob.getHealth());
            }
            spawned.forEach(Entity::discard);
            helper.succeed();
        });
        add("spawner_ignores_conditions", helper -> {
            // Pigs need grass, and there is only stone.
            for (int x = 2; x <= 8; x++) for (int z = 2; z <= 8; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            ArcaneSpawnerEntity spawner = spawner(helper, EntityTypes.PIG);
            net.minecraft.world.item.component.TypedEntityData.of(Spawners.ENTITY.get(), tag("{SpawnRange:2,MinSpawnDelay:20,MaxSpawnDelay:20,SpawnData:{entity:{id:\"minecraft:pig\"}}}")).loadInto(spawner, helper.getLevel().registryAccess());
            ServerPlayer player = survivor(helper);
            click(helper, player, new ItemStack(Items.GOLDEN_DANDELION), false, 1);
            click(helper, player, new ItemStack(Items.FIRE_CHARGE), false, 1);
            var pigs = net.minecraft.world.entity.animal.pig.Pig.class;
            tick(helper, 200);
            helper.assertTrue(mobs(helper, pigs).isEmpty(), "spawned without grass");
            click(helper, player, new ItemStack(Items.LANTERN), false, 1);
            tick(helper, 200);
            helper.assertTrue(mobs(helper, pigs).isEmpty(), "the lantern doesn't replace grass");
            click(helper, player, new ItemStack(Items.CONDUIT), false, 1);
            for (int i = 0; i < 200 && mobs(helper, pigs).isEmpty(); i++) tick(helper, 1);
            var spawned = mobs(helper, pigs);
            helper.assertFalse(spawned.isEmpty(), "nothing spawned");
            for (Mob pig : spawned) helper.assertTrue(pig.isBaby() && pig.getRemainingFireTicks() > 0, "grown or not burning");
            spawned.forEach(Entity::discard);
            helper.succeed();
        });
        add("spawner_ignoring_conditions_ignores_light", helper -> {
            // Zombies don't care about blocks, so only the light stops them.
            ArcaneSpawnerEntity spawner = spawner(helper, EntityTypes.ZOMBIE);
            for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 9, 2, 9)) if (!pos.equals(AT) && (pos.getX() + pos.getZ()) % 4 == 0) helper.setBlock(pos.immutable(), Blocks.TORCH);
            ServerPlayer player = survivor(helper);
            helper.runAfterDelay(10, () -> {
                click(helper, player, new ItemStack(Items.SUGAR, 9), false, 9);
                click(helper, player, new ItemStack(Items.CLOCK, 13), false, 13);
                var zombies = net.minecraft.world.entity.monster.zombie.Zombie.class;
                tick(helper, 200);
                helper.assertTrue(mobs(helper, zombies).isEmpty(), "spawned in the light");
                click(helper, player, new ItemStack(Items.CONDUIT), false, 1);
                for (int i = 0; i < 200 && mobs(helper, zombies).isEmpty(); i++) tick(helper, 1);
                var spawned = mobs(helper, zombies);
                helper.assertFalse(spawned.isEmpty(), "nothing spawned");
                spawned.forEach(Entity::discard);
                helper.succeed();
            });
        });
        add("echoing_mobs_drop_more", helper -> {
            // An iron golem always drops iron.
            int[] fewest = {3, 12};
            int[] most = {5, 20};
            for (int i = 0; i < 2; i++) {
                Mob golem = helper.spawn(EntityTypes.IRON_GOLEM, AT);
                if (i == 1) golem.getPersistentData().putInt("abracadabra:echoing", 3);
                golem.kill(helper.getLevel());
                var items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(AT)).inflate(4), item -> item.getItem().is(Items.IRON_INGOT));
                int iron = items.stream().mapToInt(item -> item.getItem().getCount()).sum();
                items.forEach(Entity::discard);
                helper.assertTrue(iron >= fewest[i] && iron <= most[i], "iron " + iron);
            }
            helper.succeed();
        });
        add("spawner_ignoring_conditions_ignores_players", helper -> {
            ArcaneSpawnerEntity spawner = spawner(helper, EntityTypes.PIG);
            // Not even the players of the other tests are in range.
            net.minecraft.world.item.component.TypedEntityData.of(Spawners.ENTITY.get(), tag("{RequiredPlayerRange:0}")).loadInto(spawner, helper.getLevel().registryAccess());
            tick(helper, 1);
            helper.assertFalse(helper.getBlockState(AT).getValue(ArcaneSpawnerBlock.ACTIVE), "works without a player");
            click(helper, survivor(helper), new ItemStack(Items.CONDUIT), false, 1);
            helper.assertTrue(spawner.has(SpawnerModifier.IGNORE_CONDITIONS), "no conduit");
            tick(helper, 1);
            helper.assertTrue(helper.getBlockState(AT).getValue(ArcaneSpawnerBlock.ACTIVE), "waits for a player");
            helper.succeed();
        });
    }
}
