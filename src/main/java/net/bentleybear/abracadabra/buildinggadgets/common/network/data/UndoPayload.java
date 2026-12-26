package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record UndoPayload() implements CustomPacketPayload {
    public static final UndoPayload INSTANCE = new UndoPayload();
    public static final Type<UndoPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "undo_payload"));
    public static final StreamCodec<ByteBuf, UndoPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<UndoPayload> type() {
        return TYPE;
    }
}
