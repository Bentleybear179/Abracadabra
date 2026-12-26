package net.bentleybear.abracadabra.buildinggadgets.common.commands;

import net.bentleybear.abracadabra.Abracadabra;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public class BuildingGadgetsCommands {
    public static void registerCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> builder = Commands.literal(Abracadabra.MODID);
        registerCommand(builder, "redprints", RedprintCommand::register);
        event.getDispatcher().register(builder);
    }

    private static void registerCommand(
        LiteralArgumentBuilder<CommandSourceStack> root, String name, Consumer<LiteralArgumentBuilder<CommandSourceStack>> consumer
    ) {
        LiteralArgumentBuilder<CommandSourceStack> subCommand = Commands.literal(name);
        consumer.accept(subCommand);
        root.then(subCommand);
    }
}
