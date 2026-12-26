package net.bentleybear.abracadabra.buildinggadgets.common.items;

import net.bentleybear.abracadabra.buildinggadgets.api.gadgets.GadgetModes;
import net.bentleybear.abracadabra.buildinggadgets.api.gadgets.GadgetTarget;
import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerTickHandler;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.util.BuildingUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.MagicHelpers;
import net.bentleybear.abracadabra.buildinggadgets.util.Styles;
import net.bentleybear.abracadabra.buildinggadgets.util.VectorHelper;
import net.bentleybear.abracadabra.buildinggadgets.util.context.ItemActionContext;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.BaseMode;
import com.google.common.collect.ImmutableSortedSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities.Energy;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

public abstract class BaseGadget extends Item {
    public BaseGadget(Properties properties) {
        super(properties);
    }

    public abstract int getEnergyMax();

    public abstract int getEnergyCost();

    @Override
    public int getMaxDamage(ItemStack stack) {
        return this.getEnergyMax();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        EnergyHandler energy = stack.getCapability(Energy.ITEM, null);
        return energy == null ? false : energy.getAmountAsInt() < energy.getCapacityAsInt();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        EnergyHandler energy = stack.getCapability(Energy.ITEM, null);
        return energy == null ? 0 : Math.min(13 * energy.getAmountAsInt() / energy.getCapacityAsInt(), 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        EnergyHandler energy = stack.getCapability(Energy.ITEM, null);
        return energy == null
            ? super.getBarColor(stack)
            : Mth.hsvToRgb(Math.max(0.0F, (float)energy.getAmountAsInt() / energy.getCapacityAsInt()) / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
        super.appendHoverText(stack, context, display, tooltip, flagIn);
        boolean sneakPressed = flagIn.hasShiftDown();
        if (!sneakPressed) {
            tooltip.accept(Component.translatable("building_gadgets.abracadabra.tooltips.holdshift", "shift").withStyle(ChatFormatting.GRAY));
        } else {
            GlobalPos boundTo = GadgetNBT.getBoundPos(stack);
            if (boundTo != null) {
                tooltip.accept(
                    Component.translatable(
                            "building_gadgets.abracadabra.tooltips.boundto", boundTo.dimension().identifier().getPath(), "[" + boundTo.pos().toShortString() + "]"
                        )
                        .setStyle(Styles.GOLD)
                );
            }
        }

        EnergyHandler energy = stack.getCapability(Energy.ITEM, null);
        if (energy != null) {
            MutableComponent energyText = !sneakPressed
                ? Component.translatable(
                    "building_gadgets.abracadabra.tooltips.energy", MagicHelpers.tidyValue(energy.getAmountAsInt()), MagicHelpers.tidyValue(energy.getCapacityAsInt())
                )
                : Component.translatable(
                    "building_gadgets.abracadabra.tooltips.energy", String.format("%,d", energy.getAmountAsInt()), String.format("%,d", energy.getCapacityAsInt())
                );
            tooltip.accept(energyText.withStyle(ChatFormatting.GREEN));
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack gadget = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS.heldItemTransformedTo(gadget);
        }

        BlockHitResult lookingAt = VectorHelper.getLookingAt(player, gadget);
        if (level.getBlockState(lookingAt.getBlockPos()).isAir() && GadgetNBT.getAnchorPos(gadget).equals(GadgetNBT.nullPos)) {
            return InteractionResult.SUCCESS.heldItemTransformedTo(gadget);
        }

        ItemActionContext context = new ItemActionContext(lookingAt.getBlockPos(), lookingAt, player, level, hand, gadget);
        if (player.isShiftKeyDown()) {
            if (GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.BIND.getName())) {
                if (this.bindToInventory(level, player, gadget, lookingAt)) {
                    GadgetNBT.toggleSetting(gadget, GadgetNBT.ToggleableSettings.BIND.getName());
                    return InteractionResult.SUCCESS.heldItemTransformedTo(gadget);
                } else {
                    return InteractionResult.FAIL;
                }
            } else {
                return this.onShiftAction(context);
            }
        } else {
            return this.onAction(context);
        }
    }

    InteractionResult onAction(ItemActionContext context) {
        return InteractionResult.PASS;
    }

    InteractionResult onShiftAction(ItemActionContext context) {
        return InteractionResult.PASS;
    }

    public boolean bindToInventory(Level level, Player player, ItemStack gadget, BlockHitResult lookingAt) {
        BlockEntity blockEntity = level.getBlockEntity(lookingAt.getBlockPos());
        if (blockEntity != null) {
            ResourceHandler<ItemResource> itemHandler = level.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, lookingAt.getBlockPos(), lookingAt.getDirection()
            );
            if (itemHandler != null) {
                GadgetNBT.setBoundPos(gadget, new GlobalPos(level.dimension(), lookingAt.getBlockPos()));
                GadgetNBT.setToolValue(gadget, lookingAt.getDirection().ordinal(), GadgetNBT.IntSettings.BIND_DIRECTION.getName());
                player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.bindsuccess", lookingAt.getBlockPos().toShortString()));
                return true;
            }
        }

        GlobalPos existingBind = GadgetNBT.getBoundPos(gadget);
        if (existingBind == null) {
            player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.bindfailed"));
            return false;
        } else {
            GadgetNBT.clearBoundPos(gadget);
            player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.bindremoved"));
            return true;
        }
    }

    public Identifier rotateModes(ItemStack stack) {
        ArrayList<BaseMode> arrayOfModes;
        int modeIndex;
        label11: {
            ImmutableSortedSet<BaseMode> modesForGadget = GadgetModes.INSTANCE.getModesForGadget(this.gadgetTarget());
            arrayOfModes = new ArrayList<>(modesForGadget);
            BaseMode currentMode = GadgetNBT.getMode(stack);
            modeIndex = arrayOfModes.indexOf(currentMode);
            if (modeIndex != -1) {
                if (++modeIndex <= arrayOfModes.size()) {
                    break label11;
                }
            }

            modeIndex = 0;
        }

        BaseMode mode = arrayOfModes.get(modeIndex);
        GadgetNBT.setMode(stack, mode);
        return mode.getId();
    }

    public abstract GadgetTarget gadgetTarget();

    public static ItemStack getGadget(Player player) {
        ItemStack heldItem = player.getMainHandItem();
        if (!(heldItem.getItem() instanceof BaseGadget)) {
            heldItem = player.getOffhandItem();
            if (!(heldItem.getItem() instanceof BaseGadget)) {
                return ItemStack.EMPTY;
            }
        }

        return heldItem;
    }

    public static BlockPos getHitPos(ItemActionContext context) {
        BlockPos anchorPos = GadgetNBT.getAnchorPos(context.stack());
        return anchorPos.equals(GadgetNBT.nullPos) ? context.pos() : anchorPos;
    }

    public boolean canUndo(Level level, Player player, ItemStack gadget) {
        GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(level.getServer()).overworld());
        UUID undoUUID = GadgetNBT.peekUndoList(gadget);
        if (undoUUID == null) {
            return false;
        }

        for (StatePos statePos : bg2Data.peekUndoList(undoUUID)) {
            if (!level.isLoaded(statePos.pos)) {
                player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.undofailedunloaded", statePos.pos.toShortString()));
                return false;
            }
        }

        return true;
    }

    public void undo(Level level, Player player, ItemStack gadget) {
        if (this.canUndo(level, player, gadget)) {
            GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(level.getServer()).overworld());
            UUID buildUUID = GadgetNBT.popUndoList(gadget);
            ServerTickHandler.stopBuilding(buildUUID);
            ArrayList<StatePos> undoList = bg2Data.popUndoList(buildUUID);
            if (!undoList.isEmpty()) {
                Collections.reverse(undoList);
                ArrayList<BlockPos> todoList = new ArrayList<>();

                for (StatePos statePos : undoList) {
                    todoList.add(statePos.pos);
                }

                boolean giveItemsBack = !player.isCreative();
                BuildingUtils.removeTickHandler(level, player, todoList, giveItemsBack, giveItemsBack, gadget);
            }
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return false;
    }
}
