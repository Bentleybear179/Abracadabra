package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record RelativePastePayload(BlockPos relativePos) implements CustomPacketPayload {
    public static final Type<RelativePastePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "relative_paste_payload"));
    public static final StreamCodec<FriendlyByteBuf, RelativePastePayload> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, RelativePastePayload::relativePos, RelativePastePayload::new
    );

    @Override
    public Type<RelativePastePayload> type() {
        return TYPE;
    }
}
