package net.bentleybear.abracadabra.ability;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Phase leggings: walk through walls, but still stand on the ground. The collision checks
 * themselves are changed in CollisionGetterMixin and EntityMixin.
 */
public final class PhaseAbility {

    private PhaseAbility() {
    }

    /** Blocks that can't be walked through, on top of every unbreakable one. */
    private static final TagKey<Block> DENY =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Abracadabra.MODID, "phase_deny"));

    public static boolean isPhasing(Entity entity) {
        return entity instanceof Player player && ModAbilities.isOn(player.getItemBySlot(EquipmentSlot.LEGS), Ability.PHASE);
    }

    /** Whether a phasing entity still collides with this block shape: the floor, low steps and unbreakable blocks. */
    public static boolean isSolid(BlockGetter level, Entity entity, VoxelShape shape) {
        if (shape.isEmpty()) return false;
        double bottom = shape.min(Direction.Axis.Y);
        double top = shape.max(Direction.Axis.Y);
        double feet = entity.getY();
        if (top <= feet + 0.01) return true;
        // Slabs, carpets and snow are stepped onto instead of walked through.
        if (top - bottom < 1 && top <= feet + 0.6) return true;
        BlockPos pos = BlockPos.containing(shape.min(Direction.Axis.X) + 1.0E-4, bottom + 1.0E-4, shape.min(Direction.Axis.Z) + 1.0E-4);
        BlockState state = level.getBlockState(pos);
        return state.getDestroySpeed(level, pos) < 0 || state.is(DENY);
    }
}
