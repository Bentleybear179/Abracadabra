package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.ToggleSettingPayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketToggleSetting {
    public static final PacketToggleSetting INSTANCE = new PacketToggleSetting();

    public static PacketToggleSetting get() {
        return INSTANCE;
    }

    public void handle(ToggleSettingPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ItemStack gadgetStack = BaseGadget.getGadget(player);
            if (!gadgetStack.isEmpty()) {
                GadgetNBT.toggleSetting(gadgetStack, payload.setting());
            }
        });
    }
}
