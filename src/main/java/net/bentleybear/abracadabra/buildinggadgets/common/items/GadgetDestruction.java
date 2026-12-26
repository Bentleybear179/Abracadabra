package net.bentleybear.abracadabra.buildinggadgets.common.items;

import net.bentleybear.abracadabra.buildinggadgets.api.gadgets.GadgetTarget;
import net.bentleybear.abracadabra.buildinggadgets.client.screen.ScreenOpener;
import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerBuildList;
import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerTickHandler;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.setup.Config;
import net.bentleybear.abracadabra.buildinggadgets.util.BuildingUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.VectorHelper;
import net.bentleybear.abracadabra.buildinggadgets.util.context.ItemActionContext;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

public class GadgetDestruction extends BaseGadget {
    public GadgetDestruction(Properties properties) {
        super(properties);
    }

    @Override
    public int getEnergyMax() {
        return Config.DESTRUCTIONGADGET_MAXPOWER.get();
    }

    @Override
    public int getEnergyCost() {
        return Config.DESTRUCTIONGADGET_COST.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
        super.appendHoverText(stack, context, display, tooltip, flagIn);
        tooltip.accept(Component.translatable("building_gadgets.abracadabra.voidwarning").withStyle(ChatFormatting.RED));
        boolean sneakPressed = flagIn.hasShiftDown();
        if (sneakPressed) {
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack gadget = player.getItemInHand(hand);
        BlockHitResult lookingAt = VectorHelper.getLookingAt(player, gadget);
        ItemActionContext context = new ItemActionContext(lookingAt.getBlockPos(), lookingAt, player, level, hand, gadget);
        if (player.isShiftKeyDown()) {
            return this.onShiftAction(context);
        } else {
            return level.isClientSide() ? InteractionResult.SUCCESS.heldItemTransformedTo(gadget) : this.onAction(context);
        }
    }

    @Override
    InteractionResult onAction(ItemActionContext context) {
        ItemStack gadget = context.stack();
        BlockPos anchor = GadgetNBT.getAnchorPos(gadget);
        Direction anchorSide = GadgetNBT.getAnchorSide(gadget);
        if (context.level().getBlockState(VectorHelper.getLookingAt(context.player(), gadget).getBlockPos()) == Blocks.AIR.defaultBlockState() && anchor == null) {
            return InteractionResult.PASS;
        }

        BlockPos startBlock = getHitPos(context);
        Direction facing = anchorSide == null ? context.hitResult().getDirection() : anchorSide;
        ArrayList<StatePos> destroyList = GadgetUtils.getDestructionArea(context.level(), startBlock, facing, context.player(), gadget);
        ArrayList<BlockPos> destroyPosList = new ArrayList<>();
        destroyList.forEach(e -> destroyPosList.add(e.pos));
        destroyPosList.sort(Comparator.comparingDouble(blockPos -> blockPos.distSqr(context.player().blockPosition())));
        UUID buildUUID = BuildingUtils.removeTickHandler(context.level(), context.player(), destroyPosList, false, true, gadget);
        GadgetUtils.addToUndoList(context.level(), gadget, new ArrayList<>(), buildUUID);
        GadgetNBT.clearAnchorPos(gadget);
        return InteractionResult.SUCCESS.heldItemTransformedTo(gadget);
    }

    @Override
    InteractionResult onShiftAction(ItemActionContext context) {
        if (context.level().isClientSide()) {
            ScreenOpener.openDestructionScreen(context.stack());
        }

        return super.onShiftAction(context);
    }

    @Override
    public void undo(Level level, Player player, ItemStack gadget) {
        if (this.canUndo(level, player, gadget)) {
            GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(level.getServer()).overworld());
            UUID buildUUID = GadgetNBT.popUndoList(gadget);
            UUID newBuildUUID = UUID.randomUUID();
            ServerTickHandler.stopBuilding(buildUUID);
            ArrayList<StatePos> undoList = bg2Data.popUndoList(buildUUID);
            if (!undoList.isEmpty()) {
                Collections.reverse(undoList);

                for (StatePos statePos : undoList) {
                    if (!statePos.state.isAir()) {
                        ServerTickHandler.addToMap(
                            newBuildUUID,
                            statePos,
                            level,
                            GadgetNBT.getRenderTypeByte(gadget),
                            player,
                            false,
                            false,
                            gadget,
                            ServerBuildList.BuildType.UNDO_DESTROY,
                            false,
                            BlockPos.ZERO
                        );
                    }
                }
            }
        }
    }

    @Override
    public GadgetTarget gadgetTarget() {
        return GadgetTarget.DESTRUCTION;
    }
}
