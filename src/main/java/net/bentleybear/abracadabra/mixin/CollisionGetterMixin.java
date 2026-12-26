package net.bentleybear.abracadabra.mixin;

import java.util.ArrayList;
import java.util.List;

import net.bentleybear.abracadabra.ability.PhaseAbility;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Players with Phase leggings don't collide with walls. */
@Mixin(CollisionGetter.class)
public interface CollisionGetterMixin {

    @Inject(method = "getBlockCollisionsFromContext", at = @At("RETURN"), cancellable = true)
    private void abracadabra$phase(CollisionContext source, AABB box, CallbackInfoReturnable<Iterable<VoxelShape>> info) {
        if (!(source instanceof EntityCollisionContext context) || context.getEntity() == null || !PhaseAbility.isPhasing(context.getEntity())) return;
        List<VoxelShape> solid = new ArrayList<>();
        for (VoxelShape shape : info.getReturnValue()) {
            if (PhaseAbility.isSolid((CollisionGetter) this, context.getEntity(), shape)) solid.add(shape);
        }
        info.setReturnValue(solid);
    }

    /** Otherwise the client pushes the player back out of the wall. */
    @Inject(method = "collidesWithSuffocatingBlock", at = @At("HEAD"), cancellable = true)
    private void abracadabra$phaseDontPushOut(Entity source, AABB box, CallbackInfoReturnable<Boolean> info) {
        if (PhaseAbility.isPhasing(source)) info.setReturnValue(false);
    }
}
