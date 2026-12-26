package net.bentleybear.abracadabra.buildinggadgets.util;

import net.bentleybear.abracadabra.buildinggadgets.setup.Config;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class VectorHelper {
    public static BlockHitResult getLookingAt(Player player, ItemStack tool) {
        return getLookingAt(player, GadgetNBT.shouldRayTraceFluid(tool) ? Fluid.ANY : Fluid.NONE);
    }

    public static BlockHitResult getLookingAt(Player player, boolean shouldRayTrace) {
        return getLookingAt(player, shouldRayTrace ? Fluid.ANY : Fluid.NONE);
    }

    public static BlockHitResult getLookingAt(Player player, Fluid rayTraceFluid) {
        double rayTraceRange = Config.RAYTRACE_RANGE.get().intValue();
        HitResult result = player.pick(rayTraceRange, 0.0F, rayTraceFluid != Fluid.NONE);
        return (BlockHitResult)result;
    }
}
