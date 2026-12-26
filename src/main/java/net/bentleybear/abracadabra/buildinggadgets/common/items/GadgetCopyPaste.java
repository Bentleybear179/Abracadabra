package net.bentleybear.abracadabra.buildinggadgets.common.items;

import net.bentleybear.abracadabra.buildinggadgets.api.gadgets.GadgetTarget;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.setup.Config;
import net.bentleybear.abracadabra.buildinggadgets.util.BuildingUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.context.ItemActionContext;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.BaseMode;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Copy;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Paste;
import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Blocks;

public class GadgetCopyPaste extends BaseGadget {
    public GadgetCopyPaste(Properties properties) {
        super(properties);
    }

    @Override
    public int getEnergyMax() {
        return Config.COPYPASTEGADGET_MAXPOWER.get();
    }

    @Override
    public int getEnergyCost() {
        return Config.COPYPASTEGADGET_COST.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
        super.appendHoverText(stack, context, display, tooltip, flagIn);
        if (GadgetNBT.getPasteReplace(stack)) {
            tooltip.accept(Component.translatable("building_gadgets.abracadabra.voidwarning").withStyle(ChatFormatting.RED));
        }

        String templateName = GadgetNBT.getTemplateName(stack);
        if (!templateName.isEmpty()) {
            tooltip.accept(Component.translatable("building_gadgets.abracadabra.templatename", templateName).withStyle(ChatFormatting.AQUA));
        }

        boolean sneakPressed = flagIn.hasShiftDown();
        if (sneakPressed) {
        }
    }

    @Override
    InteractionResult onAction(ItemActionContext context) {
        ItemStack gadget = context.stack();
        BaseMode mode = GadgetNBT.getMode(gadget);
        if (mode.getId().getPath().equals("copy")) {
            GadgetNBT.setCopyStartPos(gadget, context.pos());
            this.buildAndStore(context, gadget);
            return InteractionResult.SUCCESS.heldItemTransformedTo(gadget);
        }

        if (mode.getId().getPath().equals("paste")) {
            UUID uuid = GadgetNBT.getUUID(gadget);
            GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(context.player().level().getServer()).overworld());
            ArrayList<StatePos> buildList = bg2Data.getCopyPasteList(uuid, false);
            // Nothing has been copied.
            if (buildList == null || buildList.isEmpty()) {
                return InteractionResult.PASS;
            }

            boolean replace = GadgetNBT.getPasteReplace(gadget);
            UUID buildUUID;
            if (!replace) {
                buildUUID = BuildingUtils.build(
                    context.level(), context.player(), buildList, getHitPos(context).above().offset(GadgetNBT.getRelativePaste(gadget)), gadget, true
                );
            } else {
                buildUUID = BuildingUtils.exchange(
                    context.level(), context.player(), buildList, getHitPos(context).above().offset(GadgetNBT.getRelativePaste(gadget)), gadget, true, false
                );
            }

            GadgetUtils.addToUndoList(context.level(), gadget, new ArrayList<>(), buildUUID);
            return InteractionResult.SUCCESS.heldItemTransformedTo(gadget);
        } else {
            return InteractionResult.PASS;
        }
    }

    @Override
    InteractionResult onShiftAction(ItemActionContext context) {
        ItemStack gadget = context.stack();
        BaseMode mode = GadgetNBT.getMode(gadget);
        if (mode.getId().getPath().equals("copy")) {
            GadgetNBT.setCopyEndPos(gadget, context.pos());
            this.buildAndStore(context, gadget);
        } else if (!mode.equals(new Paste())) {
            return InteractionResult.PASS;
        }

        return InteractionResult.SUCCESS.heldItemTransformedTo(gadget);
    }

    public void buildAndStore(ItemActionContext context, ItemStack gadget) {
        ArrayList<StatePos> buildList = new Copy().collect(context.hitResult().getDirection(), context.player(), context.pos(), Blocks.AIR.defaultBlockState());
        UUID uuid = GadgetNBT.getUUID(gadget);
        GadgetNBT.setCopyUUID(gadget);
        GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(context.player().level().getServer()).overworld());
        bg2Data.addToCopyPaste(uuid, buildList);
        context.player().sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.copyblocks", buildList.size()));
    }

    @Override
    public GadgetTarget gadgetTarget() {
        return GadgetTarget.COPYPASTE;
    }
}
