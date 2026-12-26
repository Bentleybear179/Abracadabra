package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record SendCopyDataPayload(UUID gadgetUUID, UUID copyUUID, CompoundTag tag) implements CustomPacketPayload {
    public static final Type<SendCopyDataPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "send_copy_data_payload"));
    public static final StreamCodec<FriendlyByteBuf, SendCopyDataPayload> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC,
        SendCopyDataPayload::gadgetUUID,
        UUIDUtil.STREAM_CODEC,
        SendCopyDataPayload::copyUUID,
        ByteBufCodecs.COMPOUND_TAG,
        SendCopyDataPayload::tag,
        SendCopyDataPayload::new
    );

    @Override
    public Type<SendCopyDataPayload> type() {
        return TYPE;
    }
}
