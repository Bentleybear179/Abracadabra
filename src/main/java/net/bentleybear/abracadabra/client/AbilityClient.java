package net.bentleybear.abracadabra.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Abilities;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.GearKind;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.ability.ToggleAbilityPayload;
import net.bentleybear.abracadabra.gadget.Gadgets;
import net.bentleybear.abracadabra.gadget.TimeWandItem;
import net.bentleybear.abracadabra.gadget.WandItem;
import net.bentleybear.abracadabra.machine.MachineBlock;
import net.bentleybear.abracadabra.machine.MachineMenu;
import net.bentleybear.abracadabra.machine.MachineType;
import net.bentleybear.abracadabra.machine.Machines;
import net.bentleybear.abracadabra.item.PotionCanisterItem;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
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
            if (minecraft.player == null || minecraft.gui.screen() != null) return;
            int slot = hand == InteractionHand.MAIN_HAND ? minecraft.player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
            minecraft.gui.setScreen(new AbilitySettingsScreen(slot));
        };
    }

    /** Ability keys: toggle (or, for active abilities, use) every bound ability on the held item and worn armor. */
    @SubscribeEvent
    static void onKey(InputEvent.Key event) {
        if (event.getAction() == InputConstants.PRESS) pressed(event.getKey());
    }

    /** The same for mouse buttons bound to abilities. */
    @SubscribeEvent
    static void onMouseButton(InputEvent.MouseButton.Post event) {
        if (event.getAction() == InputConstants.PRESS) pressed(ModAbilities.mouseCode(event.getButton()));
    }

    private static void pressed(int code) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.gui.screen() != null) return;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot <= Inventory.SLOT_OFFHAND; slot++) {
            ItemStack stack = inventory.getItem(slot);
            // Items in use, and wands with an ability that works from anywhere in the inventory.
            boolean equipped = slot == inventory.getSelectedSlot() || slot >= Inventory.INVENTORY_SIZE;
            if (!equipped && !(stack.getItem() instanceof WandItem)) continue;
            for (var entry : ModAbilities.keys(stack).settings().entrySet()) {
                Ability ability = entry.getKey();
                if (entry.getValue() != code || !ModAbilities.get(stack).has(ability)) continue;
                // Wands handle these two themselves (WandClient, WandItem).
                if (ability.isWandAbility() && (code == ModAbilities.LEFT_CLICK || code == ModAbilities.RIGHT_CLICK)) continue;
                if (!equipped && !ModAbilities.hasOption(stack, ability, ModAbilities.ANYWHERE)) continue;
                if (!ability.usedWithKey()) {
                    ClientPacketDistributor.sendToServer(new ToggleAbilityPayload(slot, ability));
                    continue;
                }
                // Active abilities: the server checks the cooldown; the ore scanners also draw here.
                if (ModAbilities.isOn(stack, ability) && ModAbilities.cooldownLeft(stack, ability, player.level().getGameTime()) == 0) {
                    if (ability == Ability.ORE_SCANNER) OreScanner.start(player, 12, 200);
                    if (ability == Ability.MOB_SCANNER) MobScanner.start(player);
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

        if (stack.is(ModAbilities.POTION_CANISTER.get())) {
            tooltip.add(Component.translatable("tooltip.abracadabra.potion_canister", PotionCanisterItem.amount(stack), PotionCanisterItem.CAPACITY)
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.abracadabra.potion_canister_hint").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        if (stack.is(ModAbilities.TIME_CRYSTAL.get())) {
            tooltip.add(Component.translatable("tooltip.abracadabra.time_crystal").withStyle(ChatFormatting.GRAY));
            return;
        }

        if (stack.is(Gadgets.TIME_WAND.get())) {
            tooltip.add(Component.translatable("item.abracadabra.time_wand.desc").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.abracadabra.time_fluid", String.format("%,d", TimeWandItem.fluid(stack)), String.format("%,d", TimeWandItem.CAPACITY))
                    .withStyle(ChatFormatting.GREEN));
            tooltip.add(Component.translatable("tooltip.abracadabra.time_wand_hint").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof MachineBlock machine) {
            tooltip.add(Component.translatable("block.abracadabra." + machine.type.id() + ".desc").withStyle(ChatFormatting.GRAY));
            if (machine.type == MachineType.SIMPLE_SWAPPER || machine.type == MachineType.ADVANCED_SWAPPER) {
                tooltip.add(Component.translatable("tooltip.abracadabra.swapper_link").withStyle(ChatFormatting.DARK_GRAY));
            }
            Integer experience = stack.get(Machines.STORED_EXPERIENCE.get());
            if (experience != null) {
                tooltip.add(Component.translatable("tooltip.abracadabra.stored_experience", MachineMenu.levelFor(experience), experience)
                        .withStyle(ChatFormatting.GREEN));
            }
            return;
        }

        Abilities abilities = ModAbilities.get(stack);
        if (!abilities.settings().isEmpty()) {
            tooltip.add(Component.translatable("tooltip.abracadabra.abilities").withStyle(ChatFormatting.GOLD));
            for (Ability ability : Ability.values()) {
                if (!abilities.has(ability)) continue;
                int setting = abilities.setting(ability);
                tooltip.add(Component.literal(" ").append(ability.displayName()).append(": ").append(ability.settingName(setting))
                        .withStyle(setting > 0 ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
            }
        }

        // Upgrades that could still go on: the full list while Shift is held.
        List<Ability> addable = addable(stack);
        if (!addable.isEmpty()) {
            if (Minecraft.getInstance().hasShiftDown()) {
                tooltip.add(Component.translatable("tooltip.abracadabra.can_add").withStyle(ChatFormatting.AQUA));
                for (Ability ability : addable) {
                    Component line = Component.literal(" ").append(ability.displayName());
                    if (ability.maxUpgrades() > 1) {
                        line = line.copy().append(" (" + ModAbilities.upgrades(stack, ability) + "/" + ability.maxUpgrades() + ")");
                    }
                    tooltip.add(line.copy().withStyle(ChatFormatting.DARK_AQUA));
                }
            } else {
                tooltip.add(Component.translatable("tooltip.abracadabra.can_add_hint", addable.size()).withStyle(ChatFormatting.DARK_AQUA));
            }
        }
        if (!abilities.settings().isEmpty()) {
            tooltip.add(Component.translatable("tooltip.abracadabra.abilities_key").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** Upgrades the Upgrade Station would still accept for this item (the same checks as ModAbilities.install). */
    private static List<Ability> addable(ItemStack stack) {
        Abilities abilities = ModAbilities.get(stack);
        List<Ability> list = new ArrayList<>();
        for (Ability ability : Ability.values()) {
            if (!ability.fits(stack) || ModAbilities.upgrades(stack, ability) >= ability.maxUpgrades()) continue;
            boolean replaced = false;
            for (Ability other : Ability.values()) {
                if (other.upgradeOf() == ability && abilities.has(other)) replaced = true;
            }
            if (!replaced) list.add(ability);
        }
        return list;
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
