package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCutPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.CutPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketCut {
    public static final PacketCut INSTANCE = new PacketCut();

    public static PacketCut get() {
        return INSTANCE;
    }

    public void handle(CutPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ItemStack gadgetStack = BaseGadget.getGadget(player);
            if (!gadgetStack.isEmpty()) {
                if (gadgetStack.getItem() instanceof GadgetCutPaste gadgetCopyPaste) {
                    gadgetCopyPaste.cutAndStore(context.player(), gadgetStack);
                }
            }
        });
    }
}
