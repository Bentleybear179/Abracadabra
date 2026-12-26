package net.bentleybear.abracadabra.mixin;

import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ArmorAbilities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sculk Sensors and Shriekers feel whoever stands right on them without a vibration, so Vibration Dampening stops that too. */
@Mixin({SculkSensorBlock.class, SculkShriekerBlock.class})
public abstract class SculkStepMixin {

    @Inject(method = "stepOn", at = @At("HEAD"), cancellable = true)
    private void abracadabra$dampenStep(Level level, BlockPos pos, BlockState onState, Entity entity, CallbackInfo info) {
        if (ArmorAbilities.onBoots(entity, Ability.VIBRATION_DAMPENING)) info.cancel();
    }
}
