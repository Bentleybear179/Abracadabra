package net.bentleybear.abracadabra.buildinggadgets.common.items;

import net.bentleybear.abracadabra.buildinggadgets.api.gadgets.GadgetTarget;
import net.bentleybear.abracadabra.buildinggadgets.common.blocks.RenderBlock;
import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerBuildList;
import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerTickHandler;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.setup.Config;
import net.bentleybear.abracadabra.buildinggadgets.util.BuildingUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.Styles;
import net.bentleybear.abracadabra.buildinggadgets.util.context.ItemActionContext;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.BaseMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class GadgetExchanger extends BaseGadget {
    public GadgetExchanger(Properties properties) {
        super(properties);
    }

    @Override
    public int getEnergyMax() {
        return Config.EXCHANGINGGADGET_MAXPOWER.get();
    }

    @Override
    public int getEnergyCost() {
        return Config.EXCHANGINGGADGET_COST.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
        super.appendHoverText(stack, context, display, tooltip, flagIn);
        boolean sneakPressed = flagIn.hasShiftDown();
        if (sneakPressed) {
            BaseMode mode = GadgetNBT.getMode(stack);
            tooltip.accept(Component.translatable("building_gadgets.abracadabra.tooltips.mode", Component.translatable(mode.i18n())).setStyle(Styles.AQUA));
            tooltip.accept(Component.translatable("building_gadgets.abracadabra.tooltips.range", GadgetNBT.getToolRange(stack)).setStyle(Styles.LT_PURPLE));
            tooltip.accept(
                Component.translatable("building_gadgets.abracadabra.tooltips.blockstate", GadgetNBT.getGadgetBlockState(stack).getBlock().getName())
                    .setStyle(Styles.DK_GREEN)
            );
        }
    }

    @Override
    InteractionResult onAction(ItemActionContext context) {
        ItemStack gadget = context.stack();
        BlockState setState = GadgetNBT.getGadgetBlockState(gadget);
        if (setState.isAir()) {
            return InteractionResult.PASS;
        }

        BaseMode mode = GadgetNBT.getMode(gadget);
        ArrayList<StatePos> buildList = mode.collect(context.hitResult().getDirection(), context.player(), getHitPos(context), setState);
        UUID buildUUID = BuildingUtils.exchange(context.level(), context.player(), buildList, getHitPos(context), gadget, true, true);
        GadgetUtils.addToUndoList(context.level(), gadget, new ArrayList<>(), buildUUID);
        GadgetNBT.clearAnchorPos(gadget);
        return InteractionResult.SUCCESS.heldItemTransformedTo(gadget);
    }

    @Override
    InteractionResult onShiftAction(ItemActionContext context) {
        BlockState blockState = context.level().getBlockState(context.pos());
        if (GadgetUtils.isValidBlockState(blockState, context.level(), context.pos()) && !(blockState.getBlock() instanceof RenderBlock)) {
            return GadgetUtils.setBlockState(context.stack(), blockState)
                ? InteractionResult.SUCCESS.heldItemTransformedTo(context.stack())
                : super.onShiftAction(context);
        }

        context.player().sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.invalidblock"));
        return super.onShiftAction(context);
    }

    @Override
    public void undo(Level level, Player player, ItemStack gadget) {
        if (this.canUndo(level, player, gadget)) {
            GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(level.getServer()).overworld());
            UUID buildUUID = GadgetNBT.popUndoList(gadget);
            ServerTickHandler.stopBuilding(buildUUID);
            ArrayList<StatePos> undoList = bg2Data.popUndoList(buildUUID);
            if (!undoList.isEmpty()) {
                Collections.reverse(undoList);
                UUID newBuildUUID = UUID.randomUUID();

                for (StatePos pos : undoList) {
                    if (!pos.state.isAir() && pos.state.canSurvive(level, pos.pos)) {
                        if (!player.isCreative() && !BuildingUtils.hasEnoughEnergy(gadget)) {
                            player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.outofpower"));
                            break;
                        }

                        if (!player.isCreative()) {
                            BuildingUtils.useEnergy(gadget);
                        }

                        ServerTickHandler.addToMap(
                            newBuildUUID,
                            new StatePos(pos.state, pos.pos),
                            level,
                            GadgetNBT.getRenderTypeByte(gadget),
                            player,
                            true,
                            true,
                            gadget,
                            ServerBuildList.BuildType.EXCHANGE,
                            true,
                            GadgetNBT.nullPos
                        );
                    }
                }
            }
        }
    }

    @Override
    public GadgetTarget gadgetTarget() {
        return GadgetTarget.EXCHANGING;
    }

    @Override
    public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
        return super.isPrimaryItemFor(stack, enchantment) && this.canAcceptEnchantments(enchantment);
    }

    private boolean canAcceptEnchantments(Holder<Enchantment> enchantment) {
        return !enchantment.is(Enchantments.FORTUNE);
    }
}
