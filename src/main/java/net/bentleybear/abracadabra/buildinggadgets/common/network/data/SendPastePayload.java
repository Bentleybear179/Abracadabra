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

public record SendPastePayload(UUID copyUUID, CompoundTag tag) implements CustomPacketPayload {
    public static final Type<SendPastePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "send_paste_payload"));
    public static final StreamCodec<FriendlyByteBuf, SendPastePayload> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC, SendPastePayload::copyUUID, ByteBufCodecs.COMPOUND_TAG, SendPastePayload::tag, SendPastePayload::new
    );

    @Override
    public Type<SendPastePayload> type() {
        return TYPE;
    }
}
