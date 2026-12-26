package net.bentleybear.abracadabra.furnace;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Goes in one of a furnace's augment slots, on its screen or by right-clicking the furnace. */
public class AugmentItem extends FurnaceToolItem {

    public final Augment augment;

    AugmentItem(Augment augment, Properties properties) {
        super(properties);
        this.augment = augment;
    }

    /** With one like it already in there, or while sneaking, the furnace just opens. */
    @Override
    boolean works(Level level, BlockPos pos, Player player, ItemStack stack) {
        if (player.isSecondaryUseActive() || !(level.getBlockState(pos).getBlock() instanceof TierFurnaceBlock)) return false;
        // The client doesn't know what is in it; the server's answer counts.
        return level.isClientSide() || level.getBlockEntity(pos) instanceof TierFurnaceEntity furnace && !furnace.getItem(augment.slot).is(this);
    }

    @Override
    void use(ServerLevel level, BlockPos pos, Player player, ItemStack stack) {
        if (!(level.getBlockEntity(pos) instanceof TierFurnaceEntity furnace)) return;
        ItemStack old = furnace.getItem(augment.slot);
        furnace.setItem(augment.slot, stack.copyWithCount(1));
        stack.consume(1, player);
        if (!old.isEmpty()) player.getInventory().placeItemBackInInventory(old, Prediction.SERVER_ONLY);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.05F, 1.0F);
    }

    @Override
    int helpLines() {
        return 3;
    }
}
