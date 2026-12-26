package net.bentleybear.abracadabra.furnace;

import java.util.Locale;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

/** What players set on a furnace's screen. Sides are as seen from the front, so they turn with the furnace. */
public enum FurnaceSetting {
    /** 0 ignores redstone, 1 works without a signal, 2 with one. */
    REDSTONE(2, 0),
    AUTO_INPUT(1, 0),
    AUTO_OUTPUT(1, 0),
    AUTO_SPLIT(1, 0),
    SIDE_UP(4, FurnaceSetting.INPUT),
    SIDE_DOWN(4, FurnaceSetting.OUTPUT),
    SIDE_FRONT(4, FurnaceSetting.FUEL),
    SIDE_BACK(4, FurnaceSetting.FUEL),
    SIDE_LEFT(4, FurnaceSetting.FUEL),
    SIDE_RIGHT(4, FurnaceSetting.FUEL);

    // What a side is for.
    static final int NONE = 0;
    static final int INPUT = 1;
    static final int OUTPUT = 2;
    static final int BOTH = 3;
    static final int FUEL = 4;

    public final int max;
    public final int defaultValue;

    FurnaceSetting(int max, int defaultValue) {
        this.max = max;
        this.defaultValue = defaultValue;
    }

    public boolean isSide() {
        return compareTo(SIDE_UP) >= 0;
    }

    static FurnaceSetting side(Direction side, Direction front) {
        if (side == Direction.UP) return SIDE_UP;
        if (side == Direction.DOWN) return SIDE_DOWN;
        if (side == front) return SIDE_FRONT;
        if (side == front.getOpposite()) return SIDE_BACK;
        return side == front.getClockWise() ? SIDE_LEFT : SIDE_RIGHT;
    }

    private String key() {
        return "furnace_setting.abracadabra." + name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable(key());
    }

    public Component valueName(int value) {
        return Component.translatable("furnace_setting.abracadabra." + (isSide() ? "side" : this == REDSTONE ? "redstone" : "switch") + "." + value);
    }

    public Component description() {
        return Component.translatable("furnace_setting.abracadabra." + (isSide() ? "side" : name().toLowerCase(Locale.ROOT)) + ".description");
    }
}
