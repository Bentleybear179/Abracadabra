package net.bentleybear.abracadabra.machine;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Right-clicks or left-clicks blocks, the air or mobs, with the item in its slot or an empty hand. */
class ClickerEntity extends MachineBlockEntity {

    /** Which mob of the area to click next. */
    private int next;

    ClickerEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private MachineTarget target() {
        return MachineTarget.CLICKER.get(get(MachineSetting.CLICK_TARGET));
    }

    private boolean leftClick() {
        return isSet(MachineSetting.CLICK_TYPE);
    }

    @Override
    protected int run(ServerLevel level) {
        if (!target().isEntity()) return super.run(level);
        List<LivingEntity> mobs = level.getEntitiesOfClass(LivingEntity.class, area(), entity -> target().matches(entity) && allows(entity));
        if (next >= mobs.size()) next = 0;
        if (mobs.isEmpty()) {
            finishRound();
            return 0;
        }
        clickEntity(level, mobs.get(next++));
        if (next >= mobs.size()) finishRound();
        return 1;
    }

    private void clickEntity(ServerLevel level, LivingEntity entity) {
        ItemStack stack = getItem(0);
        MachinePlayer player = player(level);
        player.prepare(entity.blockPosition(), look(), stack, isSet(MachineSetting.SNEAK));
        if (leftClick()) {
            player.hitEntity(entity);
        } else {
            player.interactOn(entity, InteractionHand.MAIN_HAND, Vec3.ZERO);
        }
        setItem(0, player.finish(stack, entity.position()));
    }

    @Override
    protected boolean work(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        boolean air = target() == MachineTarget.AIR;
        MachinePlayer player = player(level);
        if (state.isAir() != air || !air && !allows(state) || !level.mayInteract(player, pos)) return false;
        ItemStack stack = getItem(0);
        // Left-clicking the air does nothing, and neither does using an empty hand on it.
        if (air && (leftClick() || stack.isEmpty())) return false;

        Direction look = look();
        player.prepare(pos, look, stack, isSet(MachineSetting.SNEAK));
        if (leftClick()) {
            state.attack(level, pos, player);
            // Like a player's click, this only breaks what breaks instantly.
            if (!level.getBlockState(pos).isAir() && state.getDestroyProgress(player, level, pos) >= 1) player.gameMode.destroyBlock(pos);
        } else if (air || !player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, MachinePlayer.hit(pos, look)).consumesAction()) {
            player.useItemInAir();
        }
        setItem(0, player.finish(stack, Vec3.atCenterOf(pos)));
        return true;
    }
}
