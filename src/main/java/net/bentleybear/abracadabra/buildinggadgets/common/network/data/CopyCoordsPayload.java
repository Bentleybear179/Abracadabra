package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record CopyCoordsPayload(BlockPos startPos, BlockPos endPos) implements CustomPacketPayload {
    public static final Type<CopyCoordsPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "copy_coords_payload"));
    public static final StreamCodec<FriendlyByteBuf, CopyCoordsPayload> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, CopyCoordsPayload::startPos, BlockPos.STREAM_CODEC, CopyCoordsPayload::endPos, CopyCoordsPayload::new
    );

    @Override
    public Type<CopyCoordsPayload> type() {
        return TYPE;
    }
}
