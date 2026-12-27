package net.bentleybear.abracadabra.client;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.bentleybear.abracadabra.furnace.FurnaceItem;
import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Abilities;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.GearKind;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.ability.ToggleAbilityPayload;
import net.bentleybear.abracadabra.gadget.Gadgets;
import net.bentleybear.abracadabra.gadget.TimeWandItem;
import net.bentleybear.abracadabra.gadget.WandItem;
import net.bentleybear.abracadabra.casting.CastingBlock;
import net.bentleybear.abracadabra.casting.SpoutBlock;
import net.bentleybear.abracadabra.machine.MachineBlock;
import net.bentleybear.abracadabra.machine.MachineMenu;
import net.bentleybear.abracadabra.machine.MachineType;
import net.bentleybear.abracadabra.machine.Machines;
import net.bentleybear.abracadabra.item.PotionCanisterItem;

import net.minecraft.resources.Identifier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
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

    /** Sneak-right-clicking upgraded gear opens the settings screen on that item, and scanners draw what they find. */
    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        ModAbilities.openSettings = hand -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || minecraft.gui.screen() != null) return;
            int slot = hand == InteractionHand.MAIN_HAND ? minecraft.player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
            minecraft.gui.setScreen(new AbilitySettingsScreen(slot));
        };
        ModAbilities.showScan = (player, ability) -> {
            if (ability == Ability.ORE_SCANNER) OreScanner.start(player, 12, 200);
            if (ability == Ability.MOB_SCANNER) MobScanner.start(player);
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

    /** The attack key is still down since it last used an ability. */
    private static boolean held;

    /**
     * Abilities set to left-click are used once per click. A wand does that instead of hitting or breaking something,
     * a tool on top of it, without a complaint if the ability is on cooldown. Not while sneaking.
     */
    @SubscribeEvent
    static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        Player player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null || player.isShiftKeyDown()) return;
        ItemStack stack = player.getMainHandItem();
        boolean used = false;
        for (Ability ability : ModAbilities.get(stack).settings().keySet()) {
            if (!ModAbilities.usedBy(stack, ability, ModAbilities.LEFT_CLICK)
                    || ModAbilities.cooldownLeft(stack, ability, player.level().getGameTime()) > 0) continue;
            used = true;
            if (held) continue;
            ModAbilities.showScan.accept(player, ability);
            ClientPacketDistributor.sendToServer(new ToggleAbilityPayload.Activate(player.getInventory().getSelectedSlot(), ability));
        }
        if (!used) return;
        if (stack.getItem() instanceof WandItem) {
            event.setCanceled(true);
            event.setSwingHand(!held);
        }
        held = true;
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (!Minecraft.getInstance().options.keyAttack.isDown()) held = false;
    }

    private static void pressed(int code) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.gui.screen() != null) return;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot <= Inventory.SLOT_OFFHAND; slot++) {
            ItemStack stack = inventory.getItem(slot);
            // Items in use, and those with an ability that works from anywhere in the inventory.
            boolean equipped = slot == inventory.getSelectedSlot() || slot >= Inventory.INVENTORY_SIZE;
            for (var entry : ModAbilities.keys(stack).settings().entrySet()) {
                Ability ability = entry.getKey();
                if (entry.getValue() != code || !ModAbilities.get(stack).has(ability)) continue;
                // These two only count while playing with the item in hand: onAttack, ActiveAbilities.rightClick and WandItem.
                if (ability.usedWithClick() && (code == ModAbilities.LEFT_CLICK || code == ModAbilities.RIGHT_CLICK)) continue;
                if (!equipped && !ModAbilities.hasOption(stack, ability, ModAbilities.ANYWHERE)) continue;
                if (!ability.usedWithKey()) {
                    ClientPacketDistributor.sendToServer(new ToggleAbilityPayload(slot, ability));
                    continue;
                }
                // Active abilities: the server checks the cooldown; the ore scanners also draw here.
                if (ModAbilities.isOn(stack, ability) && ModAbilities.cooldownLeft(stack, ability, player.level().getGameTime()) == 0) {
                    ModAbilities.showScan.accept(player, ability);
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
            tooltip.add(upgrade.description(ItemStack.EMPTY).copy().withStyle(ChatFormatting.GRAY));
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

        if (stack.getItem() instanceof BlockItem item && (item.getBlock() instanceof CastingBlock || item.getBlock() instanceof SpoutBlock)) {
            tooltip.add(Component.translatable(item.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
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
            addStored(stack, tooltip);
            return;
        }
        if (stack.getItem() instanceof FurnaceItem) {
            addStored(stack, tooltip);
            return;
        }

        Abilities abilities = ModAbilities.get(stack);
        // A battery shows up as the power it holds.
        if (ModAbilities.hasSettings(stack)) {
            tooltip.add(Component.translatable("tooltip.abracadabra.abilities").withStyle(ChatFormatting.GOLD));
            for (Ability ability : Ability.values()) {
                if (!abilities.has(ability) || ability == Ability.FE_POWER) continue;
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
                    if (ability.isLayered()) {
                        line = line.copy().append(" (" + ModAbilities.upgrades(stack, ability) + "/" + ability.maxUpgrades(stack) + ")");
                    }
                    tooltip.add(line.copy().withStyle(ChatFormatting.DARK_AQUA));
                }
            } else {
                tooltip.add(Component.translatable("tooltip.abracadabra.can_add_hint", addable.size()).withStyle(ChatFormatting.DARK_AQUA));
            }
        }
        if (ModAbilities.hasSettings(stack)) {
            tooltip.add(Component.translatable("tooltip.abracadabra.abilities_key").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** Upgrades the Upgrade Station would still accept for this item (the same checks as ModAbilities.install). */
    private static List<Ability> addable(ItemStack stack) {
        Abilities abilities = ModAbilities.get(stack);
        List<Ability> list = new ArrayList<>();
        for (Ability ability : Ability.values()) {
            if (!ability.fits(stack) || ModAbilities.upgrades(stack, ability) >= ability.maxUpgrades(stack)) continue;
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
        if (ability == Ability.FE_POWER) return Component.translatable("tooltip.abracadabra.gem_gear");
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

    /** Power and fluid in a machine that was picked up with a wrench. The game lists its items itself. */
    private static void addStored(ItemStack stack, List<Component> tooltip) {
        var stored = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (stored == null) return;
        CompoundTag data = stored.copyTagWithoutId();
        int energy = data.getCompoundOrEmpty("energy").getIntOr("energy", 0);
        if (energy > 0) {
            tooltip.add(Component.translatable("tooltip.abracadabra.stored_power", String.format("%,d", energy)).withStyle(ChatFormatting.GREEN));
        }
        for (String tank : List.of("tank", "molten")) {
            CompoundTag fluid = data.getCompoundOrEmpty(tank).getListOrEmpty("stacks").getCompoundOrEmpty(0);
            int amount = fluid.getIntOr("amount", 0);
            Identifier id = Identifier.tryParse(fluid.getStringOr("id", ""));
            if (amount > 0 && id != null) {
                tooltip.add(Component.translatable("tooltip.abracadabra.stored_fluid", new FluidStack(BuiltInRegistries.FLUID.getValue(id), amount).getHoverName(),
                        String.format("%,d", amount)).withStyle(ChatFormatting.GREEN));
            }
        }
    }
}
