package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record RotatePayload() implements CustomPacketPayload {
    public static final RotatePayload INSTANCE = new RotatePayload();
    public static final Type<RotatePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "rotate_payload"));
    public static final StreamCodec<ByteBuf, RotatePayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<RotatePayload> type() {
        return TYPE;
    }
}
