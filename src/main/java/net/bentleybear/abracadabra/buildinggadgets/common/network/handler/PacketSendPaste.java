package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.containers.TemplateManagerContainer;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendCopyDataPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendPastePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketSendPaste {
    public static final PacketSendPaste INSTANCE = new PacketSendPaste();

    public static PacketSendPaste get() {
        return INSTANCE;
    }

    public void handle(SendPastePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            AbstractContainerMenu container = player.containerMenu;
            if (container != null && container instanceof TemplateManagerContainer) {
                ItemStack templateStack = container.getSlot(1).getItem();
                if (!templateStack.isEmpty()) {
                    if (templateStack.is(Items.PAPER)) {
                        ItemStack newTemplate = new ItemStack(Registration.Template.get());
                        GadgetNBT.setUUID(newTemplate);
                        container.setItem(1, container.getStateId(), newTemplate);
                        templateStack = container.getSlot(1).getItem();
                    }

                    GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(player.level().getServer()).overworld());
                    ArrayList<StatePos> buildList = GadgetData.statePosListFromNBTMapArray(payload.tag());
                    bg2Data.addToCopyPaste(GadgetNBT.getUUID(templateStack), buildList);
                    GadgetNBT.setCopyUUID(templateStack, payload.copyUUID());
                    container.setItem(1, container.getStateId(), templateStack);
                    CompoundTag tag = bg2Data.getCopyPasteListAsNBTMap(GadgetNBT.getUUID(templateStack), false);
                    ((ServerPlayer)player).connection.send(new SendCopyDataPayload(GadgetNBT.getUUID(templateStack), GadgetNBT.getCopyUUID(templateStack), tag));
                }
            }
        });
    }

    public static void copyData(ServerPlayer sender, ItemStack sourceStack, ItemStack targetStack) {
        UUID sourceUUID = GadgetNBT.getUUID(sourceStack);
        GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(sender.level().getServer()).overworld());
        ArrayList<StatePos> buildList = bg2Data.getCopyPasteList(sourceUUID, false);
        UUID targetUUID = GadgetNBT.getUUID(targetStack);
        GadgetNBT.setCopyUUID(targetStack);
        bg2Data.addToCopyPaste(targetUUID, buildList);
        CompoundTag tag = bg2Data.getCopyPasteListAsNBTMap(sourceUUID, false);
        sender.connection.send(new SendCopyDataPayload(sourceUUID, GadgetNBT.getCopyUUID(sourceStack), tag));
        tag = bg2Data.getCopyPasteListAsNBTMap(targetUUID, false);
        sender.connection.send(new SendCopyDataPayload(targetUUID, GadgetNBT.getCopyUUID(targetStack), tag));
    }
}
