package net.bentleybear.abracadabra.mixin;

import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ArmorAbilities;
import net.bentleybear.abracadabra.ability.PhaseAbility;

import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Players with Phase leggings don't suffocate in walls, and ones with Vibration Dampening boots make no vibrations. */
@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "isInWall", at = @At("HEAD"), cancellable = true)
    private void abracadabra$phase(CallbackInfoReturnable<Boolean> info) {
        if (PhaseAbility.isPhasing((Entity) (Object) this)) info.setReturnValue(false);
    }

    @Inject(method = "dampensVibrations", at = @At("HEAD"), cancellable = true)
    private void abracadabra$dampenVibrations(CallbackInfoReturnable<Boolean> info) {
        if (ArmorAbilities.onBoots((Entity) (Object) this, Ability.VIBRATION_DAMPENING)) info.setReturnValue(true);
    }
}
