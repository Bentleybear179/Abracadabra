package net.bentleybear.abracadabra.furnace;

import java.util.function.Consumer;

import net.bentleybear.abracadabra.machine.HeatTransmitterEntity;
import net.bentleybear.abracadabra.machine.MachineBlock;
import net.bentleybear.abracadabra.machine.MachineType;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** In a furnace's fuel slot, it takes the heat from the transmitter it is linked to. */
public class HeatReceiverItem extends FurnaceToolItem {

    HeatReceiverItem(Properties properties) {
        super(properties);
    }

    public static boolean isLinked(ItemStack stack, GlobalPos transmitter) {
        return transmitter.equals(stack.get(Furnaces.HEAT_SOURCE.get()));
    }

    public static void link(ItemStack stack, GlobalPos transmitter) {
        stack.set(Furnaces.HEAT_SOURCE.get(), transmitter);
    }

    /** Sneak to link it, as a plain click opens the transmitter. Its slot links receivers too. */
    @Override
    boolean works(Level level, BlockPos pos, Player player, ItemStack stack) {
        return player.isSecondaryUseActive() && level.getBlockState(pos).getBlock() instanceof MachineBlock machine && machine.type == MachineType.HEAT_TRANSMITTER;
    }

    @Override
    void use(ServerLevel level, BlockPos pos, Player player, ItemStack stack) {
        if (!(level.getBlockEntity(pos) instanceof HeatTransmitterEntity)) return;
        link(stack, GlobalPos.of(level.dimension(), pos));
        player.sendOverlayMessage(Component.translatable("message.abracadabra.heat_receiver.linked"));
    }

    @Override
    int helpLines() {
        return 2;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        GlobalPos source = stack.get(Furnaces.HEAT_SOURCE.get());
        tooltip.accept(source == null ? Component.translatable("tooltip.abracadabra.heat_receiver.not_linked").withStyle(ChatFormatting.RED)
                : Component.translatable("tooltip.abracadabra.heat_receiver.linked", source.pos().getX(), source.pos().getY(), source.pos().getZ(),
                        source.dimension().identifier().toString()).withStyle(ChatFormatting.DARK_AQUA));
    }
}
