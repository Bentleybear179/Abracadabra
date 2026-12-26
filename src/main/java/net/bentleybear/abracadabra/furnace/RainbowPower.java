package net.bentleybear.abracadabra.furnace;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import org.jspecify.annotations.Nullable;

/**
 * Which furnaces make power for whom. When a player has one of each tier from copper to netherite making
 * power, wherever they are, one Rainbow Furnace of theirs makes a lot of extra power.
 */
@EventBusSubscriber(modid = Abracadabra.MODID)
final class RainbowPower {

    private RainbowPower() {
    }

    /** Furnaces take turns within a tick, so what one did in the last tick counts too. */
    private static final int RECENT = 2;

    private static final class Generators {
        final Map<FurnaceTier, Integer> lastTicks = new EnumMap<>(FurnaceTier.class);
        @Nullable GlobalPos rainbow;
        int rainbowTick;
    }

    private static final Map<UUID, Generators> GENERATORS = new HashMap<>();

    static void generated(MinecraftServer server, UUID owner, FurnaceTier tier) {
        if (tier.powersRainbow()) GENERATORS.computeIfAbsent(owner, key -> new Generators()).lastTicks.put(tier, server.getTickCount());
    }

    /** Whether the Rainbow Furnace at a place makes its power. Only the first one of each player does. */
    static boolean isOn(MinecraftServer server, UUID owner, GlobalPos pos) {
        Generators generators = GENERATORS.get(owner);
        if (generators == null) return false;
        int now = server.getTickCount();
        if (Arrays.stream(FurnaceTier.values()).filter(FurnaceTier::powersRainbow)
                .anyMatch(tier -> now - generators.lastTicks.getOrDefault(tier, now - RECENT - 1) > RECENT)) return false;
        if (!pos.equals(generators.rainbow) && generators.rainbow != null && now - generators.rainbowTick <= RECENT) return false;
        generators.rainbow = pos;
        generators.rainbowTick = now;
        return true;
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        GENERATORS.clear();
    }
}
