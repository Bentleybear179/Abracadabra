package net.bentleybear.abracadabra.spawner;

import com.mojang.serialization.MapCodec;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Arcane Spawner: its block, item and loot function, and what players and mobs do with it. */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class Spawners {

    private Spawners() {
    }

    private static final DeferredRegister<MapCodec<? extends LootItemFunction>> LOOT_FUNCTIONS = DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, Abracadabra.MODID);

    public static final DeferredBlock<ArcaneSpawnerBlock> BLOCK = ModBlocks.BLOCKS.registerBlock("arcane_spawner", ArcaneSpawnerBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.SPAWNER));
    public static final DeferredItem<ArcaneSpawnerBlock.Item> ITEM = ModItems.ITEMS.registerItem("arcane_spawner",
            properties -> new ArcaneSpawnerBlock.Item(BLOCK.get(), properties.useBlockDescriptionPrefix()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcaneSpawnerEntity>> ENTITY =
            ModBlocks.BLOCK_ENTITIES.register("arcane_spawner", () -> new BlockEntityType<>(ArcaneSpawnerEntity::new, BLOCK.get()));

    /** Called once from the Abracadabra constructor, before the item, block and entity registers. */
    public static void register(IEventBus modEventBus) {
        LOOT_FUNCTIONS.register("keep_spawner", () -> KeepSpawner.CODEC);
        LOOT_FUNCTIONS.register(modEventBus);
    }

    /** An event, as a sneaking player's item would be used on the block and not the other way round. */
    @SubscribeEvent
    static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (player.isSpectator() || !player.mayBuild()) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (stack.getItem() instanceof SpawnEggItem) {
            convertForEgg(level, pos, stack);
            return;
        }
        SpawnerModifier modifier = SpawnerModifier.of(stack);
        if (modifier == null) return;
        boolean back = player.isSecondaryUseActive();
        BlockEntity entity = level.getBlockEntity(pos);
        // Vanilla's becomes ours with its first change. It has none to take back.
        boolean convert = isVanilla(level, pos) && !back;
        if (!convert && !(entity instanceof ArcaneSpawnerEntity)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (level.isClientSide()) return;

        ArcaneSpawnerEntity spawner = convert ? copyOf(entity) : (ArcaneSpawnerEntity) entity;
        // The longest delay is never under the shortest one, so a clock would do nothing.
        if (!back && modifier == SpawnerModifier.MAX_DELAY && spawner.number(SpawnerModifier.MAX_DELAY) <= spawner.number(SpawnerModifier.MIN_DELAY)) {
            player.sendOverlayMessage(Component.translatable("message.abracadabra.spawner.min_first"));
            return;
        }
        if (!spawner.step(modifier, back)) {
            player.sendOverlayMessage(Component.translatable("message.abracadabra.spawner." + (back ? "none" : "most"), modifier.title()));
            return;
        }
        if (convert) place(level, pos, spawner);
        if (!player.hasInfiniteMaterials()) {
            if (back) player.getInventory().placeItemBackInInventory(new ItemStack(modifier.item), Prediction.SERVER_ONLY);
            else stack.shrink(1);
        }
        player.sendOverlayMessage(spawner.changed(modifier));
        level.playSound(null, pos, back ? SoundEvents.ITEM_FRAME_REMOVE_ITEM : SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /** Turns vanilla's into ours, and the egg then changes the mob in it. Not if the egg is going to do nothing. */
    private static void convertForEgg(Level level, BlockPos pos, ItemStack egg) {
        EntityType<?> mob = TypedEntityData.getType(egg);
        if (level instanceof ServerLevel server && isVanilla(level, pos) && mob != null && mob.canSpawn(level) && server.isSpawnerBlockEnabled()) {
            place(level, pos, copyOf(level.getBlockEntity(pos)));
        }
    }

    private static boolean isVanilla(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.SPAWNER) && level.getBlockEntity(pos) instanceof SpawnerBlockEntity;
    }

    private static void place(Level level, BlockPos pos, ArcaneSpawnerEntity spawner) {
        level.setBlock(pos, BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof ArcaneSpawnerEntity placed) load(placed, spawner, level);
    }

    /** One of ours like a vanilla spawner, not in the world yet. */
    private static ArcaneSpawnerEntity copyOf(BlockEntity vanilla) {
        ArcaneSpawnerEntity copy = new ArcaneSpawnerEntity(vanilla.getBlockPos(), BLOCK.get().defaultBlockState());
        load(copy, vanilla, vanilla.getLevel());
        return copy;
    }

    private static void load(ArcaneSpawnerEntity to, BlockEntity from, Level level) {
        TypedEntityData.of(ENTITY.get(), from.saveCustomOnly(level.registryAccess())).loadInto(to, level.registryAccess());
    }

    /** Only asked when it isn't Peaceful, or the mob is fine with that. */
    @SubscribeEvent
    static void onPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        ArcaneSpawnerEntity spawner = ArcaneSpawnerEntity.working;
        if (spawner == null || event.getSpawnType() != EntitySpawnReason.SPAWNER || event.getDefaultResult()) return;
        boolean light = spawner.has(SpawnerModifier.IGNORE_LIGHT);
        boolean conditions = spawner.has(SpawnerModifier.IGNORE_CONDITIONS);
        if (!light && !conditions) return;

        boolean fits = light && conditions;
        if (!fits) {
            // The rules are one question. But trial spawners get the same answer except that light doesn't matter.
            boolean fitsWithoutLight = SpawnPlacements.checkSpawnRules(event.getEntityType(), event.getLevel(), EntitySpawnReason.TRIAL_SPAWNER, event.getPos(), event.getRandom());
            fits = light ? fitsWithoutLight : !fitsWithoutLight && lightFits(event);
        }
        if (fits) event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.SUCCEED);
    }

    /** Monsters need the dark and animals light. */
    private static boolean lightFits(MobSpawnEvent.SpawnPlacementCheck event) {
        return switch (event.getEntityType().getCategory()) {
            case MONSTER -> Monster.isDarkEnoughToSpawn(event.getLevel(), event.getPos(), event.getRandom());
            case CREATURE -> event.getLevel().getRawBrightness(event.getPos(), 0) > 8;
            default -> true;
        };
    }

    /** Asked with the mob in place: whether it likes the light there, and whether something is in the way. */
    @SubscribeEvent
    static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        ArcaneSpawnerEntity spawner = ArcaneSpawnerEntity.working;
        if (spawner == null || event.getSpawner() != spawner.getSpawner()) return;
        if ((spawner.has(SpawnerModifier.IGNORE_LIGHT) || event.getEntity().checkSpawnRules(event.getLevel(), EntitySpawnReason.SPAWNER))
                && (spawner.has(SpawnerModifier.IGNORE_CONDITIONS) || event.getEntity().checkSpawnObstruction(event.getLevel()))) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.SUCCEED);
        }
    }

    @SubscribeEvent
    static void onSpawn(FinalizeSpawnEvent event) {
        var owner = event.getSpawner();
        if (owner != null && owner.left().orElse(null) instanceof ArcaneSpawnerEntity spawner) spawner.modify(event.getEntity());
    }

    /** Rolls the loot again for each level of echoing. */
    @SubscribeEvent
    static void onDrops(LivingDropsEvent event) {
        LivingEntity mob = event.getEntity();
        int extra = mob.getPersistentData().getIntOr(ArcaneSpawnerEntity.ECHOING, 0);
        if (extra == 0 || !(mob.level() instanceof ServerLevel level) || !level.getGameRules().get(GameRules.MOB_DROPS)) return;
        // Baby animals have no loot, baby monsters do.
        if (mob.isBaby() && !(mob instanceof Enemy)) return;
        mob.getLootTable().ifPresent(table -> {
            for (int i = 0; i < extra; i++) {
                mob.dropFromLootTable(level, event.getSource(), event.isRecentlyHit(), table, stack -> {
                    ItemEntity item = new ItemEntity(level, mob.getX(), mob.getY(), mob.getZ(), stack);
                    item.setDefaultPickUpDelay();
                    event.getDrops().add(item);
                });
            }
        });
    }
}
