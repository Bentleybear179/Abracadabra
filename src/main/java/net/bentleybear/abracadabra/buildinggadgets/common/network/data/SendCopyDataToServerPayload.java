package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record SendCopyDataToServerPayload(CompoundTag compoundTag) implements CustomPacketPayload {
    public static final Type<SendCopyDataToServerPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(Abracadabra.MODID, "send_copy_data_to_server_payload")
    );
    public static final StreamCodec<FriendlyByteBuf, SendCopyDataToServerPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.COMPOUND_TAG, SendCopyDataToServerPayload::compoundTag, SendCopyDataToServerPayload::new
    );

    @Override
    public Type<SendCopyDataToServerPayload> type() {
        return TYPE;
    }
}
