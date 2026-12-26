package net.bentleybear.abracadabra.buildinggadgets.client.events;

import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import net.bentleybear.abracadabra.buildinggadgets.client.renderer.DestructionRenderer;
import net.bentleybear.abracadabra.buildinggadgets.client.renderer.MyRenderMethods;
import net.bentleybear.abracadabra.buildinggadgets.client.renderer.VBORenderer;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetDestruction;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.AfterTranslucentBlocks;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.OitTranslucent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

public class RenderLevelLast {
    @SubscribeEvent
    static void onSubmitGeometry(SubmitCustomGeometryEvent evt) {
        VBORenderer.startFrame();
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            ItemStack heldItem = BaseGadget.getGadget(player);
            if (!heldItem.isEmpty()) {
                if (heldItem.getItem() instanceof GadgetDestruction) {
                    DestructionRenderer.render(evt, player, heldItem);
                    BlockPos anchorPos = GadgetNBT.getAnchorPos(heldItem);
                    if (anchorPos != null && !anchorPos.equals(GadgetNBT.nullPos)) {
                        renderSelectedBlock(evt, anchorPos);
                    }
                } else {
                    VBORenderer.buildRender(evt, player, heldItem);
                    VBORenderer.drawRender(evt, player, heldItem);
                    BlockPos anchorPos = GadgetNBT.getAnchorPos(heldItem);
                    if (anchorPos != null && !anchorPos.equals(GadgetNBT.nullPos)) {
                        renderSelectedBlock(evt, anchorPos);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    static void onAfterTranslucentBlocks(AfterTranslucentBlocks evt) {
        VBORenderer.draw(evt.getRenderPass(), null);
    }

    /** The same with the "Improved Transparency" video setting. */
    @SubscribeEvent
    static void onOitTranslucent(OitTranslucent evt) {
        VBORenderer.draw(evt.getRenderPass(), evt.getOitStage());
    }

    public static void renderSelectedBlock(SubmitCustomGeometryEvent event, BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 view = mc.gameRenderer.mainCamera().position();
        PoseStack matrix = event.getPoseStack();
        matrix.pushPose();
        matrix.translate(-view.x(), -view.y(), -view.z());
        matrix.pushPose();
        matrix.translate(pos.getX(), pos.getY(), pos.getZ());
        matrix.translate(-0.005F, -0.005F, -0.005F);
        matrix.scale(1.01F, 1.01F, 1.01F);
        MyRenderMethods.renderBoxSolid(matrix, event.getSubmitNodeCollector(), BlockPos.ZERO, 0.0F, 1.0F, 0.0F, 0.25F);
        MyRenderMethods.renderLines(matrix, BlockPos.ZERO, BlockPos.ZERO, Color.WHITE, event.getSubmitNodeCollector());
        matrix.popPose();
        matrix.popPose();
    }
}
