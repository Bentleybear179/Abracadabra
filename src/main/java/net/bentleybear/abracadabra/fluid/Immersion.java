package net.bentleybear.abracadabra.fluid;

import java.util.List;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.registry.ModCrystals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import org.jspecify.annotations.Nullable;

/**
 * An item dropped into a source of some fluid changes. It takes one of the item and the whole source.
 *
 * @param result what the item turns into, if anything
 * @param left   the fluid that is there afterwards, if any
 */
public record Immersion(Item item, TagKey<Fluid> fluid, @Nullable Item result, ModFluids.@Nullable Definition left) {

    private static @Nullable List<Immersion> all;

    /** JEI shows these too. */
    public static List<Immersion> all() {
        if (all == null) {
            all = List.of(new Immersion(ModAbilities.TIME_CRYSTAL.get(), Tags.Fluids.EXPERIENCE, null, ModFluids.TIME_FLUID),
                    new Immersion(Items.BUDDING_AMETHYST, Tags.Fluids.EXPERIENCE, ModCrystals.BUDDING_TIME_CRYSTAL.get().asItem(), null));
        }
        return all;
    }

    private void happen(ServerLevel level, BlockPos pos, ItemEntity entity) {
        level.setBlockAndUpdate(pos, left == null ? Blocks.AIR.defaultBlockState() : left.block().get().defaultBlockState());
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 15, 0.3, 0.2, 0.3, 0.02);
        if (result != null) {
            ItemEntity made = new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(), new ItemStack(result));
            made.setDefaultPickUpDelay();
            level.addFreshEntity(made);
        }
        ItemStack rest = entity.getItem().copyWithCount(entity.getItem().getCount() - 1);
        if (rest.isEmpty()) entity.discard();
        else entity.setItem(rest);
    }

    @EventBusSubscriber(modid = Abracadabra.MODID)
    static final class Events {

        private Events() {
        }

        @SubscribeEvent
        static void onItemTick(EntityTickEvent.Pre event) {
            if (!(event.getEntity() instanceof ItemEntity entity) || !(entity.level() instanceof ServerLevel level) || !entity.isAlive()) return;
            for (Immersion immersion : all()) {
                if (!entity.getItem().is(immersion.item)) continue;
                BlockPos pos = entity.blockPosition();
                // Only the fluid itself, not a block with fluid in it.
                if (!(level.getBlockState(pos).getBlock() instanceof LiquidBlock) || !level.getFluidState(pos).isSource()
                        || !level.getFluidState(pos).is(immersion.fluid)) continue;
                immersion.happen(level, pos, entity);
                if (!entity.isAlive()) event.setCanceled(true);
                return;
            }
        }
    }
}
