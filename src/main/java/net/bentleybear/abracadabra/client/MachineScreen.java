package net.bentleybear.abracadabra.client;

import java.util.ArrayList;
import java.util.List;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.machine.MachineBlockEntity;
import net.bentleybear.abracadabra.machine.MachineMenu;
import net.bentleybear.abracadabra.machine.MachineSetting;
import net.bentleybear.abracadabra.machine.MachineType;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import net.neoforged.neoforge.fluids.FluidStack;

/** The screen of any machine. Its size and buttons follow from the machine's slots and settings. */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {

    private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
    private static final int OFF_TINT = 0xFF606060;
    private static final int GAUGE_HEIGHT = 60;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, menu.inventoryY() + 83);
        inventoryLabelY = menu.inventoryY() - 11;
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < menu.type.settings.size(); i++) {
            addRenderableWidget(new SettingButton(i, leftPos + menu.buttonX(i), topPos + menu.buttonY(i)));
        }
    }

    private static Identifier texture(String icon) {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/machine/" + icon.replace('-', '_') + ".png");
    }

    /** Left-click for the next value, right-click for the one before; shift takes steps of ten. */
    private class SettingButton extends AbstractButton {
        private final int index;
        private final MachineSetting setting;

        SettingButton(int index, int x, int y) {
            super(x, y, 18, 18, menu.type.settings.get(index).title());
            this.index = index;
            this.setting = menu.type.settings.get(index);
        }

        @Override
        protected boolean isValidClickButton(MouseButtonInfo button) {
            return button.isLeftMouse() || button.isRightMouse();
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            click(event.isRightMouse(), event.hasShiftDown());
        }

        @Override
        public void onPress(InputWithModifiers input) {
            click(false, input.hasShiftDown());
        }

        private void click(boolean right, boolean shift) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MachineMenu.buttonId(index, right, shift));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            int value = menu.setting(index);
            String icon = setting.icon(value);
            int tint = setting.isSwitch() && value == 0 ? OFF_TINT : -1;
            graphics.blit(GuiPipeline.TEXTURED, texture(icon == null ? "blank" : icon), getX() + 1, getY() + 1, 0, 0, 16, 16, 16, 16, tint);
            if (icon == null) {
                String text = Integer.toString(value);
                graphics.text(font, text, getX() + 9 - font.width(text) / 2, getY() + 5, numberColor(), false);
            }
            if (isHovered()) {
                graphics.outline(getX(), getY(), 18, 18, 0xFFFFFFFF);
                graphics.setComponentTooltipForNextFrame(font, tooltip(value), graphics.mouseX(), graphics.mouseY());
            }
        }

        /** X, Y and Z in the usual red, green and blue. */
        private int numberColor() {
            String name = setting.name();
            return name.endsWith("_X") ? 0xFFB02020 : name.endsWith("_Y") ? 0xFF207020 : name.endsWith("_Z") ? 0xFF2030B0 : 0xFF303030;
        }

        private List<Component> tooltip(int value) {
            List<Component> lines = new ArrayList<>();
            lines.add(setting.isAction() ? setting.title()
                    : Component.translatable("machine_setting.abracadabra.line", setting.title(), setting.valueName(value).copy().withStyle(ChatFormatting.AQUA)));
            lines.add(setting.description().copy().withStyle(ChatFormatting.GRAY));
            if (!setting.isAction() && setting.icon(value) == null) {
                lines.add(Component.translatable("machine_setting.abracadabra.number_hint").withStyle(ChatFormatting.DARK_GRAY));
            }
            return lines;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    // --------------------------------------------------
    // BACKGROUND, GAUGES AND STATUS
    // --------------------------------------------------

    private static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x + 1, y, x + width - 1, y + height, 0xFF000000);
        graphics.fill(x, y + 1, x + width, y + height - 1, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF555555);
        graphics.fill(x + 1, y + 1, x + width - 3, y + height - 3, 0xFFFFFFFF);
        graphics.fill(x + 3, y + 3, x + width - 3, y + height - 3, 0xFFC6C6C6);
    }

    private int gauges() {
        return (menu.type.hasEnergy() ? 1 : 0) + (menu.type.hasFluid() ? 1 : 0);
    }

    /** The gauges are on a tab at the left of the screen. */
    private int gaugeX(int index) {
        return leftPos - 16 * gauges() - 2 + 16 * index;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        if (gauges() > 0) panel(graphics, leftPos - 16 * gauges() - 7, topPos + 4, 16 * gauges() + 10, GAUGE_HEIGHT + 10);
        panel(graphics, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            graphics.blitSprite(GuiPipeline.TEXTURED, SLOT, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18);
            if (slot instanceof MachineMenu.FilterSlot) {
                graphics.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0x405070E0);
            }
        }
        int next = 0;
        if (menu.type.hasEnergy()) {
            gauge(graphics, gaugeX(next++), menu.energy(), MachineBlockEntity.ENERGY_CAPACITY, 0xFFD02020,
                    Component.translatable("screen.abracadabra.machine_energy", menu.energy(), MachineBlockEntity.ENERGY_CAPACITY));
        }
        if (menu.type.hasFluid()) {
            int amount = menu.fluidAmount();
            int color = 0xFF000000 | menu.fluid().defaultFluidState().createLegacyBlock().getBlock().defaultMapColor().col;
            Component name = amount == 0 ? Component.translatable("screen.abracadabra.machine_no_fluid")
                    : new FluidStack(menu.fluid(), amount).getHoverName();
            gauge(graphics, gaugeX(next), amount, MachineBlockEntity.TANK_CAPACITY, color,
                    Component.translatable("screen.abracadabra.machine_fluid", name, amount, MachineBlockEntity.TANK_CAPACITY));
        }
    }

    private void gauge(GuiGraphicsExtractor graphics, int x, int amount, int capacity, int color, Component tooltip) {
        int y = topPos + 9;
        graphics.fill(x, y, x + 12, y + GAUGE_HEIGHT, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 12, y + GAUGE_HEIGHT, 0xFF8B8B8B);
        int inside = GAUGE_HEIGHT - 2;
        int filled = amount == 0 ? 0 : Math.max(1, (int) ((long) inside * amount / capacity));
        graphics.fill(x + 1, y + 1 + inside - filled, x + 11, y + 1 + inside, color);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (mouseX >= x && mouseX < x + 12 && mouseY >= y && mouseY < y + GAUGE_HEIGHT) {
            graphics.setTooltipForNextFrame(font, tooltip, mouseX, mouseY);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        if (menu.type.hasStatus()) graphics.text(font, status(), leftPos + 8, topPos + menu.statusY(), 0xFF404040, false);
        Slot hovered = getHoveredSlot() == null ? null : getHoveredSlot().slot();
        if (hovered instanceof MachineMenu.FilterSlot && !hovered.hasItem() && menu.getCarried().isEmpty()) {
            graphics.setTooltipForNextFrame(font, Component.translatable("screen.abracadabra.machine_filter_slot"), graphics.mouseX(), graphics.mouseY());
        }
    }

    private Component status() {
        int status = menu.status();
        MachineType type = menu.type;
        String key = "screen.abracadabra.machine_status.";
        return switch (type) {
            case SIMPLE_SWAPPER, ADVANCED_SWAPPER -> Component.translatable(key + "swapper." + status);
            case SIMPLE_SENSOR, ADVANCED_SENSOR -> Component.translatable(key + "sensor." + (status & 1), status >> 1);
            case ITEM_COLLECTOR -> Component.translatable(key + "collector." + status);
            case PLAYER_ACCESSOR -> Component.translatable(key + "accessor." + status);
            case EXPERIENCE_HOLDER -> Component.translatable(key + "experience", MachineMenu.levelFor(status), status);
            default -> Component.translatable(key + "generator." + (status > 0 ? 1 : 0), type == MachineType.LAVA_GENERATOR ? 400 : 40);
        };
    }
}
