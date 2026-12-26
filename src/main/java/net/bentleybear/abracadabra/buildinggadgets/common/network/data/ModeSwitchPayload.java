package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record ModeSwitchPayload(boolean rotate, Identifier modeId) implements CustomPacketPayload {
    public static final Type<ModeSwitchPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "mode_switch_payload"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ModeSwitchPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, ModeSwitchPayload::rotate, Identifier.STREAM_CODEC, ModeSwitchPayload::modeId, ModeSwitchPayload::new
    );

    @Override
    public Type<ModeSwitchPayload> type() {
        return TYPE;
    }
}
