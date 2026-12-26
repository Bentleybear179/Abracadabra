package net.bentleybear.abracadabra.furnace;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Makes a furnace look like a pumpkin or a present. It isn't used up. */
public class FurnaceSkinItem extends FurnaceToolItem {

    private final TierFurnaceBlock.Skin skin;

    FurnaceSkinItem(TierFurnaceBlock.Skin skin, Properties properties) {
        super(properties);
        this.skin = skin;
    }

    @Override
    boolean works(Level level, BlockPos pos, Player player, ItemStack stack) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof TierFurnaceBlock && state.getValue(TierFurnaceBlock.SKIN) != skin && !player.isSecondaryUseActive();
    }

    @Override
    void use(ServerLevel level, BlockPos pos, Player player, ItemStack stack) {
        level.setBlockAndUpdate(pos, level.getBlockState(pos).setValue(TierFurnaceBlock.SKIN, skin));
        level.playSound(null, pos, SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 0.7F, 1.0F);
    }

    @Override
    int helpLines() {
        return 3;
    }
}
