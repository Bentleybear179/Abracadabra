package net.bentleybear.abracadabra.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

import org.jspecify.annotations.Nullable;

/** Moves items lying around into the container it sits on. */
class ItemCollectorEntity extends MachineBlockEntity {

    ItemCollectorEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private @Nullable ResourceHandler<ItemResource> container() {
        return level.getCapability(Capabilities.Item.BLOCK, worldPosition.relative(facing()), facing().getOpposite());
    }

    @Override
    protected int status() {
        return container() == null ? 0 : 1;
    }

    @Override
    protected int run(ServerLevel level) {
        finishRound();
        ResourceHandler<ItemResource> container = container();
        if (container == null) return 0;
        int moved = 0;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area())) {
            ItemStack stack = item.getItem();
            // Other mods mark items that magnets should leave alone.
            if (!item.isAlive() || stack.isEmpty() || !allows(stack) || item.getPersistentData().getBooleanOr("PreventRemoteMovement", false)
                    || isSet(MachineSetting.PICKUP_DELAY) && item.hasPickUpDelay()) {
                continue;
            }
            ItemStack rest = ItemUtil.insertItemReturnRemaining(container, stack.copy(), false, null);
            if (rest.getCount() == stack.getCount()) continue;
            moved++;
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, item.getX(), item.getY() + 0.2, item.getZ(), 4, 0.1, 0.1, 0.1, 0.02);
            if (rest.isEmpty()) {
                item.discard();
            } else {
                item.setItem(rest);
            }
        }
        return moved;
    }
}
