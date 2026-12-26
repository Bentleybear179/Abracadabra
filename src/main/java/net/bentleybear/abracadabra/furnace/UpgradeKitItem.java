package net.bentleybear.abracadabra.furnace;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jspecify.annotations.Nullable;

/** Turns a placed furnace into the next tier. It keeps what is in it, its settings and the way it faces. */
public class UpgradeKitItem extends FurnaceToolItem {

    /** Null for the stone furnace. */
    public final @Nullable FurnaceTier from;
    public final FurnaceTier to;

    UpgradeKitItem(@Nullable FurnaceTier from, FurnaceTier to, Properties properties) {
        super(properties);
        this.from = from;
        this.to = to;
    }

    public Block from() {
        return from == null ? Blocks.FURNACE : Furnaces.block(from);
    }

    @Override
    boolean works(Level level, BlockPos pos, Player player, ItemStack stack) {
        return level.getBlockState(pos).is(from());
    }

    @Override
    void use(ServerLevel level, BlockPos pos, Player player, ItemStack stack) {
        BlockState old = level.getBlockState(pos);
        if (level.getBlockEntity(pos) instanceof FurnaceBlockEntity stone) {
            // Take the items out first, or they would drop.
            ItemStack[] items = {stone.removeItemNoUpdate(0), stone.removeItemNoUpdate(1), stone.removeItemNoUpdate(2)};
            level.setBlockAndUpdate(pos, Furnaces.block(to).defaultBlockState().setValue(TierFurnaceBlock.FACING, old.getValue(FurnaceBlock.FACING)));
            if (level.getBlockEntity(pos) instanceof TierFurnaceEntity furnace) {
                for (int i = 0; i < items.length; i++) furnace.setItem(i, items[i]);
                furnace.setOwner(player);
            }
        } else {
            level.setBlockAndUpdate(pos, Furnaces.block(to).withPropertiesOf(old));
        }
        level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.7F, 1.2F);
        stack.consume(1, player);
    }

    /** They all work the same way. */
    @Override
    String helpKey() {
        return "tooltip.abracadabra.furnace_upgrade";
    }
}
