package net.bentleybear.abracadabra.buildinggadgets.common.worlddata;

import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RequestCopyDataPayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class GadgetDataClient {
    private static final HashMap<UUID, ArrayList<StatePos>> copyPasteLookup = new HashMap<>();
    private static final HashMap<UUID, UUID> copyPasteCache = new HashMap<>();
    public static boolean awaitingUpdate = false;
    public static int updateTimer = 0;

    public static void updateLookupFromNBT(UUID gadgetUUID, UUID copyUUID, ArrayList<StatePos> list) {
        if (copyPasteLookup.containsKey(gadgetUUID)) {
            copyPasteLookup.remove(gadgetUUID);
        }

        copyPasteLookup.put(gadgetUUID, list);
        if (copyPasteCache.containsKey(gadgetUUID)) {
            copyPasteCache.remove(gadgetUUID);
        }

        copyPasteCache.put(gadgetUUID, copyUUID);
        updateTimer = 0;
        awaitingUpdate = false;
    }

    public static boolean isClientUpToDate(ItemStack gadget) {
        UUID gadgetUUID = GadgetNBT.getUUID(gadget);
        if (!GadgetNBT.hasCopyUUID(gadget)) {
            return false;
        } else {
            UUID copyUUID = GadgetNBT.getCopyUUID(gadget);
            UUID copyPasteUUIDCache = copyPasteCache.get(gadgetUUID);
            if (copyPasteUUIDCache != null && copyPasteUUIDCache.equals(copyUUID)) {
                return true;
            } else if (awaitingUpdate && updateTimer < 100) {
                updateTimer++;
                return false;
            } else {
                ClientPacketDistributor.sendToServer(new RequestCopyDataPayload(gadgetUUID, copyUUID));
                awaitingUpdate = true;
                updateTimer = 0;
                return false;
            }
        }
    }

    public static ArrayList<StatePos> getLookupFromUUID(UUID gadgetUUID) {
        return copyPasteLookup.get(gadgetUUID);
    }

    public static UUID getCopyUUID(UUID gadgetUUID) {
        return copyPasteCache.get(gadgetUUID);
    }
}
