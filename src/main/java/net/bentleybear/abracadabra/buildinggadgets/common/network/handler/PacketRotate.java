package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerTickHandler;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCutPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RotatePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.TagPos;
import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketRotate {
    public static final PacketRotate INSTANCE = new PacketRotate();

    public static PacketRotate get() {
        return INSTANCE;
    }

    public void handle(RotatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ItemStack gadgetStack = BaseGadget.getGadget(player);
            if (!gadgetStack.isEmpty()) {
                UUID gadgetUUID = GadgetNBT.getUUID(gadgetStack);
                if (gadgetStack.getItem() instanceof GadgetCutPaste && ServerTickHandler.gadgetWorking(gadgetUUID)) {
                    context.player().sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.cutinprogress"));
                } else {
                    GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(context.player().level().getServer()).overworld());
                    ArrayList<StatePos> currentPosList = bg2Data.getCopyPasteList(gadgetUUID, false);
                    if (currentPosList == null || currentPosList.isEmpty()) {
                        return;
                    }

                    ArrayList<TagPos> tagListMutable = bg2Data.peekTEMap(gadgetUUID);
                    ArrayList<StatePos> newPosList = StatePos.rotate90Degrees(currentPosList, tagListMutable);
                    bg2Data.addToCopyPaste(gadgetUUID, newPosList);
                    GadgetNBT.setCopyUUID(gadgetStack);
                    if (tagListMutable != null && !tagListMutable.isEmpty()) {
                        bg2Data.addToTEMap(gadgetUUID, tagListMutable);
                    }
                }
            }
        });
    }
}
