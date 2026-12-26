package net.bentleybear.abracadabra.mixin;

import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ArmorAbilities;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.BrittleIceBlock;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Brittle Ice doesn't crack under players with Steady Ice boots. */
@Mixin(BrittleIceBlock.class)
public abstract class BrittleIceBlockMixin {

    @Inject(method = "shouldEntityIncreaseCracking", at = @At("HEAD"), cancellable = true)
    private void abracadabra$steadyIce(Entity entity, BlockPos pos, ServerLevel level, CallbackInfoReturnable<Boolean> info) {
        if (ArmorAbilities.onBoots(entity, Ability.STEADY_ICE)) info.setReturnValue(false);
    }
}
