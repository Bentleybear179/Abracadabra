package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RelativePastePayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketRelativePaste {
    public static final PacketRelativePaste INSTANCE = new PacketRelativePaste();

    public static PacketRelativePaste get() {
        return INSTANCE;
    }

    public void handle(RelativePastePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ItemStack gadgetStack = BaseGadget.getGadget(player);
            if (!gadgetStack.isEmpty()) {
                GadgetNBT.setRelativePaste(gadgetStack, payload.relativePos());
                context.player().sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.relativepaste", payload.relativePos().toShortString()));
            }
        });
    }
}
