package net.bentleybear.abracadabra.item;

import net.neoforged.neoforge.common.Tags;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.bentleybear.abracadabra.fluid.ModFluids;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

/** Carrying a time crystal now and then speeds you up or slows you down. Time Protection stops it.
 * Dropped into a source of experience, one turns it into Time Fluid. */
public class TimeCrystalItem extends Item {

    private static final float CHANCE = 0.005F;

    public TimeCrystalItem(Properties properties) {
        super(properties);
    }

    /** Whether a Time Protection chestplate shields this entity from time effects. */
    public static boolean isProtected(LivingEntity entity) {
        return ModAbilities.isOn(entity.getItemBySlot(EquipmentSlot.CHEST), Ability.TIME_PROTECTION);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (level.getRandom().nextFloat() < CHANCE && owner instanceof LivingEntity entity) distort(level, entity);
    }

    /** Uses up one crystal and one source of any mod's experience. */
    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || !entity.isAlive()) return false;
        BlockPos pos = entity.blockPosition();
        // Only the fluid itself, not a block with fluid in it.
        if (!(level.getBlockState(pos).getBlock() instanceof LiquidBlock) || !level.getFluidState(pos).isSource()
                || !level.getFluidState(pos).is(Tags.Fluids.EXPERIENCE)) return false;
        level.setBlockAndUpdate(pos, ModFluids.TIME_FLUID.block().get().defaultBlockState());
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 15, 0.3, 0.2, 0.3, 0.02);
        ItemStack left = stack.copyWithCount(stack.getCount() - 1);
        if (left.isEmpty()) entity.discard();
        else entity.setItem(left);
        return left.isEmpty();
    }

    /** Speeds an entity up or slows it down for five seconds, never both at once. */
    public static void distort(ServerLevel level, LivingEntity entity) {
        if (isProtected(entity) || entity.hasEffect(MobEffects.SPEED) || entity.hasEffect(MobEffects.SLOWNESS)) return;
        entity.addEffect(new MobEffectInstance(level.getRandom().nextBoolean() ? MobEffects.SPEED : MobEffects.SLOWNESS, 100, 4, false, false));
    }
}
