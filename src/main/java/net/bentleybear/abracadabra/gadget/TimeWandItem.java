package net.bentleybear.abracadabra.gadget;

import net.bentleybear.abracadabra.ability.ModAbilities;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Speeds up a block for 30 seconds: crops and saplings, furnaces and other machines. Each click on
 * the same block doubles the speed and adds a little time, up to 256 times. Runs on time: right-click
 * it in an inventory with a Time Crystal to charge it.
 */
public class TimeWandItem extends Item {

    public static final int CAPACITY = 2048;
    /** How much one Time Crystal gives. */
    public static final int CRYSTAL = 512;

    public TimeWandItem(Properties properties) {
        super(properties);
    }

    public static int charge(ItemStack wand) {
        return wand.getOrDefault(Gadgets.TIME_CHARGE.get(), 0);
    }

    /** Before the block's own reaction, so that it works on a furnace without opening it. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack wand, UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel level)) {
            BlockState state = context.getLevel().getBlockState(pos);
            return state.isRandomlyTicking() || state.hasBlockEntity() ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!TimeAccelerator.canSpeedUp(level, pos)) return InteractionResult.PASS;
        if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;

        TimeAccelerator running = level.getEntitiesOfClass(TimeAccelerator.class, new AABB(pos)).stream().findFirst().orElse(null);
        int step = running == null ? 1 : running.step() + 1;
        if (step > TimeAccelerator.MAX_STEP) return InteractionResult.FAIL;
        int cost = 1 << step;
        if (!player.hasInfiniteMaterials()) {
            if (charge(wand) < cost) {
                player.sendOverlayMessage(Component.translatable("message.abracadabra.time_wand_empty"));
                return InteractionResult.FAIL;
            }
            wand.set(Gadgets.TIME_CHARGE.get(), charge(wand) - cost);
        }
        if (running == null) {
            level.addFreshEntity(new TimeAccelerator(level, pos));
        } else {
            running.speedUp();
        }
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), SoundSource.PLAYERS, 1.0F, 0.6F + step * 0.15F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot slot, ClickAction clickAction, Player player, SlotAccess carriedItem) {
        if (clickAction != ClickAction.SECONDARY || !other.is(ModAbilities.TIME_CRYSTAL.get()) || !slot.allowModification(player)) return false;
        if (charge(self) >= CAPACITY) return true;
        self.set(Gadgets.TIME_CHARGE.get(), Math.min(CAPACITY, charge(self) + CRYSTAL));
        other.shrink(1);
        player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.0F);
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.clamp(Math.round(13.0F * charge(stack) / CAPACITY), 0, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x54E028;
    }
}
