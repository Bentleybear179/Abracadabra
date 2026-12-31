package net.bentleybear.abracadabra.spawner;

import java.util.Locale;
import java.util.function.Consumer;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.jspecify.annotations.Nullable;

/**
 * What an item does to an {@link ArcaneSpawnerBlock}. A right-click with it adds a step and uses one up, and a sneaking
 * one takes the step back and returns it. Which items do it is in the tags {@code abracadabra:spawner/...}.
 */
public enum SpawnerModifier {
    MIN_DELAY(Items.SUGAR, 9, "MinSpawnDelay", 200, -20),
    MAX_DELAY(Items.CLOCK, 13, "MaxSpawnDelay", 800, -60),
    SPAWN_COUNT(Items.FERMENTED_SPIDER_EYE, 12, "SpawnCount", 4, 1),
    NEARBY_CAP(Items.GHAST_TEAR, 13, "MaxNearbyEntities", 6, 2),
    PLAYER_RANGE(Items.QUARTZ, 8, "RequiredPlayerRange", 16, 4),
    SPAWN_RANGE(Items.PISTON, 12, "SpawnRange", 4, 1),
    /** In percent. */
    HEALTH(Items.POINTED_DRIPSTONE, 18, null, 100, -5),
    /** How many times more its mobs' loot is rolled. */
    ECHOING(Items.ECHO_SHARD, 3, null, 0, 1),
    /** All that its mob needs, {@link #IGNORE_LIGHT} included, and a player nearby. Nothing spawns inside blocks. */
    IGNORE_CONDITIONS(Items.CONDUIT),
    IGNORE_LIGHT(Items.LANTERN),
    REDSTONE(Items.COMPARATOR),
    NO_AI(Items.CHORUS_FRUIT),
    SILENT(Items.WOOL.white()),
    YOUTHFUL(Items.GOLDEN_DANDELION),
    BURNING(Items.FIRE_CHARGE),
    /** All the numbers are as if they had all their steps. Their own steps stay as they are, for when it is taken back. */
    MAX_LEVEL(Items.CREAKING_HEART);

    /** The steps of each modifier are saved in here, by {@link #id}. */
    static final String STEPS = "Modifiers";
    /** And in here which item turned a switch on, if it isn't {@link #item}. */
    static final String ITEMS = "ModifierItems";

    /** What a step taken back returns. A switch returns what turned it on, as some take a choice of items. */
    public final Item item;
    public final int maxSteps;
    /** What vanilla's spawner saves the number as, or null if it has no such number. */
    final @Nullable String key;
    final int defaultBase;
    private final int change;
    public final TagKey<Item> items = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Abracadabra.MODID, "spawner/" + id()));

    SpawnerModifier(Item item) {
        this(item, 1, null, 0, 0);
    }

    SpawnerModifier(Item item, int maxSteps, @Nullable String key, int defaultBase, int change) {
        this.item = item;
        this.maxSteps = maxSteps;
        this.key = key;
        this.defaultBase = defaultBase;
        this.change = change;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** On or off. */
    public boolean isSwitch() {
        return change == 0;
    }

    static @Nullable SpawnerModifier of(ItemStack stack) {
        for (SpawnerModifier modifier : values()) if (stack.is(modifier.items)) return modifier;
        return null;
    }

    /** The number after some steps. A spawner from a map can start beyond what the steps reach, and then stays there. */
    int value(int base, int steps) {
        int value = base + change * steps;
        int limit = defaultBase + change * maxSteps;
        return change < 0 ? Math.max(Math.min(base, limit), value) : Math.min(Math.max(base, limit), value);
    }

    public Component title() {
        return Component.translatable("spawner_modifier.abracadabra." + id());
    }

    public Component description() {
        return Component.translatable("spawner_modifier.abracadabra." + id() + ".desc");
    }

    private Component valueText(int value) {
        return switch (this) {
            case HEALTH -> Component.literal(value + "%");
            case ECHOING -> Component.literal("+" + value);
            default -> Component.literal(Integer.toString(value));
        };
    }

    /** "Spawn Count: 6", or just "Silent" for a switch. Red if it is off, and so is echoing without any. */
    Component line(int base, int steps) {
        if (isSwitch()) return title().copy().withStyle(steps > 0 ? ChatFormatting.DARK_GREEN : ChatFormatting.RED);
        MutableComponent line = labelled(valueText(value(base, steps)));
        return this == ECHOING && steps == 0 ? line.withStyle(ChatFormatting.RED) : line;
    }

    /** For the player who just changed it: a switch tells whether it is on now. */
    Component changed(int base, int steps) {
        return isSwitch() ? labelled(Component.translatable("spawner_modifier.abracadabra." + (steps > 0 ? "on" : "off"))) : line(base, steps);
    }

    private MutableComponent labelled(Component value) {
        return Component.translatable("spawner_modifier.abracadabra.line", title(), value.copy().withStyle(ChatFormatting.GRAY)).withStyle(ChatFormatting.GREEN);
    }

    /** The changed ones of a spawner in an item. */
    static void describe(CompoundTag spawner, Consumer<Component> lines) {
        CompoundTag steps = spawner.getCompoundOrEmpty(STEPS);
        for (SpawnerModifier modifier : values()) {
            int count = !modifier.isSwitch() && steps.getIntOr(MAX_LEVEL.id(), 0) > 0 ? modifier.maxSteps : steps.getIntOr(modifier.id(), 0);
            if (count == 0) continue;
            int base = modifier.key == null ? modifier.defaultBase : spawner.getIntOr(modifier.key, modifier.defaultBase);
            lines.accept(modifier.line(base, count));
        }
    }
}
