package net.bentleybear.abracadabra.spawner;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import com.mojang.datafixers.util.Either;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.Spawner;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jspecify.annotations.Nullable;

/** Vanilla's spawner, saved the same way, with the steps of each {@link SpawnerModifier} on top. */
public class ArcaneSpawnerEntity extends BlockEntity implements Spawner {

    private static final Identifier LESS_HEALTH = Identifier.fromNamespaceAndPath(Abracadabra.MODID, "spawner_health");

    /** Saved in a mob: how many times more its loot is rolled. */
    static final String ECHOING = Abracadabra.MODID + ":echoing";

    /** The one at work. The event that checks the place doesn't tell who asks. */
    static @Nullable ArcaneSpawnerEntity working;

    private final int[] steps = new int[SpawnerModifier.values().length];
    /** What turned the switches on. */
    private final Map<SpawnerModifier, Item> items = new EnumMap<>(SpawnerModifier.class);
    private final Logic spawner = new Logic();

    public ArcaneSpawnerEntity(BlockPos pos, BlockState state) {
        super(Spawners.ENTITY.get(), pos, state);
    }

    private class Logic extends BaseSpawner {

        /** The numbers without the modifiers. These are the ones that are saved. */
        private final int[] base = Arrays.stream(SpawnerModifier.values()).mapToInt(modifier -> modifier.defaultBase).toArray();

        private @Nullable SpawnData next;

        private boolean hasMob() {
            return next != null && next.getEntityToSpawn().getString("id").isPresent();
        }

        /** Another mob, without anything of the old one. Vanilla's would go back to the old ones if there were several. */
        void forget() {
            spawnPotentials = WeightedList.of();
            setNextSpawnData(null, worldPosition, new SpawnData());
        }

        private int number(SpawnerModifier modifier) {
            return modifier.value(base[modifier.ordinal()], level(modifier));
        }

        void apply() {
            minSpawnDelay = number(SpawnerModifier.MIN_DELAY);
            maxSpawnDelay = Math.max(minSpawnDelay, number(SpawnerModifier.MAX_DELAY));
            spawnCount = number(SpawnerModifier.SPAWN_COUNT);
            maxNearbyEntities = number(SpawnerModifier.NEARBY_CAP);
            spawnRange = number(SpawnerModifier.SPAWN_RANGE);
            requiredPlayerRange = number(SpawnerModifier.PLAYER_RANGE);
        }

        /** Don't sit out a long delay from before. */
        void hurry() {
            spawnDelay = Math.min(spawnDelay, maxSpawnDelay);
        }

        @Override
        public void load(@Nullable Level level, BlockPos pos, ValueInput input) {
            super.load(level, pos, input);
            for (SpawnerModifier modifier : SpawnerModifier.values()) {
                if (modifier.key != null) base[modifier.ordinal()] = input.getIntOr(modifier.key, modifier.defaultBase);
            }
            ValueInput saved = input.childOrEmpty(SpawnerModifier.STEPS);
            ValueInput savedItems = input.childOrEmpty(SpawnerModifier.ITEMS);
            items.clear();
            for (SpawnerModifier modifier : SpawnerModifier.values()) {
                steps[modifier.ordinal()] = Math.clamp(saved.getIntOr(modifier.id(), 0), 0, modifier.maxSteps);
                savedItems.read(modifier.id(), BuiltInRegistries.ITEM.byNameCodec()).ifPresent(item -> items.put(modifier, item));
            }
            apply();
        }

        @Override
        public void save(ValueOutput output) {
            super.save(output);
            for (SpawnerModifier modifier : SpawnerModifier.values()) {
                if (modifier.key != null) output.putShort(modifier.key, (short) base[modifier.ordinal()]);
            }
            if (Arrays.stream(steps).allMatch(count -> count == 0)) return;
            ValueOutput saved = output.child(SpawnerModifier.STEPS);
            for (SpawnerModifier modifier : SpawnerModifier.values()) {
                if (steps(modifier) > 0) saved.putInt(modifier.id(), steps(modifier));
            }
            if (items.isEmpty()) return;
            ValueOutput savedItems = output.child(SpawnerModifier.ITEMS);
            items.forEach((modifier, item) -> savedItems.store(modifier.id(), BuiltInRegistries.ITEM.byNameCodec(), item));
        }

        /** Both sides ask this before they do anything. */
        @Override
        protected boolean isNearPlayer(Level level, BlockPos pos) {
            if (has(SpawnerModifier.REDSTONE) && !level.hasNeighborSignal(pos)) return false;
            return has(SpawnerModifier.IGNORE_CONDITIONS) || super.isNearPlayer(level, pos);
        }

        @Override
        public void broadcastEvent(Level level, BlockPos pos, int id) {
            level.blockEvent(pos, getBlockState().getBlock(), id, 0);
        }

        @Override
        protected void setNextSpawnData(@Nullable Level level, BlockPos pos, SpawnData next) {
            super.setNextSpawnData(level, pos, next);
            this.next = next;
            if (level != null) level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS | Block.UPDATE_INVISIBLE);
        }

        @Override
        public Either<BlockEntity, Entity> getOwner() {
            return Either.left(ArcaneSpawnerEntity.this);
        }
    }

    // --------------------------------------------------
    // MODIFIERS
    // --------------------------------------------------

    public int steps(SpawnerModifier modifier) {
        return steps[modifier.ordinal()];
    }

    public boolean has(SpawnerModifier modifier) {
        return steps(modifier) > 0;
    }

    /** The steps that count. */
    private int level(SpawnerModifier modifier) {
        return !modifier.isSwitch() && has(SpawnerModifier.MAX_LEVEL) ? modifier.maxSteps : steps(modifier);
    }

    /** Ignoring conditions includes light. */
    boolean ignoresLight() {
        return has(SpawnerModifier.IGNORE_LIGHT) || has(SpawnerModifier.IGNORE_CONDITIONS);
    }

    /** What a number is with the modifiers. */
    public int number(SpawnerModifier modifier) {
        return spawner.number(modifier);
    }

    Component changed(SpawnerModifier modifier) {
        return modifier.changed(spawner.base[modifier.ordinal()], level(modifier));
    }

    /** All its numbers and switches. */
    public void describe(Consumer<Component> lines) {
        for (SpawnerModifier modifier : SpawnerModifier.values()) lines.accept(modifier.line(spawner.base[modifier.ordinal()], level(modifier)));
    }

    /** Adds a step with an item, or takes one back. The item used or to return, or null if there are no more steps. */
    @Nullable Item step(SpawnerModifier modifier, Item with, boolean back) {
        int next = steps(modifier) + (back ? -1 : 1);
        if (next < 0 || next > modifier.maxSteps || !back && level(modifier) == modifier.maxSteps) return null;
        steps[modifier.ordinal()] = next;
        Item used = with;
        if (back) {
            Item kept = items.remove(modifier);
            used = kept == null ? modifier.item : kept;
        } else if (modifier.isSwitch() && with != modifier.item) {
            items.put(modifier, with);
        }
        spawner.apply();
        spawner.hurry();
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        return used;
    }

    /** Changes a mob before it is in the world. */
    void modify(Mob mob) {
        if (has(SpawnerModifier.NO_AI)) mob.setNoAi(true);
        if (has(SpawnerModifier.SILENT)) mob.setSilent(true);
        if (level(SpawnerModifier.ECHOING) > 0) mob.getPersistentData().putInt(ECHOING, level(SpawnerModifier.ECHOING));
        if (has(SpawnerModifier.YOUTHFUL)) mob.setBaby(true);
        // Until it dies or gets wet. It is saved as a short.
        if (has(SpawnerModifier.BURNING)) mob.setRemainingFireTicks(Short.MAX_VALUE);
        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (level(SpawnerModifier.HEALTH) == 0 || health == null) return;
        health.addOrReplacePermanentModifier(new AttributeModifier(LESS_HEALTH, number(SpawnerModifier.HEALTH) / 100.0 - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        mob.setHealth(mob.getMaxHealth());
    }

    // --------------------------------------------------
    // THE SAME AS VANILLA'S
    // --------------------------------------------------

    static void clientTick(Level level, BlockPos pos, BlockState state, ArcaneSpawnerEntity entity) {
        entity.spawner.clientTick(level, pos);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, ArcaneSpawnerEntity entity) {
        boolean active = entity.spawner.hasMob() && ((ServerLevel) level).isSpawnerBlockEnabled() && entity.spawner.isNearPlayer(level, pos);
        if (state.getValue(ArcaneSpawnerBlock.ACTIVE) != active) level.setBlock(pos, state.setValue(ArcaneSpawnerBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        working = entity;
        try {
            entity.spawner.serverTick((ServerLevel) level, pos);
        } finally {
            working = null;
        }
    }

    public BaseSpawner getSpawner() {
        return spawner;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        spawner.load(level, worldPosition, input);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        spawner.save(output);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.remove("SpawnPotentials");
        return tag;
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        return spawner.onEventTriggered(level, id) || super.triggerEvent(id, value);
    }

    @Override
    public void setEntityId(EntityType<?> type, RandomSource random) {
        spawner.forget();
        spawner.setEntityId(type, level, random, worldPosition);
        setChanged();
    }

    @Override
    public void setEntityData(TypedEntityData<EntityType<?>> data, RandomSource random) {
        spawner.forget();
        spawner.setEntityData(data, level, random, worldPosition);
        setChanged();
    }
}
