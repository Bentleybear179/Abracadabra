package net.bentleybear.abracadabra.spawner;

import com.mojang.serialization.MapCodec;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
        SpawnerModifier modifier = SpawnerModifier.of(stack);
        if (modifier == null || player.isSpectator() || !player.mayBuild()
                || !(event.getLevel().getBlockEntity(event.getPos()) instanceof ArcaneSpawnerEntity spawner)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getLevel().isClientSide()) return;

        boolean back = player.isSecondaryUseActive();
        // The longest delay is never under the shortest one, so a clock would do nothing.
        if (!back && modifier == SpawnerModifier.MAX_DELAY && spawner.number(SpawnerModifier.MAX_DELAY) <= spawner.number(SpawnerModifier.MIN_DELAY)) {
            player.sendOverlayMessage(Component.translatable("message.abracadabra.spawner.min_first"));
            return;
        }
        if (!spawner.step(modifier, back)) {
            player.sendOverlayMessage(Component.translatable("message.abracadabra.spawner." + (back ? "none" : "most"), modifier.title()));
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            if (back) player.getInventory().placeItemBackInInventory(new ItemStack(modifier.item), Prediction.SERVER_ONLY);
            else stack.shrink(1);
        }
        player.sendOverlayMessage(spawner.changed(modifier));
        event.getLevel().playSound(null, event.getPos(), back ? SoundEvents.ITEM_FRAME_REMOVE_ITEM : SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @SubscribeEvent
    static void onPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        // Monsters would vanish at once on Peaceful.
        if (ArcaneSpawnerEntity.ignoringLight != null && (event.getEntityType().getCategory().isFriendly() || event.getLevel().getDifficulty() != Difficulty.PEACEFUL)) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.SUCCEED);
        }
    }

    /** It still needs room. */
    @SubscribeEvent
    static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        if (ArcaneSpawnerEntity.ignoringLight != null && event.getSpawner() == ArcaneSpawnerEntity.ignoringLight.getSpawner()
                && event.getEntity().checkSpawnObstruction(event.getLevel())) {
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
