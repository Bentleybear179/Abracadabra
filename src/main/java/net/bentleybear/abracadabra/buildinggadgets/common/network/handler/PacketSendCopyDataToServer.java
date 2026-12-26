package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.containers.TemplateManagerContainer;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendCopyDataPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendCopyDataToServerPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.util.ArrayList;
import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketSendCopyDataToServer {
    public static final PacketSendCopyDataToServer INSTANCE = new PacketSendCopyDataToServer();

    public static PacketSendCopyDataToServer get() {
        return INSTANCE;
    }

    public void handle(SendCopyDataToServerPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                Player player = context.player();
                ItemStack gadgetStack = BaseGadget.getGadget(player);
                if (!gadgetStack.isEmpty()) {
                    AbstractContainerMenu container = context.player().containerMenu;
                    if (container != null && container instanceof TemplateManagerContainer) {
                        ItemStack templateStack = container.getSlot(1).getItem();
                        if (!templateStack.isEmpty()) {
                            if (templateStack.is(Items.PAPER)) {
                                container.setItem(1, container.getStateId(), new ItemStack(Registration.Template.get()));
                                templateStack = container.getSlot(1).getItem();
                            }

                            GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(context.player().level().getServer()).overworld());
                            ArrayList<StatePos> buildList = GadgetData.statePosListFromNBTMapArray(payload.compoundTag());
                            bg2Data.addToCopyPaste(GadgetNBT.getUUID(templateStack), buildList);
                            GadgetNBT.setCopyUUID(templateStack);
                            CompoundTag tag = bg2Data.getCopyPasteListAsNBTMap(GadgetNBT.getUUID(templateStack), false);
                            ((ServerPlayer)context.player())
                                .connection
                                .send(new SendCopyDataPayload(GadgetNBT.getUUID(templateStack), GadgetNBT.getCopyUUID(templateStack), tag));
                        }
                    }
                }
            }
        );
    }
}
