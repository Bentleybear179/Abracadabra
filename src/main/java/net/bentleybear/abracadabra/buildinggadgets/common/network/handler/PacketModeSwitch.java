package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.api.gadgets.GadgetModes;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.ModeSwitchPayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.BaseMode;
import com.google.common.collect.ImmutableSortedSet;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketModeSwitch {
    public static final PacketModeSwitch INSTANCE = new PacketModeSwitch();

    public static PacketModeSwitch get() {
        return INSTANCE;
    }

    public void handle(ModeSwitchPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ItemStack gadgetStack = BaseGadget.getGadget(player);
            if (!gadgetStack.isEmpty()) {
                BaseGadget actualGadget = (BaseGadget)gadgetStack.getItem();
                if (payload.rotate()) {
                    actualGadget.rotateModes(gadgetStack);
                }

                Identifier modeId = payload.modeId();
                ImmutableSortedSet<BaseMode> modesForGadget = GadgetModes.INSTANCE.getModesForGadget(actualGadget.gadgetTarget());
                BaseMode modeToUse = modesForGadget.stream().filter(e -> e.getId().equals(modeId)).findFirst().orElse(modesForGadget.first());
                GadgetNBT.setMode(gadgetStack, modeToUse);
            }
        });
    }
}
