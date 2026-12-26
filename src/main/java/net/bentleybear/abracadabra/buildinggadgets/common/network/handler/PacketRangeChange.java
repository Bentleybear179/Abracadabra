package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RangeChangePayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketRangeChange {
    public static final PacketRangeChange INSTANCE = new PacketRangeChange();

    public static PacketRangeChange get() {
        return INSTANCE;
    }

    public void handle(RangeChangePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ItemStack gadgetStack = BaseGadget.getGadget(player);
            if (!gadgetStack.isEmpty()) {
                GadgetNBT.setToolRange(gadgetStack, payload.range());
                context.player().sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.range_set", payload.range()));
            }
        });
    }
}
