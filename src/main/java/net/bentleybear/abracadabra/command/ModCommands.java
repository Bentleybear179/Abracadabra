package net.bentleybear.abracadabra.command;

import java.util.LinkedHashMap;
import java.util.Map;

import com.mojang.brigadier.context.CommandContext;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /abracadabra clear [radius]}: removes every block except ores and bedrock
 * around you, from the bottom of the world up to {@code radius} blocks above you,
 * then lists the ores it found. For checking ore generation. Needs operator
 * permissions; the radius defaults to 64, up to 256.
 */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class ModCommands {

    private ModCommands() {
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(Abracadabra.MODID)
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(Commands.literal("clear")
                        .executes(context -> clear(context, 64))
                        .then(Commands.argument("radius", IntegerArgument.integer(1, 256))
                                .executes(context -> clear(context, IntegerArgument.getInteger(context, "radius"))))));
    }

    private static int clear(CommandContext<CommandSourceStack> context, int radius) {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Only a player can run this"));
            return 0;
        }
        ServerLevel level = source.getLevel();
        BlockPos center = player.blockPosition();
        BlockState air = Blocks.AIR.defaultBlockState();
        Map<Block, Integer> ores = new LinkedHashMap<>();

        int top = Math.min(center.getY() + radius, level.getMaxY());
        for (BlockPos pos : BlockPos.betweenClosed(center.getX() - radius, level.getMinY(), center.getZ() - radius,
                center.getX() + radius, top, center.getZ() + radius)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Tags.BlockItems.ORES.block())) {
                ores.merge(state.getBlock(), 1, Integer::sum);
            } else if (!state.isAir() && !state.is(Blocks.BEDROCK)) {
                level.setBlock(pos, air, Block.UPDATE_CLIENTS);
            }
        }

        source.sendSuccess(() -> Component.literal("Cleared a radius of " + radius + " down to y=" + level.getMinY())
                .withStyle(ChatFormatting.GREEN), false);
        ores.forEach((ore, count) -> source.sendSuccess(() -> Component.literal(count + " ")
                .append(ore.getName()).withStyle(ChatFormatting.GRAY), false));
        return 1;
    }
}
