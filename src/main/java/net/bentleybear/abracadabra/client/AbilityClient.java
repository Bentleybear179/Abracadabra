package net.bentleybear.abracadabra.client;

import java.util.List;

import org.lwjgl.glfw.GLFW;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Abilities;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.GearKind;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.ability.ToggleAbilityPayload;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Opening the settings screen, ability keys, and the ability lines in item tooltips. */
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public final class AbilityClient {

    private AbilityClient() {
    }

    /** Sneak-right-clicking upgraded gear opens the settings screen on that item. */
    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        ModAbilities.openSettings = hand -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || minecraft.screen != null) return;
            int slot = hand == InteractionHand.MAIN_HAND ? minecraft.player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
            minecraft.setScreen(new AbilitySettingsScreen(slot));
        };
    }

    /** Ability keys: toggle (or, for active abilities, use) every bound ability on the held item and worn armor. */
    @SubscribeEvent
    static void onKey(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_PRESS) pressed(event.getKey());
    }

    /** The same for mouse buttons bound to abilities. */
    @SubscribeEvent
    static void onMouseButton(InputEvent.MouseButton.Post event) {
        if (event.getAction() == GLFW.GLFW_PRESS) pressed(ModAbilities.mouseCode(event.getButton()));
    }

    private static void pressed(int code) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.screen != null) return;
        Inventory inventory = player.getInventory();
        for (int slot : new int[] {inventory.getSelectedSlot(), 36, 37, 38, 39, Inventory.SLOT_OFFHAND}) {
            ItemStack stack = inventory.getItem(slot);
            for (var entry : ModAbilities.keys(stack).settings().entrySet()) {
                Ability ability = entry.getKey();
                if (entry.getValue() != code || !ModAbilities.get(stack).has(ability)) continue;
                if (!ability.usedWithKey()) {
                    ClientPacketDistributor.sendToServer(new ToggleAbilityPayload(slot, ability));
                    continue;
                }
                // Active abilities: the server checks the cooldown; the ore scanners also draw here.
                if (ModAbilities.isOn(stack, ability) && ModAbilities.cooldownLeft(stack, ability, player.level().getGameTime()) == 0) {
                    if (ability == Ability.ORE_SCANNER) OreScanner.start(player, 12, 200);
                    if (ability == Ability.ORE_XRAY) OreScanner.start(player, 32, 600);
                }
                ClientPacketDistributor.sendToServer(new ToggleAbilityPayload.Activate(slot, ability));
            }
        }
    }

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> tooltip = event.getToolTip();

        Ability upgrade = ModAbilities.abilityOf(stack);
        if (upgrade != null) {
            tooltip.add(Component.translatable("ability.abracadabra." + upgrade.id() + ".desc").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.abracadabra.upgrade_fits", fitsText(upgrade)).withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        Abilities abilities = ModAbilities.get(stack);
        if (abilities.settings().isEmpty()) return;
        tooltip.add(Component.translatable("tooltip.abracadabra.abilities").withStyle(ChatFormatting.GOLD));
        for (Ability ability : Ability.values()) {
            if (!abilities.has(ability)) continue;
            int setting = abilities.setting(ability);
            tooltip.add(Component.literal(" ").append(ability.displayName()).append(": ").append(ability.settingName(setting))
                    .withStyle(setting > 0 ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("tooltip.abracadabra.abilities_key")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    /** For example "Pickaxe, Shovel, Hoe (vibranium and up)". */
    private static Component fitsText(Ability ability) {
        var text = Component.empty();
        boolean first = true;
        for (GearKind kind : GearKind.values()) {
            if (!ability.kinds().contains(kind)) continue;
            if (!first) text.append(", ");
            text.append(Component.translatable("gear.abracadabra." + kind.name().toLowerCase()));
            first = false;
        }
        return text.append(" ").append(Component.translatable("tooltip.abracadabra.min_tier." + ability.minTier()));
    }
}
