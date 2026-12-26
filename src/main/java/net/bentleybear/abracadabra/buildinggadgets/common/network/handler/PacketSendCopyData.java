package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendCopyDataPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetDataClient;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.util.ArrayList;
import java.util.UUID;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketSendCopyData {
    public static final PacketSendCopyData INSTANCE = new PacketSendCopyData();

    public static PacketSendCopyData get() {
        return INSTANCE;
    }

    public void handle(SendCopyDataPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            UUID gadgetUUID = payload.gadgetUUID();
            UUID copyUUID = payload.copyUUID();
            ArrayList<StatePos> statePosList = GadgetData.statePosListFromNBTMapArray(payload.tag());
            GadgetDataClient.updateLookupFromNBT(gadgetUUID, copyUUID, statePosList);
        });
    }
}
