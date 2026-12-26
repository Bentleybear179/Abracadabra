package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCopyPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.CopyCoordsPayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.VectorHelper;
import net.bentleybear.abracadabra.buildinggadgets.util.context.ItemActionContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketCopyCoords {
    public static final PacketCopyCoords INSTANCE = new PacketCopyCoords();

    public static PacketCopyCoords get() {
        return INSTANCE;
    }

    public void handle(CopyCoordsPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                Player player = context.player();
                ItemStack gadgetStack = BaseGadget.getGadget(player);
                if (!gadgetStack.isEmpty()) {
                    GadgetNBT.setCopyStartPos(gadgetStack, payload.startPos());
                    GadgetNBT.setCopyEndPos(gadgetStack, payload.endPos());
                    if (gadgetStack.getItem() instanceof GadgetCopyPaste gadgetCopyPaste) {
                        BlockHitResult lookingAt = VectorHelper.getLookingAt(player, gadgetStack);
                        ItemActionContext itemContext = new ItemActionContext(
                            lookingAt.getBlockPos(), lookingAt, player, player.level(), InteractionHand.MAIN_HAND, gadgetStack
                        );
                        gadgetCopyPaste.buildAndStore(itemContext, gadgetStack);
                    }
                }
            }
        );
    }
}
