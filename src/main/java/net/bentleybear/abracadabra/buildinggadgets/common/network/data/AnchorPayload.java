package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record AnchorPayload() implements CustomPacketPayload {
    public static final AnchorPayload INSTANCE = new AnchorPayload();
    public static final Type<AnchorPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "anchor_payload"));
    public static final StreamCodec<ByteBuf, AnchorPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<AnchorPayload> type() {
        return TYPE;
    }
}
