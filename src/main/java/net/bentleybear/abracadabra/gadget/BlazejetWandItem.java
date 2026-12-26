package net.bentleybear.abracadabra.gadget;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Launches you the way you look. */
public class BlazejetWandItem extends WandItem {

    private static final int COOLDOWN = 20;

    public BlazejetWandItem(Properties properties) {
        super(properties, "wand_strength", 1, 2, 3, 4);
    }

    @Override
    InteractionResult cast(Level level, Player player, ItemStack wand) {
        if (level instanceof ServerLevel) {
            player.setDeltaMovement(player.getLookAngle().scale(1.0 + setting(wand) * 0.5));
            player.syncVelocity = true;
            player.resetFallDistance();
            level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.5F, 0.5F);
        }
        player.getCooldowns().addCooldown(wand, COOLDOWN);
        return InteractionResult.SUCCESS;
    }
}
