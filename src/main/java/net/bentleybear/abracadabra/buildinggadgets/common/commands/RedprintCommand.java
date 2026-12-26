package net.bentleybear.abracadabra.buildinggadgets.common.commands;

import net.minecraft.commands.CommandPermissionLevels;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendCopyDataPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.MiscHelpers;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.TagPos;
import com.google.common.collect.BiMap;
import net.minecraft.commands.arguments.StringArgument;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

public class RedprintCommand {
    public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
        subCommand.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_ALL))
            .then(Commands.literal("list").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_ALL)).executes(p_258233_ -> listRedprints(p_258233_.getSource())))
            .then(
                Commands.literal("remove")
                    .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_ADMINS))
                    .then(
                        Commands.argument("name", StringArgument.word())
                            .executes(p_258232_ -> removeRedprint(p_258232_.getSource(), StringArgument.getString(p_258232_, "name")))
                    )
            )
            .then(
                Commands.literal("give")
                    .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_ADMINS))
                    .then(
                        Commands.argument("name", StringArgument.word())
                            .then(
                                Commands.argument("targets", EntityArgument.player())
                                    .executes(
                                        p_258232_ -> giveRedprint(
                                            p_258232_.getSource(), StringArgument.getString(p_258232_, "name"), EntityArgument.getPlayer(p_258232_, "targets")
                                        )
                                    )
                            )
                    )
            );
    }

    private static int listRedprints(CommandSourceStack pSource) {
        GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(pSource.getPlayer().level().getServer()).overworld());
        BiMap<UUID, String> redmaps = bg2Data.getRedprintLookup();

        for (Entry<UUID, String> entry : redmaps.entrySet()) {
            pSource.sendSuccess(() -> Component.literal(entry.getValue()), false);
        }

        return redmaps.size();
    }

    private static int removeRedprint(CommandSourceStack pSource, String name) {
        GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(pSource.getPlayer().level().getServer()).overworld());
        if (bg2Data.removeFromRedprints(name)) {
            pSource.sendSuccess(() -> Component.translatable("building_gadgets.abracadabra.messages.redprintremovesuccess", name), false);
        } else {
            pSource.sendSuccess(() -> Component.translatable("building_gadgets.abracadabra.messages.redprintremovefail", name), false);
        }

        return 1;
    }

    private static int giveRedprint(CommandSourceStack pSource, String name, ServerPlayer serverPlayer) {
        GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(pSource.getPlayer().level().getServer()).overworld());
        UUID sourceUUID = bg2Data.getRedprintUUIDfromName(name);
        if (sourceUUID == null) {
            pSource.sendSuccess(() -> Component.translatable("building_gadgets.abracadabra.messages.redprintgivefail", name, serverPlayer.getDisplayName()), false);
            MiscHelpers.playSound(serverPlayer, Holder.direct(SoundEvents.WAXED_SIGN_INTERACT_FAIL));
            return 0;
        } else {
            ItemStack newRedprint = new ItemStack(Registration.Redprint.get());
            UUID targetUUID = GadgetNBT.getUUID(newRedprint);
            ArrayList<StatePos> buildList = bg2Data.getCopyPasteList(sourceUUID, false);
            GadgetNBT.setCopyUUID(newRedprint);
            bg2Data.addToCopyPaste(targetUUID, buildList);
            ArrayList<TagPos> teMap = bg2Data.peekTEMap(sourceUUID);
            ArrayList<TagPos> copiedMap = new ArrayList<>(Objects.requireNonNullElseGet(teMap, ArrayList::new));
            bg2Data.addToTEMap(targetUUID, copiedMap);
            GadgetNBT.setTemplateName(newRedprint, name);
            CompoundTag tag = bg2Data.getCopyPasteListAsNBTMap(targetUUID, false);
            serverPlayer.connection.send(new SendCopyDataPayload(targetUUID, GadgetNBT.getCopyUUID(newRedprint), tag));
            serverPlayer.addItem(newRedprint);
            MiscHelpers.playSound(serverPlayer, Holder.direct(SoundEvents.ENCHANTMENT_TABLE_USE));
            return 1;
        }
    }
}
