package net.bentleybear.abracadabra.machine;

import java.util.Locale;

import net.minecraft.network.chat.Component;

import org.jspecify.annotations.Nullable;

/** One button on a machine's screen: a number, a choice or an on/off switch. */
public enum MachineSetting {
    /** 0 ignored, 1 without a signal, 2 with a signal, 3 once per pulse. */
    REDSTONE(0, 3, 0, "redstoneignore", "redstonelow", "redstonehigh", "redstonepulse"),
    /** Ticks between actions. */
    SPEED(1, 1200, 20),
    RADIUS_X(0, 5, 0),
    RADIUS_Y(0, 5, 0),
    RADIUS_Z(0, 5, 0),
    OFFSET_X(-9, 9, 0),
    OFFSET_Y(-9, 9, 0),
    OFFSET_Z(-9, 9, 0),
    SHOW_AREA(0, 1, 0, "area", "area"),
    /** 0 everything except the filter, 1 only the filter. */
    FILTER_MODE(0, 1, 0, "allowlistfalse", "allowlisttrue"),
    MATCH_COMPONENTS(0, 1, 0, "matchnbttrue", "matchnbttrue"),
    /** Which way the machine's player looks: 0 the way the machine faces, otherwise a direction plus 1. */
    DIRECTION(0, 6, 0, "direction-none", "direction-down", "direction-up", "direction-north", "direction-south", "direction-west", "direction-east"),
    CLICK_TYPE(0, 1, 0, "click-right", "click-left"),
    CLICK_TARGET(0, MachineTarget.CLICKER.size() - 1, 0),
    /** Whether the Forger's screen shows its recipes in the empty slots and tanks. Drawn as the recipe book, so the icons are only names. */
    SHOW_RECIPES(0, 1, 0, "recipes", "recipes"),
    SNEAK(0, 1, 0, "click-sneak", "click-sneak"),
    DROP_COUNT(1, 64, 1),
    SWAP_BLOCKS(0, 1, 1, "filter-air", "filter-block"),
    SWAP_ENTITIES(0, MachineTarget.SWAPPER.size() - 1, 0),
    SENSE_TARGET(0, MachineTarget.SENSOR.size() - 1, 0),
    /** 0 more than, 1 fewer than, 2 exactly. */
    COMPARE(0, 2, 0, "greaterthan", "lessthan", "equals"),
    SENSE_AMOUNT(0, 999, 0),
    STRONG_SIGNAL(0, 1, 0, "redstonelow", "redstonehigh"),
    PICKUP_DELAY(0, 1, 0, "jumpboost", "jumpboost"),
    COLLECT_ORBS(0, 1, 1, "mindfog", "mindfog"),
    OWNER_ONLY(0, 1, 1, "player", "player"),
    /** Level to keep players at; 0 is off. */
    TARGET_LEVEL(0, 100, 0),
    /** Not values but actions, done when the button is clicked. */
    STORE_XP(0, 0, 0, "add"),
    TAKE_XP(0, 0, 0, "remove"),
    SIDE_DOWN(0, 3, 0, "inv-normal", "inv-armor", "inv-offhand", "ignore"),
    SIDE_UP(0, 3, 0, "inv-normal", "inv-armor", "inv-offhand", "ignore"),
    SIDE_NORTH(0, 3, 0, "inv-normal", "inv-armor", "inv-offhand", "ignore"),
    SIDE_SOUTH(0, 3, 0, "inv-normal", "inv-armor", "inv-offhand", "ignore"),
    SIDE_WEST(0, 3, 0, "inv-normal", "inv-armor", "inv-offhand", "ignore"),
    SIDE_EAST(0, 3, 0, "inv-normal", "inv-armor", "inv-offhand", "ignore");

    public final int min;
    public final int max;
    public final int defaultValue;
    private final String[] icons;

    MachineSetting(int min, int max, int defaultValue, String... icons) {
        this.min = min;
        this.max = max;
        this.defaultValue = defaultValue;
        this.icons = icons;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isAction() {
        return this == STORE_XP || this == TAKE_XP;
    }

    /** On/off switches have both states share an icon, greyed out when off. */
    public boolean isSwitch() {
        return min == 0 && max == 1 && icons[0].equals(icons[1]);
    }

    private @Nullable MachineTarget target(int value) {
        return switch (this) {
            case CLICK_TARGET -> MachineTarget.CLICKER.get(value);
            case SWAP_ENTITIES -> MachineTarget.SWAPPER.get(value);
            case SENSE_TARGET -> MachineTarget.SENSOR.get(value);
            default -> null;
        };
    }

    /** The button icon for a value, or null if it shows the number. */
    public @Nullable String icon(int value) {
        MachineTarget target = target(value);
        if (target != null) return target.icon;
        return icons.length == 0 ? null : icons[value - min];
    }

    /** The value after a click: choices go round, numbers stop at the ends. */
    public int step(int value, boolean back, boolean fast) {
        boolean number = icon(value) == null;
        int next = value + (back ? -1 : 1) * (number && fast ? 10 : 1);
        // From 1, a fast step goes to 10, 20 and so on.
        if (number && fast && min == 1 && value == 1 && !back) next = 10;
        if (number) return Math.clamp(next, min, max);
        return next > max ? min : next < min ? max : next;
    }

    public Component title() {
        return Component.translatable("machine_setting.abracadabra." + id());
    }

    public Component valueName(int value) {
        MachineTarget target = target(value);
        if (target != null) return target.displayName();
        if (isSwitch()) return Component.translatable("machine_setting.abracadabra." + (value == 0 ? "off" : "on"));
        if (this == TARGET_LEVEL && value == 0) return Component.translatable("machine_setting.abracadabra.off");
        if (this == SPEED) return Component.translatable("machine_setting.abracadabra.ticks", value);
        if (icons.length == 0) return Component.literal(Integer.toString(value));
        String group = name().startsWith("SIDE_") ? "side" : id();
        return Component.translatable("machine_setting.abracadabra." + group + "." + value);
    }

    /** What the setting does, for the buttons where the name isn't enough. */
    public Component description() {
        String group = name().startsWith("SIDE_") ? "side" : name().startsWith("RADIUS_") ? "radius" : name().startsWith("OFFSET_") ? "offset" : id();
        return Component.translatable("machine_setting.abracadabra." + group + ".desc");
    }
}
