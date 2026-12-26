package net.bentleybear.abracadabra.buildinggadgets.common.network;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.common.network.data.AnchorPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.CopyCoordsPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.CutPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.DestructionRangesPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.ModeSwitchPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RangeChangePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RelativePastePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RenderChangePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RequestCopyDataPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RotatePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendCopyDataPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendCopyDataToServerPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendPastePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.ToggleSettingPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.UndoPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.UpdateTemplateManagerPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketAnchor;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketCopyCoords;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketCut;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketDestructionRanges;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketModeSwitch;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketRangeChange;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketRelativePaste;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketRenderChange;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketRequestCopyData;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketRotate;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketSendCopyData;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketSendCopyDataToServer;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketSendPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketToggleSetting;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketUndo;
import net.bentleybear.abracadabra.buildinggadgets.common.network.handler.PacketUpdateTemplateManager;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class PacketHandler {
    public static void registerNetworking(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(Abracadabra.MODID);
        registrar.playToServer(AnchorPayload.TYPE, AnchorPayload.STREAM_CODEC, PacketAnchor.get()::handle);
        registrar.playToServer(CopyCoordsPayload.TYPE, CopyCoordsPayload.STREAM_CODEC, PacketCopyCoords.get()::handle);
        registrar.playToServer(CutPayload.TYPE, CutPayload.STREAM_CODEC, PacketCut.get()::handle);
        registrar.playToServer(DestructionRangesPayload.TYPE, DestructionRangesPayload.STREAM_CODEC, PacketDestructionRanges.get()::handle);
        registrar.playToServer(ModeSwitchPayload.TYPE, ModeSwitchPayload.STREAM_CODEC, PacketModeSwitch.get()::handle);
        registrar.playToServer(RangeChangePayload.TYPE, RangeChangePayload.STREAM_CODEC, PacketRangeChange.get()::handle);
        registrar.playToServer(RelativePastePayload.TYPE, RelativePastePayload.STREAM_CODEC, PacketRelativePaste.get()::handle);
        registrar.playToServer(RequestCopyDataPayload.TYPE, RequestCopyDataPayload.STREAM_CODEC, PacketRequestCopyData.get()::handle);
        registrar.playToServer(RenderChangePayload.TYPE, RenderChangePayload.STREAM_CODEC, PacketRenderChange.get()::handle);
        registrar.playToServer(RotatePayload.TYPE, RotatePayload.STREAM_CODEC, PacketRotate.get()::handle);
        registrar.playToServer(SendCopyDataToServerPayload.TYPE, SendCopyDataToServerPayload.STREAM_CODEC, PacketSendCopyDataToServer.get()::handle);
        registrar.playToServer(SendPastePayload.TYPE, SendPastePayload.STREAM_CODEC, PacketSendPaste.get()::handle);
        registrar.playToServer(ToggleSettingPayload.TYPE, ToggleSettingPayload.STREAM_CODEC, PacketToggleSetting.get()::handle);
        registrar.playToServer(UndoPayload.TYPE, UndoPayload.STREAM_CODEC, PacketUndo.get()::handle);
        registrar.playToServer(UpdateTemplateManagerPayload.TYPE, UpdateTemplateManagerPayload.STREAM_CODEC, PacketUpdateTemplateManager.get()::handle);
        registrar.playToClient(SendCopyDataPayload.TYPE, SendCopyDataPayload.STREAM_CODEC, PacketSendCopyData.get()::handle);
    }
}
