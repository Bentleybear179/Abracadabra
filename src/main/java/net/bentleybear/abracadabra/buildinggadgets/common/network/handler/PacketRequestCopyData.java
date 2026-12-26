package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerTickHandler;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RequestCopyDataPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendCopyDataPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketRequestCopyData {
    public static final PacketRequestCopyData INSTANCE = new PacketRequestCopyData();

    public static PacketRequestCopyData get() {
        return INSTANCE;
    }

    public void handle(RequestCopyDataPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!ServerTickHandler.gadgetWorking(payload.gadgetUUID())) {
                ServerPlayer player = (ServerPlayer)context.player();
                GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(player.level().getServer()).overworld());
                CompoundTag tag = bg2Data.getCopyPasteListAsNBTMap(payload.gadgetUUID(), false);
                player.connection.send(new SendCopyDataPayload(payload.gadgetUUID(), payload.copyUUID(), tag));
            }
        });
    }
}
