package net.bentleybear.abracadabra.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Abilities;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.ability.UpgradeStationMenu;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The Upgrade Station: gear, upgrade and gem slots on the left, the gear's installed upgrades on the right. */
public class UpgradeStationScreen extends AbstractContainerScreen<UpgradeStationMenu> {

    private static final Identifier BACKGROUND =
            Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/upgrade_station.png");
    private static final int ICONS_LEFT = 51;
    private static final int ICONS_TOP = 18;
    private static final int ICONS_PER_ROW = 6;

    /** Greyed-out examples cycled in the empty slots, one a second. */
    private static final List<String> GEMS = List.of("ruby", "sapphire", "peridot");
    private static final List<ItemStack> GEAR_EXAMPLES = Stream.of("pickaxe", "sword", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots")
            .map(name -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "allthemodium_" + name))))
            .toList();

    public UpgradeStationScreen(UpgradeStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    private List<Ability> installed() {
        Abilities abilities = ModAbilities.get(menu.gear());
        List<Ability> list = new ArrayList<>();
        for (Ability ability : Ability.values()) {
            if (abilities.has(ability)) list.add(ability);
        }
        return list;
    }

    private int iconX(int i) {
        return leftPos + ICONS_LEFT + 18 * (i % ICONS_PER_ROW);
    }

    private int iconY(int i) {
        return topPos + ICONS_TOP + 18 * (i / ICONS_PER_ROW);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
    }

    private static Identifier icon(Ability ability) {
        String name = ability == Ability.HAMMER ? "hammer3" : ability.id();
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/ability/" + name + ".png");
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);

        // Empty slots show a greyed-out example of what goes in them.
        int second = (int) (Util.getMillis() / 1000);
        var upgrades = new ArrayList<>(ModAbilities.UPGRADES.values());
        ghost(graphics, UpgradeStationMenu.GEAR_SLOT, GEAR_EXAMPLES.get(second % GEAR_EXAMPLES.size()));
        ghost(graphics, UpgradeStationMenu.UPGRADE_SLOT, new ItemStack(upgrades.get(second % upgrades.size()).get()));
        ghost(graphics, UpgradeStationMenu.FUEL_SLOT, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(Abracadabra.MODID, GEMS.get(second % GEMS.size())))));
    }

    private void ghost(GuiGraphicsExtractor graphics, int slotIndex, ItemStack example) {
        Slot slot = menu.getSlot(slotIndex);
        if (slot.hasItem()) return;
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        graphics.fakeItem(example, x, y);
        graphics.fill(x, y, x + 16, y + 16, 0xA08B8B8B);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        super.extractRenderState(graphics);
        ItemStack gear = menu.gear();
        List<Ability> installed = installed();

        for (int i = 0; i < installed.size(); i++) {
            Ability ability = installed.get(i);
            int x = iconX(i);
            int y = iconY(i);
            graphics.blit(GuiPipeline.TEXTURED, icon(ability), x, y, 0, 0, 16, 16, 16, 16);
            if (ModAbilities.upgrades(gear, ability) > 1) {
                graphics.text(font, String.valueOf(ModAbilities.upgrades(gear, ability)), x + 17 - font.width(String.valueOf(ModAbilities.upgrades(gear, ability))), y + 9, 0xFFFFFFFF, true);
            }
            if (inside(mouseX, mouseY, x, y)) {
                graphics.fill(x, y, x + 16, y + 16, 0x60FF4040);
                List<Component> lines = new ArrayList<>();
                lines.add(ability.displayName().copy().withStyle(ChatFormatting.GOLD));
                lines.add(Component.translatable("ability.abracadabra." + ability.id() + ".desc").withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable(ModAbilities.upgrades(gear, ability) > 1 ? "screen.abracadabra.station_remove_one" : "screen.abracadabra.station_remove")
                        .withStyle(ChatFormatting.RED));
                graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mouseX, mouseY);
            }
        }

        // What goes in the empty slots.
        Slot hoveredSlot = getHoveredSlot() == null ? null : getHoveredSlot().slot();
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index <= UpgradeStationMenu.FUEL_SLOT) {
            String key = switch (hoveredSlot.index) {
                case UpgradeStationMenu.GEAR_SLOT -> "screen.abracadabra.station_gear_slot";
                case UpgradeStationMenu.UPGRADE_SLOT -> "screen.abracadabra.station_upgrade_slot";
                default -> "screen.abracadabra.station_fuel_slot";
            };
            graphics.setTooltipForNextFrame(font, Component.translatable(key), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        List<Ability> installed = installed();
        for (int i = 0; i < installed.size(); i++) {
            if (inside(event.x(), event.y(), iconX(i), iconY(i))) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, installed.get(i).ordinal());
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
