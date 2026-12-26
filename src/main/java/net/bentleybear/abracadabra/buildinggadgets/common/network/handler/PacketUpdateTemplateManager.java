package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.containers.TemplateManagerContainer;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendCopyDataPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.UpdateTemplateManagerPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.MiscHelpers;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.TagPos;
import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketUpdateTemplateManager {
    public static final PacketUpdateTemplateManager INSTANCE = new PacketUpdateTemplateManager();

    public static PacketUpdateTemplateManager get() {
        return INSTANCE;
    }

    public void handle(UpdateTemplateManagerPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            AbstractContainerMenu container = player.containerMenu;
            if (container != null && container instanceof TemplateManagerContainer) {
                ItemStack gadgetStack = container.getSlot(0).getItem();
                ItemStack templateStack = container.getSlot(1).getItem();
                if (payload.mode() == 0) {
                    if (templateStack.isEmpty()) {
                        GadgetNBT.setTemplateName(gadgetStack, payload.templateName());
                        return;
                    }

                    if (templateStack.is(Items.PAPER)) {
                        UUID sourceUUID = GadgetNBT.getUUID(gadgetStack);
                        GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(player.level().getServer()).overworld());
                        ArrayList<StatePos> buildList = bg2Data.getCopyPasteList(sourceUUID, false);
                        if (buildList == null || buildList.isEmpty()) {
                            MiscHelpers.playSound((ServerPlayer)player, Holder.direct(SoundEvents.WAXED_SIGN_INTERACT_FAIL));
                            return;
                        }

                        ItemStack newTemplate = new ItemStack(Registration.Template.get());
                        GadgetNBT.setUUID(newTemplate);
                        container.setItem(1, container.getStateId(), newTemplate);
                        templateStack = container.getSlot(1).getItem();
                    }

                    if (templateStack.is(Registration.Redprint.get()) && payload.templateName().isEmpty()) {
                        player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.namerequired"));
                        MiscHelpers.playSound((ServerPlayer)player, Holder.direct(SoundEvents.WAXED_SIGN_INTERACT_FAIL));
                        return;
                    }

                    GadgetNBT.setTemplateName(templateStack, payload.templateName());
                    if (gadgetStack.isEmpty()) {
                        return;
                    }

                    copyData((ServerPlayer)player, gadgetStack, templateStack, payload.templateName());
                    container.setItem(0, container.getStateId(), gadgetStack);
                    container.setItem(1, container.getStateId(), templateStack);
                } else if (payload.mode() == 1) {
                    if (templateStack.isEmpty() || gadgetStack.isEmpty()) {
                        MiscHelpers.playSound((ServerPlayer)player, Holder.direct(SoundEvents.WAXED_SIGN_INTERACT_FAIL));
                        return;
                    }

                    if (templateStack.is(Registration.Redprint.get()) && !gadgetStack.is(Registration.CutPaste_Gadget.get())) {
                        MiscHelpers.playSound((ServerPlayer)player, Holder.direct(SoundEvents.WAXED_SIGN_INTERACT_FAIL));
                        return;
                    }

                    if (gadgetStack.is(Registration.CutPaste_Gadget.get()) && !templateStack.is(Registration.Redprint.get())) {
                        MiscHelpers.playSound((ServerPlayer)player, Holder.direct(SoundEvents.WAXED_SIGN_INTERACT_FAIL));
                        return;
                    }

                    copyData((ServerPlayer)player, templateStack, gadgetStack, payload.templateName());
                    GadgetNBT.setTemplateName(gadgetStack, GadgetNBT.getTemplateName(templateStack));
                    container.setItem(0, container.getStateId(), gadgetStack);
                    container.setItem(1, container.getStateId(), templateStack);
                }
            }
        });
    }

    public static void copyData(ServerPlayer sender, ItemStack sourceStack, ItemStack targetStack, String templateName) {
        UUID targetUUID = GadgetNBT.getUUID(targetStack);
        UUID sourceUUID = GadgetNBT.getUUID(sourceStack);
        GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(sender.level().getServer()).overworld());
        if (targetStack.is(Registration.Redprint.get()) && !bg2Data.addToRedprints(targetUUID, templateName)) {
            sender.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.namealreadyexists"));
            MiscHelpers.playSound(sender, Holder.direct(SoundEvents.WAXED_SIGN_INTERACT_FAIL));
        } else {
            ArrayList<StatePos> buildList = bg2Data.getCopyPasteList(sourceUUID, false);
            if (buildList != null && !buildList.isEmpty()) {
                GadgetNBT.setCopyUUID(targetStack);
                bg2Data.addToCopyPaste(targetUUID, buildList);
                if (sourceStack.is(Registration.Redprint.get()) || targetStack.is(Registration.Redprint.get())) {
                    ArrayList<TagPos> teMap = bg2Data.peekTEMap(sourceUUID);
                    ArrayList<TagPos> copiedMap = new ArrayList<>(Objects.requireNonNullElseGet(teMap, ArrayList::new));
                    bg2Data.addToTEMap(targetUUID, copiedMap);
                }

                if (sourceStack.is(Registration.Redprint.get())) {
                    sourceStack.shrink(1);
                }

                CompoundTag tag = bg2Data.getCopyPasteListAsNBTMap(sourceUUID, false);
                sender.connection.send(new SendCopyDataPayload(sourceUUID, GadgetNBT.getCopyUUID(sourceStack), tag));
                tag = bg2Data.getCopyPasteListAsNBTMap(targetUUID, false);
                sender.connection.send(new SendCopyDataPayload(targetUUID, GadgetNBT.getCopyUUID(targetStack), tag));
                MiscHelpers.playSound(sender, Holder.direct(SoundEvents.ENCHANTMENT_TABLE_USE));
            } else {
                MiscHelpers.playSound(sender, Holder.direct(SoundEvents.WAXED_SIGN_INTERACT_FAIL));
            }
        }
    }
}
