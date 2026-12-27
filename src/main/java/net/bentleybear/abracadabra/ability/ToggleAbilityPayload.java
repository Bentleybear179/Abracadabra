package net.bentleybear.abracadabra.ability;

import net.minecraft.world.entity.player.Inventory;
import net.bentleybear.abracadabra.Abracadabra;


import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent by the tool settings screen or an ability key: step one ability on the item in
 * inventory slot {@code slot} (0-35, armor 36-39, offhand 40) to its next setting.
 */
@EventBusSubscriber(modid = Abracadabra.MODID)
public record ToggleAbilityPayload(int slot, Ability ability) implements CustomPacketPayload {

    public static final Type<ToggleAbilityPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "toggle_ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleAbilityPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ToggleAbilityPayload::slot,
            Ability.STREAM_CODEC, ToggleAbilityPayload::ability,
            ToggleAbilityPayload::new);

    @Override
    public Type<ToggleAbilityPayload> type() {
        return TYPE;
    }

    /** Sent by the tool settings screen: bind a key or mouse button to an ability, or unbind it if the key is -1. */
    public record Bind(int slot, Ability ability, int key) implements CustomPacketPayload {

        public static final Type<Bind> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "bind_ability"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Bind> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Bind::slot,
                Ability.STREAM_CODEC, Bind::ability,
                ByteBufCodecs.VAR_INT, Bind::key,
                Bind::new);

        @Override
        public Type<Bind> type() {
            return TYPE;
        }
    }

    /** Sent by the slider of an ability: set an ability to a level, 0 for off. */
    public record SetLevel(int slot, Ability ability, int level) implements CustomPacketPayload {

        public static final Type<SetLevel> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "set_ability_level"));

        public static final StreamCodec<RegistryFriendlyByteBuf, SetLevel> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SetLevel::slot,
                Ability.STREAM_CODEC, SetLevel::ability,
                ByteBufCodecs.VAR_INT, SetLevel::level,
                SetLevel::new);

        @Override
        public Type<SetLevel> type() {
            return TYPE;
        }
    }

    /** Sent by the settings screen: flip one of an ability's options (ModAbilities.ANYWHERE or HIDE_PREVIEW). */
    public record Option(int slot, Ability ability, int option) implements CustomPacketPayload {

        public static final Type<Option> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "ability_option"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Option> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Option::slot,
                Ability.STREAM_CODEC, Option::ability,
                ByteBufCodecs.VAR_INT, Option::option,
                Option::new);

        @Override
        public Type<Option> type() {
            return TYPE;
        }
    }

    /** Sent by an active ability's key: use it. */
    public record Activate(int slot, Ability ability) implements CustomPacketPayload {

        public static final Type<Activate> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "activate_ability"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Activate> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Activate::slot,
                Ability.STREAM_CODEC, Activate::ability,
                Activate::new);

        @Override
        public Type<Activate> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(TYPE, STREAM_CODEC, ToggleAbilityPayload::handle);
        registrar.playToServer(Bind.TYPE, Bind.STREAM_CODEC, ToggleAbilityPayload::handleBind);
        registrar.playToServer(SetLevel.TYPE, SetLevel.STREAM_CODEC, ToggleAbilityPayload::handleSetLevel);
        registrar.playToServer(Option.TYPE, Option.STREAM_CODEC, ToggleAbilityPayload::handleOption);
        registrar.playToServer(Activate.TYPE, Activate.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ItemStack stack = stack(player, payload.slot());
                boolean equipped = payload.slot() == player.getInventory().getSelectedSlot() || payload.slot() >= Inventory.INVENTORY_SIZE;
                if (equipped || ModAbilities.hasOption(stack, payload.ability(), ModAbilities.ANYWHERE)) {
                    ActiveAbilities.activate(player, stack, payload.ability());
                }
            }
        }));
    }

    private static void handleSetLevel(SetLevel payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ItemStack stack = stack(context.player(), payload.slot());
            Abilities abilities = ModAbilities.get(stack);
            if (!abilities.has(payload.ability())) return;
            int level = Math.clamp(payload.level(), 0, ModAbilities.maxSetting(stack, payload.ability()));
            stack.set(ModAbilities.ABILITIES.get(), abilities.set(payload.ability(), level));
        });
    }

    private static void handleOption(Option payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ItemStack stack = stack(context.player(), payload.slot());
            if (!payload.ability().isHeld() || !ModAbilities.get(stack).has(payload.ability())) return;
            Abilities options = stack.getOrDefault(ModAbilities.ABILITY_OPTIONS.get(), Abilities.NONE);
            int flipped = options.setting(payload.ability()) ^ payload.option() & (ModAbilities.ANYWHERE | ModAbilities.HIDE_PREVIEW);
            stack.set(ModAbilities.ABILITY_OPTIONS.get(), options.with(payload.ability(), flipped));
        });
    }

    /** The item in a slot, or empty if the slot number is out of range. */
    private static ItemStack stack(Player player, int slot) {
        return slot >= 0 && slot <= 40 ? player.getInventory().getItem(slot) : ItemStack.EMPTY;
    }

    private static void handle(ToggleAbilityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ItemStack stack = stack(player, payload.slot());
            Abilities abilities = ModAbilities.get(stack);
            if (!abilities.has(payload.ability()) || payload.ability() == Ability.FE_POWER) return;
            abilities = abilities.cycle(payload.ability(), ModAbilities.maxSetting(stack, payload.ability()));
            stack.set(ModAbilities.ABILITIES.get(), abilities);
            int setting = abilities.setting(payload.ability());
            player.sendOverlayMessage(payload.ability().displayName().copy().append(": ")
                    .append(payload.ability().settingName(setting))
                    .withStyle(setting > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
        });
    }

    private static void handleBind(Bind payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ItemStack stack = stack(context.player(), payload.slot());
            if (!ModAbilities.get(stack).has(payload.ability())) return;
            Abilities keys = ModAbilities.keys(stack);
            keys = payload.key() == -1 ? keys.without(payload.ability()) : keys.with(payload.ability(), payload.key());
            if (keys.settings().isEmpty()) {
                stack.remove(ModAbilities.ABILITY_KEYS.get());
            } else {
                stack.set(ModAbilities.ABILITY_KEYS.get(), keys);
            }
        });
    }
}
