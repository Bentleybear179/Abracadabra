package net.bentleybear.abracadabra.gadget;

import org.jspecify.annotations.Nullable;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.ItemAccessResourceHandler;
import net.neoforged.neoforge.fluids.FluidInstance;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.component.DataComponentGetter;
import net.bentleybear.abracadabra.fluid.ModFluids;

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
 * the same block doubles the speed and adds a little time, up to 256 times. Runs on Time Fluid, from
 * a source block, a bucket or another mod's tank.
 */
public class TimeWandItem extends Item {

    /** In millibuckets, like all amounts here. */
    public static final int CAPACITY = 8000;
    /** What a new wand holds, thanks to the crystal in it. About enough to speed one block up all the way. */
    static final int NEW = FluidInstance.BUCKET_VOLUME;

    public TimeWandItem(Properties properties) {
        super(properties);
    }

    public static int fluid(ItemStack wand) {
        return fluid((DataComponentGetter) wand);
    }

    private static int fluid(DataComponentGetter wand) {
        // Older wands ran on charge, 512 per Time Crystal. A crystal makes a bucket now.
        Integer charge = wand.get(Gadgets.TIME_CHARGE.get());
        return charge != null ? Math.min(CAPACITY, charge * 2) : wand.getOrDefault(Gadgets.TIME_FLUID.get(), 0);
    }

    private static void setFluid(ItemStack wand, int amount) {
        wand.remove(Gadgets.TIME_CHARGE.get());
        wand.set(Gadgets.TIME_FLUID.get(), amount);
    }

    /** Lets tanks and the like fill the wand, but not empty it. */
    static class Tank extends ItemAccessResourceHandler<FluidResource> {

        Tank(ItemAccess access) {
            super(access, 1);
        }

        @Override
        protected FluidResource getResourceFrom(ItemResource wand, int index) {
            return getAmountFrom(wand, index) == 0 ? FluidResource.EMPTY : FluidResource.of(ModFluids.TIME_FLUID.fluid().get());
        }

        @Override
        protected int getAmountFrom(ItemResource wand, int index) {
            return wand.is(Gadgets.TIME_WAND.get()) ? fluid(wand) : 0;
        }

        @Override
        protected ItemResource update(ItemResource wand, int index, FluidResource fluid, int amount) {
            return wand.without(Gadgets.TIME_CHARGE.get()).with(Gadgets.TIME_FLUID.get(), amount);
        }

        @Override
        public boolean isValid(int index, FluidResource fluid) {
            return itemAccess.getResource().is(Gadgets.TIME_WAND.get()) && fluid.is(ModFluids.TIME_FLUID.fluid().get());
        }

        @Override
        protected int getCapacity(int index, FluidResource fluid) {
            return CAPACITY;
        }

        @Override
        public int extract(int index, FluidResource fluid, int amount, TransactionContext transaction) {
            return 0;
        }
    }

    /** Take in the source of Time Fluid the player looks at. Null if there is none. */
    private static @Nullable InteractionResult pickUp(Level level, Player player, ItemStack wand) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (hit.getType() != HitResult.Type.BLOCK || !state.is(ModFluids.TIME_FLUID.block().get()) || !level.getFluidState(pos).isSource()) return null;
        if (fluid(wand) + FluidInstance.BUCKET_VOLUME > CAPACITY || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos.relative(hit.getDirection()), hit.getDirection(), wand)) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            ((LiquidBlock) state.getBlock()).pickupBlock(player, level, pos, state);
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
            setFluid(wand, fluid(wand) + FluidInstance.BUCKET_VOLUME);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        InteractionResult pickedUp = pickUp(level, player, player.getItemInHand(hand));
        return pickedUp != null ? pickedUp : InteractionResult.PASS;
    }

    /** Before the block's own reaction, so that it works on a furnace without opening it. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack wand, UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        // The click goes through fluids to the block behind, but means the fluid.
        InteractionResult pickedUp = pickUp(context.getLevel(), player, wand);
        if (pickedUp != null) return pickedUp;
        if (!(context.getLevel() instanceof ServerLevel level)) {
            BlockState state = context.getLevel().getBlockState(pos);
            return state.isRandomlyTicking() || state.hasBlockEntity() ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!TimeAccelerator.canSpeedUp(level, pos)) return InteractionResult.PASS;
        if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;

        TimeAccelerator running = level.getEntitiesOfClass(TimeAccelerator.class, new AABB(pos)).stream().findFirst().orElse(null);
        int step = running == null ? 1 : running.step() + 1;
        if (step > TimeAccelerator.MAX_STEP) return InteractionResult.FAIL;
        int cost = 2 << step;
        if (!player.hasInfiniteMaterials()) {
            if (fluid(wand) < cost) {
                player.sendOverlayMessage(Component.translatable("message.abracadabra.time_wand_empty"));
                return InteractionResult.FAIL;
            }
            setFluid(wand, fluid(wand) - cost);
        }
        if (running == null) {
            level.addFreshEntity(new TimeAccelerator(level, pos));
        } else {
            running.speedUp();
        }
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), SoundSource.PLAYERS, 1.0F, 0.6F + step * 0.15F);
        return InteractionResult.SUCCESS;
    }

    /** A bucket of Time Fluid can be poured in from the cursor. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot slot, ClickAction clickAction, Player player, SlotAccess carriedItem) {
        if (clickAction != ClickAction.SECONDARY || !other.is(ModFluids.TIME_FLUID.bucket().get()) || !slot.allowModification(player)) return false;
        if (fluid(self) + FluidInstance.BUCKET_VOLUME > CAPACITY) return true;
        setFluid(self, fluid(self) + FluidInstance.BUCKET_VOLUME);
        carriedItem.set(new ItemStack(Items.BUCKET));
        player.playSound(SoundEvents.BUCKET_EMPTY, 0.8F, 1.0F);
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.clamp(Math.round(13.0F * fluid(stack) / CAPACITY), 0, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x54E028;
    }
}
