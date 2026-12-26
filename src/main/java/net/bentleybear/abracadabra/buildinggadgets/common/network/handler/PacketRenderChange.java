package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RenderChangePayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketRenderChange {
    public static final PacketRenderChange INSTANCE = new PacketRenderChange();

    public static PacketRenderChange get() {
        return INSTANCE;
    }

    public void handle(RenderChangePayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                Player player = context.player();
                ItemStack gadgetStack = BaseGadget.getGadget(player);
                if (!gadgetStack.isEmpty()) {
                    GadgetNBT.setRenderType(gadgetStack, payload.renderType());
                    context.player()
                        .sendOverlayMessage(
                            Component.translatable("building_gadgets.abracadabra.messages.render_set", Component.translatable(GadgetNBT.getRenderType(gadgetStack).getLang()))
                        );
                }
            }
        );
    }
}
