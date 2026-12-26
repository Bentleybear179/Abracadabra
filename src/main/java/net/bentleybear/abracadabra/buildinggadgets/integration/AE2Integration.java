package net.bentleybear.abracadabra.buildinggadgets.integration;

import net.neoforged.fml.ModList;

public class AE2Integration {
    private static final String ID = "ae2";

    public static boolean isLoaded() {
        return ModList.get().isLoaded("ae2");
    }
}
