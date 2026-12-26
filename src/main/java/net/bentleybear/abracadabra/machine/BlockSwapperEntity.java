package net.bentleybear.abracadabra.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.common.Tags;

import org.jspecify.annotations.Nullable;

/** Swaps the blocks or creatures in front of it with those at the swapper it is linked to, even in another dimension. */
class BlockSwapperEntity extends MachineBlockEntity {

    /** The swapper each player clicked first, waiting for the second. */
    private static final Map<Player, GlobalPos> LINKING = new WeakHashMap<>();

    private @Nullable GlobalPos partner;

    BlockSwapperEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // --------------------------------------------------
    // LINKING
    // --------------------------------------------------

    /** Sneak-right-click with an empty hand on one swapper, then on another of the same kind. */
    void link(Player player) {
        GlobalPos here = GlobalPos.of(level.dimension(), worldPosition);
        GlobalPos first = LINKING.remove(player);
        BlockSwapperEntity other = first == null || first.equals(here) ? null : at(first);
        String message;
        if (other == null) {
            LINKING.put(player, here);
            message = "message.abracadabra.swapper_first";
        } else if (other.type != type) {
            message = "message.abracadabra.swapper_different";
        } else {
            unlink();
            other.unlink();
            partner = first;
            other.partner = here;
            setChanged();
            other.setChanged();
            message = "message.abracadabra.swapper_linked";
        }
        player.sendOverlayMessage(Component.translatable(message));
    }

    private void unlink() {
        BlockSwapperEntity other = partner();
        if (other != null) {
            other.partner = null;
            other.setChanged();
        }
        partner = null;
    }

    /** The other one would be left with a link to nothing. */
    @Override
    public void wrenched(ItemStack stack, CompoundTag data) {
        super.wrenched(stack, data);
        unlink();
        data.remove("partner");
    }

    /** The swapper at a place, if that place is loaded and still has one. */
    private @Nullable BlockSwapperEntity at(@Nullable GlobalPos place) {
        ServerLevel there = place == null || level == null || level.getServer() == null ? null : level.getServer().getLevel(place.dimension());
        return there != null && there.isLoaded(place.pos()) && there.getBlockEntity(place.pos()) instanceof BlockSwapperEntity swapper ? swapper : null;
    }

    /** The other swapper, if it is loaded and still linked to this one. */
    private @Nullable BlockSwapperEntity partner() {
        BlockSwapperEntity other = at(partner);
        return other != null && other.partner != null && other.partner.equals(GlobalPos.of(level.dimension(), worldPosition)) ? other : null;
    }

    /** 0 not linked, 1 linked but the other one isn't loaded, 2 ready. */
    @Override
    protected int status() {
        return partner == null ? 0 : partner() == null ? 1 : 2;
    }

    // --------------------------------------------------
    // SWAPPING
    // --------------------------------------------------

    @Override
    protected int run(ServerLevel level) {
        BlockSwapperEntity other = partner();
        finishRound();
        if (other == null) return 0;
        ServerLevel there = (ServerLevel) other.level;
        // Areas that overlap would be swapped with themselves.
        if (there == level && overlaps(other)) return 0;

        List<BlockPos> blocks = new ArrayList<>();
        if (isSet(MachineSetting.SWAP_BLOCKS)) {
            for (int i = 0, size = areaSize(); i < size; i++) {
                BlockPos pos = areaPos(i);
                if (canSwap(level, pos, there, opposite(pos, other), other)) blocks.add(pos);
            }
        }
        MachineTarget target = MachineTarget.SWAPPER.get(get(MachineSetting.SWAP_ENTITIES));
        Vec3 way = Vec3.atLowerCornerOf(other.center()).subtract(Vec3.atLowerCornerOf(center()));
        List<Entity> away = level.getEntitiesOfClass(Entity.class, area(), entity -> canSwap(entity, target) && allows(entity));
        List<Entity> back = there.getEntitiesOfClass(Entity.class, area().move(way), entity -> canSwap(entity, target) && allows(entity));

        int amount = blocks.size() + away.size() + back.size();
        if (amount == 0 || type.isAdvanced() && energy.getAmountAsInt() < amount * ENERGY_COST) return 0;
        swapBlocks(level, blocks, there, other);
        for (Entity entity : away) move(entity, there, way);
        for (Entity entity : back) move(entity, level, way.scale(-1));
        level.playSound(null, worldPosition, SoundEvents.SHULKER_TELEPORT, SoundSource.BLOCKS, 0.33F, 1.0F);
        there.playSound(null, other.worldPosition, SoundEvents.SHULKER_TELEPORT, SoundSource.BLOCKS, 0.33F, 1.0F);
        return amount;
    }

    private boolean overlaps(BlockSwapperEntity other) {
        Vec3 way = Vec3.atLowerCornerOf(other.center()).subtract(Vec3.atLowerCornerOf(center()));
        return area().intersects(area().move(way));
    }

    /** The block at the other end that {@code pos} changes places with. */
    private BlockPos opposite(BlockPos pos, BlockSwapperEntity other) {
        return other.center().offset(pos.subtract(center()));
    }

    private boolean canSwap(ServerLevel level, BlockPos pos, ServerLevel there, BlockPos otherPos, BlockSwapperEntity other) {
        if (!level.isLoaded(pos) || !there.isLoaded(otherPos) || !level.isInWorldBounds(pos) || !there.isInWorldBounds(otherPos)) return false;
        BlockState state = level.getBlockState(pos);
        BlockState otherState = there.getBlockState(otherPos);
        if (state == otherState && level.getBlockEntity(pos) == null && there.getBlockEntity(otherPos) == null) return false;
        return movable(level, pos, state) && movable(there, otherPos, otherState)
                // With a filter, one of the two has to be what it asks for.
                && (!state.isAir() && allows(state) || !otherState.isAir() && allows(otherState));
    }

    private boolean movable(ServerLevel level, BlockPos pos, BlockState state) {
        return state.isAir() || state.getDestroySpeed(level, pos) >= 0 && !state.is(Machines.SWAPPER_DENY)
                && !(level.getBlockEntity(pos) instanceof BlockSwapperEntity) && level.mayInteract(player(level), pos);
    }

    private static boolean canSwap(Entity entity, MachineTarget target) {
        return target.matches(entity) && !entity.isPassenger() && !entity.isMultipartEntity()
                && !(entity instanceof net.neoforged.neoforge.entity.PartEntity<?>)
                && !entity.is(Tags.EntityTypes.TELEPORTING_NOT_SUPPORTED);
    }

    private static void move(Entity entity, ServerLevel to, Vec3 way) {
        entity.teleportTo(to, entity.getX() + way.x, entity.getY() + way.y, entity.getZ() + way.z, Set.of(), entity.getYRot(), entity.getXRot(), false);
    }

    private record Moved(BlockState state, @Nullable CompoundTag data) {
        static Moved read(ServerLevel level, BlockPos pos) {
            BlockEntity entity = level.getBlockEntity(pos);
            return new Moved(level.getBlockState(pos), entity == null ? null : entity.saveCustomOnly(level.registryAccess()));
        }

        /** Put the block down without anything around it noticing yet. */
        void place(ServerLevel level, BlockPos pos) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
            BlockEntity entity = level.getBlockEntity(pos);
            if (data == null || entity == null) return;
            entity.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));
            entity.setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private void swapBlocks(ServerLevel level, List<BlockPos> blocks, ServerLevel there, BlockSwapperEntity other) {
        List<Moved> mine = blocks.stream().map(pos -> Moved.read(level, pos)).toList();
        List<Moved> theirs = blocks.stream().map(pos -> Moved.read(there, opposite(pos, other))).toList();
        // Clear both sides first, so no block entity carries over to the block that replaces it.
        for (BlockPos pos : blocks) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
            there.setBlock(opposite(pos, other), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
        }
        for (int i = 0; i < blocks.size(); i++) {
            theirs.get(i).place(level, blocks.get(i));
            mine.get(i).place(there, opposite(blocks.get(i), other));
        }
        // Now everything is in place: connect fences, drop torches without a wall and so on.
        for (BlockPos pos : blocks) {
            settle(level, pos);
            settle(there, opposite(pos, other));
        }
    }

    private static void settle(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block.updateOrDestroy(state, Block.updateFromNeighbourShapes(state, level, pos), level, pos, Block.UPDATE_ALL);
        level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
        level.getBlockState(pos).updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
        // Water and falling blocks start moving again.
        level.neighborChanged(pos, state.getBlock(), null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("partner", GlobalPos.CODEC, partner);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        partner = input.read("partner", GlobalPos.CODEC).orElse(null);
    }
}
