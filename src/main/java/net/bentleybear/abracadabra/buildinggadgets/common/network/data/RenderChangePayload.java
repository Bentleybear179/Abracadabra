package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record RenderChangePayload(byte renderType) implements CustomPacketPayload {
    public static final Type<RenderChangePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "render_change_payload"));
    public static final StreamCodec<ByteBuf, RenderChangePayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BYTE, RenderChangePayload::renderType, RenderChangePayload::new
    );

    @Override
    public Type<RenderChangePayload> type() {
        return TYPE;
    }
}
