package net.bentleybear.abracadabra.ability;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The abilities installed on one item, each with its current setting (0 = off).
 * Stored on the item as the {@code abracadabra:abilities} component. The
 * {@code abracadabra:ability_keys} component reuses it to hold each ability's key code, and
 * {@code abracadabra:ability_levels} to hold how many Fortune upgrades are installed, and
 * {@code abracadabra:ability_cooldowns} to hold the game time each active ability is ready again.
 */
public record Abilities(Map<Ability, Integer> settings) {

    public static final Abilities NONE = new Abilities(Map.of());

    /** Leaves out abilities that no longer exist (the battery of gem gear), or an item that has one couldn't be loaded. */
    public static final Codec<Abilities> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(Abilities::byId, Abilities::toIds);
    public static final StreamCodec<ByteBuf, Abilities> STREAM_CODEC =
            ByteBufCodecs.map(HashMap::new, Ability.STREAM_CODEC, ByteBufCodecs.VAR_INT).map(Abilities::new, a -> new HashMap<>(a.settings()));

    public Abilities {
        settings = Collections.unmodifiableMap(settings.isEmpty() ? Map.of() : new EnumMap<>(settings));
    }

    private static Abilities byId(Map<String, Integer> ids) {
        Map<Ability, Integer> settings = new EnumMap<>(Ability.class);
        for (Ability ability : Ability.values()) {
            Integer setting = ids.get(ability.id());
            if (setting != null) settings.put(ability, setting);
        }
        return new Abilities(settings);
    }

    private Map<String, Integer> toIds() {
        Map<String, Integer> ids = new HashMap<>();
        settings.forEach((ability, setting) -> ids.put(ability.id(), setting));
        return ids;
    }

    public boolean has(Ability ability) {
        return settings.containsKey(ability);
    }

    /** The current setting, 0 or less if off (those with a slider keep their level as a negative), 0 if not installed. */
    public int setting(Ability ability) {
        return settings.getOrDefault(ability, 0);
    }

    /** The current setting, 0 if off or not installed. */
    public int level(Ability ability) {
        return Math.max(0, setting(ability));
    }

    public boolean isOn(Ability ability) {
        return setting(ability) > 0;
    }

    public Abilities with(Ability ability, int setting) {
        Map<Ability, Integer> copy = new EnumMap<>(Ability.class);
        copy.putAll(settings);
        copy.put(ability, setting);
        return new Abilities(copy);
    }

    public Abilities without(Ability ability) {
        Map<Ability, Integer> copy = new EnumMap<>(Ability.class);
        copy.putAll(settings);
        copy.remove(ability);
        return new Abilities(copy);
    }

    /**
     * Sets an ability. Fortune and Silk Touch swap: switching one on switches the other off,
     * and switching one off switches the other back on (Fortune at the level it had).
     */
    public Abilities set(Ability ability, int setting) {
        boolean wasOn = setting(ability) > 0;
        Abilities result = with(ability, setting);
        Ability rival = ability.rival();
        if (rival == null || !has(rival)) return result;
        int rivalSetting = setting(rival);
        if (setting > 0) return result.with(rival, off(rival, rivalSetting));
        if (wasOn && rivalSetting <= 0) return result.with(rival, rivalSetting < 0 ? -rivalSetting : 1);
        return result;
    }

    /**
     * Steps to the next setting up to {@code max}, wrapping round to off. Abilities with a slider, except
     * Efficiency, instead switch off and back on at the level picked on it.
     */
    public Abilities cycle(Ability ability, int max) {
        if (!has(ability)) return this;
        int setting = setting(ability);
        if (ability == Ability.EFFICIENCY) return set(ability, setting >= max ? off(ability, setting) : Math.max(setting, 0) + 1);
        if (!ability.hasSlider()) return set(ability, (setting + 1) % (max + 1));
        return set(ability, setting > 0 ? off(ability, setting) : setting < 0 ? Math.min(-setting, max) : max);
    }

    /** Abilities with a slider remember their level while off by storing it as a negative number. */
    private static int off(Ability ability, int setting) {
        return ability.hasSlider() ? -Math.abs(setting) : 0;
    }
}
