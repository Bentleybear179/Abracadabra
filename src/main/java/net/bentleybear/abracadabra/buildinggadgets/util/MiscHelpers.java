package net.bentleybear.abracadabra.buildinggadgets.util;

import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public class MiscHelpers {
    public static void playSound(ServerPlayer player, Holder<SoundEvent> soundEventHolder) {
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        ClientboundSoundPacket packet = new ClientboundSoundPacket(soundEventHolder, SoundSource.MASTER, x, y, z, 1.0F, 1.0F, 1L);
        player.connection.send(packet);
    }
}
