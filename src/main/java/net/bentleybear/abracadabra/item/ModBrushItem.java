package net.bentleybear.abracadabra.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A brush that uncovers suspicious blocks faster. A vanilla brush needs ten
 * strokes; each stroke of this one counts as {@code 1 + bonus}.
 */
public class ModBrushItem extends BrushItem {

    private final int bonus;

    public ModBrushItem(Properties properties, int bonus) {
        super(properties);
        this.bonus = bonus;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        // Same timing and target as vanilla's stroke, which happens in super right after.
        boolean stroke = (getUseDuration(stack, entity) - remaining + 1) % 10 == 5;
        if (stroke && remaining >= 0 && level instanceof ServerLevel && entity instanceof Player player
                && ProjectileUtil.getHitResultOnViewVector(player, EntitySelector.CAN_BE_PICKED, player.blockInteractionRange())
                        instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK
                && level.getBlockEntity(hit.getBlockPos()) instanceof BrushableBlockEntity brushable) {
            brushable.brushCount += bonus; // made public in META-INF/accesstransformer.cfg
        }
        super.onUseTick(level, entity, stack, remaining);
    }
}
