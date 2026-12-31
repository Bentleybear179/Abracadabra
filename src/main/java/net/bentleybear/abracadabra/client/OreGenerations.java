package net.bentleybear.abracadabra.client;

import java.util.List;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.worldgen.OreGeneration;
import net.bentleybear.abracadabra.worldgen.OreType;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Where ores generate in the open singleplayer world, for JEI. A multiplayer server doesn't tell, so there it stays empty. */
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public final class OreGenerations {

    private OreGenerations() {
    }

    public static volatile List<OreType> all = List.of();

    @SubscribeEvent
    static void onServerStarted(ServerStartedEvent event) {
        if (!ModList.get().isLoaded("jei")) return;
        long start = System.nanoTime();
        try {
            all = OreType.of(OreGeneration.of(event.getServer()));
            Abracadabra.LOGGER.info("Worked out where {} kinds of ore generate in {} ms", all.size(), (System.nanoTime() - start) / 1_000_000);
        } catch (RuntimeException e) {
            // Another mod's world generation can hold surprises, and these pages aren't worth a world that doesn't open.
            Abracadabra.LOGGER.error("Couldn't work out where ores generate", e);
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        all = List.of();
    }
}
