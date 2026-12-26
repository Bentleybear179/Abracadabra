package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record ToggleSettingPayload(String setting) implements CustomPacketPayload {
    public static final Type<ToggleSettingPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "toggle_setting_payload"));
    public static final StreamCodec<FriendlyByteBuf, ToggleSettingPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, ToggleSettingPayload::setting, ToggleSettingPayload::new
    );

    @Override
    public Type<ToggleSettingPayload> type() {
        return TYPE;
    }
}
