package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record CutPayload() implements CustomPacketPayload {
    public static final CutPayload INSTANCE = new CutPayload();
    public static final Type<CutPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "cut_payload"));
    public static final StreamCodec<ByteBuf, CutPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<CutPayload> type() {
        return TYPE;
    }
}
