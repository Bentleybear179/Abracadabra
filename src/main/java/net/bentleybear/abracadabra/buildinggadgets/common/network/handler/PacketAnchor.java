package net.bentleybear.abracadabra.buildinggadgets.common.network.handler;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetBuilding;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetExchanger;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.AnchorPayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.VectorHelper;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.BaseMode;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PacketAnchor {
    public static final PacketAnchor INSTANCE = new PacketAnchor();

    public static PacketAnchor get() {
        return INSTANCE;
    }

    public void handle(AnchorPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ItemStack gadgetStack = BaseGadget.getGadget(player);
            if (!gadgetStack.isEmpty()) {
                if (!GadgetNBT.getAnchorPos(gadgetStack).equals(GadgetNBT.nullPos)) {
                    GadgetNBT.clearAnchorPos(gadgetStack);
                    player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.anchorcleared"));
                } else {
                    BlockHitResult lookingAt = VectorHelper.getLookingAt(player, gadgetStack);
                    BlockPos lookingAtPos = lookingAt.getBlockPos();
                    BlockState lookingAtState = player.level().getBlockState(lookingAtPos);
                    if (!lookingAtState.isAir()) {
                        GadgetNBT.setAnchorPos(gadgetStack, lookingAtPos);
                        GadgetNBT.setAnchorSide(gadgetStack, lookingAt.getDirection());
                        if (gadgetStack.getItem() instanceof GadgetBuilding || gadgetStack.getItem() instanceof GadgetExchanger) {
                            BlockState renderBlockState = GadgetNBT.getGadgetBlockState(gadgetStack);
                            if (renderBlockState.isAir()) {
                                return;
                            }

                            BaseMode mode = GadgetNBT.getMode(gadgetStack);
                            ArrayList<StatePos> buildList = mode.collect(lookingAt.getDirection(), player, lookingAtPos, renderBlockState);
                            ArrayList<BlockPos> blockPosList = new ArrayList<>();
                            buildList.forEach(e -> blockPosList.add(e.pos));
                            GadgetNBT.setAnchorList(gadgetStack, blockPosList);
                        }

                        player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.anchorset").append(lookingAtPos.toShortString()));
                    }
                }
            }
        });
    }
}
