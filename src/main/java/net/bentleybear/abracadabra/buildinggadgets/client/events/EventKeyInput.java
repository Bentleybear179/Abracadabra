package net.bentleybear.abracadabra.buildinggadgets.client.events;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.client.KeyBindings;
import net.bentleybear.abracadabra.buildinggadgets.client.screen.DestructionGUI;
import net.bentleybear.abracadabra.buildinggadgets.client.screen.ModeRadialMenu;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetDestruction;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.AnchorPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RangeChangePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.UndoPayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.settings.KeyModifier;

@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public class EventKeyInput {
    @SubscribeEvent
    public static void handleEventInput(Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            ItemStack tool = BaseGadget.getGadget(mc.player);
            if (!tool.isEmpty()) {
                KeyMapping mode = KeyBindings.menuSettings;
                if (!(mc.gui.screen() instanceof ModeRadialMenu)
                    && mode.consumeClick()
                    && (mode.getKeyModifier() == KeyModifier.NONE && KeyModifier.getActiveModifiers().isEmpty() || mode.getKeyModifier() != KeyModifier.NONE)) {
                    if (tool.getItem() instanceof GadgetDestruction) {
                        mc.gui.setScreen(new DestructionGUI(tool, true));
                    } else {
                        mc.gui.setScreen(new ModeRadialMenu(tool));
                    }
                } else if (KeyBindings.undo.consumeClick()) {
                    ClientPacketDistributor.sendToServer(new UndoPayload());
                } else if (KeyBindings.anchor.consumeClick()) {
                    ClientPacketDistributor.sendToServer(new AnchorPayload());
                } else if (KeyBindings.range.consumeClick()) {
                    int oldRange = GadgetNBT.getToolRange(tool);
                    int newRange = oldRange + 1 > 15 ? 1 : oldRange + 1;
                    ClientPacketDistributor.sendToServer(new RangeChangePayload(newRange));
                }
            }
        }
    }
}
