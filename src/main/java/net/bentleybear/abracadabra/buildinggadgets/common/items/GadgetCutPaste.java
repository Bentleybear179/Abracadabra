package net.bentleybear.abracadabra.buildinggadgets.common.items;

import net.bentleybear.abracadabra.buildinggadgets.api.gadgets.GadgetTarget;
import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerBuildList;
import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerTickHandler;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.setup.Config;
import net.bentleybear.abracadabra.buildinggadgets.util.BuildingUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.VecHelpers;
import net.bentleybear.abracadabra.buildinggadgets.util.context.ItemActionContext;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.TagPos;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.BaseMode;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Cut;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Paste;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

public class GadgetCutPaste extends BaseGadget {
    public GadgetCutPaste(Properties properties) {
        super(properties);
    }

    @Override
    public int getEnergyMax() {
        return Config.CUTPASTEGADGET_MAXPOWER.get();
    }

    @Override
    public int getEnergyCost() {
        return Config.CUTPASTEGADGET_COST.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
        super.appendHoverText(stack, context, display, tooltip, flagIn);
        if (GadgetNBT.getPasteReplace(stack)) {
            tooltip.accept(Component.translatable("building_gadgets.abracadabra.voidwarning").withStyle(ChatFormatting.RED));
        }

        boolean sneakPressed = flagIn.hasShiftDown();
        if (sneakPressed) {
        }
    }

    @Override
    InteractionResult onAction(ItemActionContext context) {
        ItemStack gadget = context.stack();
        BaseMode mode = GadgetNBT.getMode(gadget);
        if (mode.getId().getPath().equals("cut")) {
            GadgetNBT.setCopyStartPos(gadget, context.pos());
            return InteractionResult.SUCCESS.heldItemTransformedTo(gadget);
        }

        if (mode.getId().getPath().equals("paste")) {
            UUID uuid = GadgetNBT.getUUID(gadget);
            if (ServerTickHandler.gadgetWorking(GadgetNBT.getUUID(gadget))) {
                context.player().sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.cutinprogress"));
                return InteractionResult.PASS;
            }

            GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(context.player().level().getServer()).overworld());
            ArrayList<StatePos> buildList = bg2Data.getCopyPasteList(uuid, false);
            // Nothing has been cut.
            if (buildList == null || buildList.isEmpty()) {
                return InteractionResult.PASS;
            }

            Collections.reverse(buildList);
            ArrayList<TagPos> tagList = bg2Data.peekTEMap(uuid);
            ArrayList<StatePos> actuallyBuiltList = BuildingUtils.buildWithTileData(
                context.level(), context.player(), buildList, getHitPos(context).above().offset(GadgetNBT.getRelativePaste(gadget)), tagList, gadget
            );
            if (!actuallyBuiltList.isEmpty()) {
                GadgetNBT.clearAnchorPos(gadget);
            }

            GadgetNBT.clearCopyUUID(gadget);
            GadgetNBT.setMode(gadget, new Cut());
            return InteractionResult.SUCCESS.heldItemTransformedTo(gadget);
        } else {
            return InteractionResult.PASS;
        }
    }

    @Override
    InteractionResult onShiftAction(ItemActionContext context) {
        ItemStack gadget = context.stack();
        BaseMode mode = GadgetNBT.getMode(gadget);
        if (mode.getId().getPath().equals("cut")) {
            GadgetNBT.setCopyEndPos(gadget, context.pos());
        } else if (!mode.equals(new Paste())) {
            return InteractionResult.PASS;
        }

        return InteractionResult.SUCCESS.heldItemTransformedTo(gadget);
    }

    public void cutAndStore(Player player, ItemStack gadget) {
        if (!ServerTickHandler.gadgetWorking(GadgetNBT.getUUID(gadget))) {
            ArrayList<StatePos> buildList = new ArrayList<>();
            ArrayList<TagPos> teData = new ArrayList<>();
            UUID buildUUID = UUID.randomUUID();
            ItemStack heldItem = BaseGadget.getGadget(player);
            if (heldItem.getItem() instanceof GadgetCutPaste gadgetCutPaste) {
                Level var20 = player.level();
                BlockPos cutStart = GadgetNBT.getCopyStartPos(heldItem);
                BlockPos cutEnd = GadgetNBT.getCopyEndPos(heldItem);
                if (!cutStart.equals(GadgetNBT.nullPos) && !cutEnd.equals(GadgetNBT.nullPos)) {
                    AABB area = VecHelpers.aabbFromBlockPos(cutStart, cutEnd);
                    int maxAxis = 500;
                    if (area.getXsize() > maxAxis) {
                        player.sendSystemMessage(Component.translatable("building_gadgets.abracadabra.messages.axistoolarge", "x", maxAxis, area.getXsize()));
                    } else if (area.getYsize() > maxAxis) {
                        player.sendSystemMessage(Component.translatable("building_gadgets.abracadabra.messages.axistoolarge", "y", maxAxis, area.getYsize()));
                    } else if (area.getZsize() > maxAxis) {
                        player.sendSystemMessage(Component.translatable("building_gadgets.abracadabra.messages.axistoolarge", "z", maxAxis, area.getZsize()));
                    } else {
                        Stream<BlockPos> areaStream = BlockPos.betweenClosedStream(area);
                        long size = areaStream.count();
                        int maxSize = 100000;
                        if (size > maxSize) {
                            player.sendSystemMessage(Component.translatable("building_gadgets.abracadabra.messages.areatoolarge", maxSize, size));
                        } else {
                            int totalCost = gadgetCutPaste.getEnergyCost() * (int)size;
                            if (!player.isCreative() && !BuildingUtils.hasEnoughEnergy(heldItem, totalCost)) {
                                player.sendSystemMessage(
                                    Component.translatable("building_gadgets.abracadabra.messages.notenoughenergy", totalCost, BuildingUtils.getEnergyStored(heldItem))
                                );
                            } else {
                                BlockPos.betweenClosedStream(area)
                                    .map(BlockPos::immutable)
                                    .sorted(Comparator.comparingInt(Vec3i::getY).reversed())
                                    .forEach(
                                        pos -> {
                                            if (var20.mayInteract(player, pos)) {
                                                BreakBlockEvent event = new BreakBlockEvent(var20, pos, var20.getBlockState(pos), player);
                                                if (!NeoForge.EVENT_BUS.post(event).isCanceled()) {
                                                    ServerTickHandler.addToMap(
                                                        buildUUID,
                                                        new StatePos(Blocks.AIR.defaultBlockState(), pos),
                                                        var20,
                                                        GadgetNBT.getRenderTypeByte(gadget),
                                                        player,
                                                        false,
                                                        false,
                                                        gadget,
                                                        ServerBuildList.BuildType.CUT,
                                                        false,
                                                        BlockPos.ZERO
                                                    );
                                                }
                                            }
                                        }
                                    );
                                ServerTickHandler.setCutStart(buildUUID, cutStart);
                                GadgetNBT.setCopyStartPos(gadget, GadgetNBT.nullPos);
                                GadgetNBT.setCopyEndPos(gadget, GadgetNBT.nullPos);
                                player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.cutblocks", size));
                                UUID uuid = GadgetNBT.getUUID(gadget);
                                GadgetNBT.setCopyUUID(gadget, buildUUID);
                                GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(player.level().getServer()).overworld());
                                bg2Data.addToCopyPaste(uuid, buildList);
                                bg2Data.addToTEMap(uuid, teData);
                            }
                        }
                    }
                }
            }
        }
    }

    public static boolean customCutValidation(BlockState blockState, Level level, Player player, BlockPos blockPos) {
        return blockState.is(net.neoforged.neoforge.common.Tags.Blocks.RELOCATION_NOT_SUPPORTED) ? false : level.mayInteract(player, blockPos);
    }

    @Override
    public GadgetTarget gadgetTarget() {
        return GadgetTarget.CUTPASTE;
    }
}
