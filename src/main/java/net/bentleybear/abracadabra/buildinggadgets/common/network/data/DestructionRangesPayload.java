package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record DestructionRangesPayload(int left, int right, int up, int down, int depth) implements CustomPacketPayload {
    public static final Type<DestructionRangesPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "destruction_ranges_payload"));
    public static final StreamCodec<FriendlyByteBuf, DestructionRangesPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT,
        DestructionRangesPayload::left,
        ByteBufCodecs.INT,
        DestructionRangesPayload::right,
        ByteBufCodecs.INT,
        DestructionRangesPayload::up,
        ByteBufCodecs.INT,
        DestructionRangesPayload::down,
        ByteBufCodecs.INT,
        DestructionRangesPayload::depth,
        DestructionRangesPayload::new
    );

    @Override
    public Type<DestructionRangesPayload> type() {
        return TYPE;
    }
}
