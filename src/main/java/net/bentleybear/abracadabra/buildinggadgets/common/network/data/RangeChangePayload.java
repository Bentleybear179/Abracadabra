package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record RangeChangePayload(int range) implements CustomPacketPayload {
    public static final Type<RangeChangePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "range_change_payload"));
    public static final StreamCodec<ByteBuf, RangeChangePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, RangeChangePayload::range, RangeChangePayload::new
    );

    @Override
    public Type<RangeChangePayload> type() {
        return TYPE;
    }
}
