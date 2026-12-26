package net.bentleybear.abracadabra.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.EmptyResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;

import org.jspecify.annotations.Nullable;

/** Lets hoppers and pipes reach into its owner's inventory, wherever the owner is. Each side opens a different part. */
class PlayerAccessorEntity extends MachineBlockEntity {

    PlayerAccessorEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    boolean mayConfigure(Player player) {
        return isOwner(player);
    }

    private @Nullable ServerPlayer onlineOwner() {
        ServerPlayer player = owner == null || level == null || level.getServer() == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        return player == null || player.isRemoved() || player.isDeadOrDying() || player.isSpectator() ? null : player;
    }

    @Override
    protected int status() {
        return onlineOwner() == null ? 0 : 1;
    }

    /** The part of the inventory behind a side. It is empty while the owner is away. */
    @Nullable ResourceHandler<ItemResource> inventory(@Nullable Direction side) {
        if (side == null) return null;
        return new DelegatingResourceHandler<>(() -> {
            ServerPlayer player = onlineOwner();
            if (player == null) return EmptyResourceHandler.instance();
            PlayerInventoryWrapper inventory = PlayerInventoryWrapper.of(player);
            return switch (get(MachineSetting.values()[MachineSetting.SIDE_DOWN.ordinal() + side.ordinal()])) {
                case 0 -> inventory.getMainSlots();
                case 1 -> inventory.getArmorSlots();
                case 2 -> inventory.getHandSlot(InteractionHand.OFF_HAND);
                default -> EmptyResourceHandler.instance();
            };
        });
    }

    @Override
    protected int run(net.minecraft.server.level.ServerLevel level) {
        return 0;
    }
}
