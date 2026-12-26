package net.bentleybear.abracadabra.gadget;

import java.util.Map;

import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Wears out, and is repaired by throwing it into lava, which turns to obsidian. */
public class BlazejetWandItem extends WandItem {

    private static final int REPAIR_TICKS = 80;
    private static final String TICKS = "abracadabra:lava_repair_ticks";
    private static final String LAVA = "abracadabra:lava_repair_pos";

    static final Map<Ability, Integer> ABILITIES = Map.of(Ability.LAVA_REPAIR, 1, Ability.AIR_BURST, 2);

    public BlazejetWandItem(Properties properties) {
        super(properties, 0, ABILITIES);
    }

    private static boolean isLavaSource(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.LAVA) && level.getFluidState(pos).isSource();
    }

    /** Slowly rises out of the lava, and is as good as new four seconds later if the lava is still there. */
    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Level level = entity.level();
        CompoundTag data = entity.getPersistentData();
        if (!stack.isDamaged() || !ModAbilities.isOn(stack, Ability.LAVA_REPAIR)) {
            data.remove(TICKS);
            return false;
        }
        if (data.getIntOr(TICKS, 0) == 0) {
            if (!isLavaSource(level, entity.blockPosition())) return false;
            data.putLong(LAVA, entity.blockPosition().asLong());
        }
        BlockPos lava = BlockPos.of(data.getLongOr(LAVA, 0));
        if (!isLavaSource(level, lava)) {
            data.remove(TICKS);
            return false;
        }
        int ticks = data.getIntOr(TICKS, 0) + 1;
        data.putInt(TICKS, ticks);
        entity.setPickUpDelay(10);
        entity.setDeltaMovement(new Vec3(0, entity.getY() < lava.getY() + 2 ? 0.05 : 0.005, 0));
        if (!(level instanceof ServerLevel serverLevel)) return false;
        serverLevel.sendParticles(ParticleTypes.FLAME, lava.getX() + 0.5, lava.getY() + 1, lava.getZ() + 0.5, 1, 0.3, 0, 0.3, 0.02);
        if (ticks < REPAIR_TICKS) return false;
        data.remove(TICKS);
        level.setBlockAndUpdate(lava, Blocks.OBSIDIAN.defaultBlockState());
        level.playSound(null, lava, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
        ItemStack repaired = stack.copy();
        repaired.setDamageValue(0);
        entity.setItem(repaired);
        return false;
    }
}
