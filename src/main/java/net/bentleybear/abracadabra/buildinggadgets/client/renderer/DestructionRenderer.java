package net.bentleybear.abracadabra.buildinggadgets.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import net.bentleybear.abracadabra.buildinggadgets.util.BuildingUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.VectorHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

public class DestructionRenderer {
    public static void render(SubmitCustomGeometryEvent evt, Player player, ItemStack gadget) {
        BlockHitResult lookingAt = VectorHelper.getLookingAt(player, gadget);
        Level level = player.level();
        BlockPos anchor = GadgetNBT.getAnchorPos(gadget);
        Direction anchorSide = GadgetNBT.getAnchorSide(gadget);
        if (level.getBlockState(VectorHelper.getLookingAt(player, gadget).getBlockPos()) != Blocks.AIR.defaultBlockState() || anchor != null) {
            BlockPos startBlock = anchor == GadgetNBT.nullPos ? lookingAt.getBlockPos() : anchor;
            Direction facing = anchorSide == null ? lookingAt.getDirection() : anchorSide;
            if (level.getBlockState(startBlock) != Registration.RenderBlock.get().defaultBlockState()) {
                Vec3 playerPos = Minecraft.getInstance().gameRenderer.mainCamera().position();
                PoseStack stack = evt.getPoseStack();
                stack.pushPose();
                stack.translate(-playerPos.x(), -playerPos.y(), -playerPos.z());
                int[] counter = new int[]{BuildingUtils.getEnergyStored(gadget)};
                int energyCost = BuildingUtils.getEnergyCost(gadget);
                List<BlockPos> blocks = new ArrayList<>();
                GadgetUtils.getDestructionArea(level, startBlock, facing, player, gadget).forEach(pos -> {
                    if (counter[0] >= energyCost || player.isCreative()) {
                        blocks.add(pos.pos);
                    }

                    counter[0] -= energyCost;
                });
                evt.getSubmitNodeCollector().submitCustomGeometry(stack, OurRenderTypes.MissingBlockOverlay, (pose, builder) -> {
                    for (BlockPos pos : blocks) {
                        MyRenderMethods.renderBoxSolid(pose.pose(), builder, pos, 1.0F, 0.0F, 0.0F, 0.35F);
                    }
                });
                stack.popPose();
            }
        }
    }
}
