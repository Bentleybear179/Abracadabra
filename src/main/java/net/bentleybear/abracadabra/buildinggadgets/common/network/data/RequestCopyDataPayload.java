package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record RequestCopyDataPayload(UUID gadgetUUID, UUID copyUUID) implements CustomPacketPayload {
    public static final Type<RequestCopyDataPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "request_copy_data"));
    public static final StreamCodec<FriendlyByteBuf, RequestCopyDataPayload> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC, RequestCopyDataPayload::gadgetUUID, UUIDUtil.STREAM_CODEC, RequestCopyDataPayload::copyUUID, RequestCopyDataPayload::new
    );

    @Override
    public Type<RequestCopyDataPayload> type() {
        return TYPE;
    }
}
