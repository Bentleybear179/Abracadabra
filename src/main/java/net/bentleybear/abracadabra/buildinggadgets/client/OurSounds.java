package net.bentleybear.abracadabra.buildinggadgets.client;

import net.minecraft.core.Holder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

public interface OurSounds {
    static void playSound(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(sound), pitch, 0.25F));
    }

    static void playSound(SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(sound), 1.0F, 0.25F));
    }
}
