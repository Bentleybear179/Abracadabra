package net.bentleybear.abracadabra.buildinggadgets.common.network.data;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record UpdateTemplateManagerPayload(BlockPos blockPos, int mode, String templateName) implements CustomPacketPayload {
    public static final Type<UpdateTemplateManagerPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(Abracadabra.MODID, "update_template_manager_payload")
    );
    public static final StreamCodec<FriendlyByteBuf, UpdateTemplateManagerPayload> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC,
        UpdateTemplateManagerPayload::blockPos,
        ByteBufCodecs.INT,
        UpdateTemplateManagerPayload::mode,
        ByteBufCodecs.STRING_UTF8,
        UpdateTemplateManagerPayload::templateName,
        UpdateTemplateManagerPayload::new
    );

    @Override
    public Type<UpdateTemplateManagerPayload> type() {
        return TYPE;
    }
}
