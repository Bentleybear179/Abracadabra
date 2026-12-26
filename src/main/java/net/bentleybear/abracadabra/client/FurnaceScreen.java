package net.bentleybear.abracadabra.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import net.bentleybear.abracadabra.furnace.FurnaceItem;
import net.bentleybear.abracadabra.furnace.FurnaceMenu;
import net.bentleybear.abracadabra.furnace.FurnaceSetting;
import net.bentleybear.abracadabra.furnace.FurnaceTier;
import net.bentleybear.abracadabra.furnace.TierFurnaceEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** The screen of any furnace, in the style of the machines' screen. The middle changes with the augments. */
public class FurnaceScreen extends AbstractContainerScreen<FurnaceMenu> {

    /** The arrow of a factory's column, empty and full, side by side. */
    private static final Identifier DOWN_ARROW = MachineScreen.texture("factory_arrow");
    /** Pictures for the empty augment slots. */
    private static final Identifier[] AUGMENTS = {MachineScreen.texture("augment_red"), MachineScreen.texture("augment_green"), MachineScreen.texture("augment_blue")};
    private static final String[] SIDE_ICONS = {"side_none", "side_input", "side_output", "side_both", "side_fuel"};
    private static final String[] REDSTONE_ICONS = {"redstoneignore", "redstonelow", "redstonehigh"};

    private final FurnaceTier tier;

    public FurnaceScreen(FurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176 + 2 * FurnaceMenu.LEFT, FurnaceMenu.INVENTORY_Y + FurnaceMenu.INVENTORY_HEIGHT);
        tier = menu.tier;
    }

    /** From the left of the inventory's panel. */
    private int screenX(int x) {
        return leftPos + FurnaceMenu.LEFT + x;
    }

    /** From the top of the furnace's panel. */
    private int screenY(int y) {
        return topPos + FurnaceMenu.PANEL_Y + y;
    }

    // --------------------------------------------------
    // BUTTONS
    // --------------------------------------------------

    @Override
    protected void init() {
        super.init();
        int y = 9;
        for (FurnaceSetting setting : new FurnaceSetting[] {FurnaceSetting.REDSTONE, FurnaceSetting.AUTO_INPUT, FurnaceSetting.AUTO_OUTPUT, FurnaceSetting.AUTO_SPLIT}) {
            addRenderableWidget(new SettingButton(setting, screenX(186), screenY(y), 16));
            y += 18;
        }
        // The furnace unfolded, as seen from the front, with the back in the corner.
        side(FurnaceSetting.SIDE_UP, 1, 0);
        side(FurnaceSetting.SIDE_LEFT, 0, 1);
        side(FurnaceSetting.SIDE_FRONT, 1, 1);
        side(FurnaceSetting.SIDE_RIGHT, 2, 1);
        side(FurnaceSetting.SIDE_DOWN, 1, 2);
        side(FurnaceSetting.SIDE_BACK, 2, 2);
    }

    private void side(FurnaceSetting setting, int column, int row) {
        addRenderableWidget(new SettingButton(setting, leftPos + 28 + 11 * column, screenY(25 + 11 * row), 10));
    }

    /** Left-click for the next value, right-click for the one before. Switches turn dark when off. */
    private class SettingButton extends AbstractButton {
        private final FurnaceSetting setting;

        SettingButton(FurnaceSetting setting, int x, int y, int size) {
            super(x, y, size, size, setting.title());
            this.setting = setting;
        }

        @Override
        protected boolean isValidClickButton(MouseButtonInfo button) {
            return button.isLeftMouse() || button.isRightMouse();
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            click(event.isRightMouse());
        }

        @Override
        public void onPress(InputWithModifiers input) {
            click(false);
        }

        private void click(boolean right) {
            if (menu.has(setting)) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, FurnaceMenu.buttonId(setting, right));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            if (!menu.has(setting)) return;
            int value = menu.setting(setting);
            String icon = setting.isSide() ? SIDE_ICONS[value] : setting == FurnaceSetting.REDSTONE ? REDSTONE_ICONS[value] : setting.name().toLowerCase(java.util.Locale.ROOT);
            boolean off = !setting.isSide() && setting != FurnaceSetting.REDSTONE && value == 0;
            graphics.blit(GuiPipeline.TEXTURED, MachineScreen.texture(icon), getX(), getY(), 0, 0, width, height, width, height, off ? MachineScreen.OFF_TINT : -1);
            if (!isHovered()) return;
            graphics.setComponentTooltipForNextFrame(font, List.of(
                    Component.translatable("machine_setting.abracadabra.line", setting.title(), setting.valueName(value).copy().withStyle(ChatFormatting.AQUA)),
                    setting.description().copy().withStyle(ChatFormatting.GRAY)), graphics.mouseX(), graphics.mouseY());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    // --------------------------------------------------
    // BACKGROUND
    // --------------------------------------------------

    /** The corners next to the title and the inventory aren't part of the screen. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        int margin = y < FurnaceMenu.PANEL_Y ? 20 : y < FurnaceMenu.PANEL_Y + FurnaceMenu.PANEL_HEIGHT ? 0 : FurnaceMenu.LEFT;
        return super.hasClickedOutside(mouseX, mouseY) || x < margin || x >= imageWidth - margin;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        MachineScreen.panel(graphics, leftPos + 20, topPos, imageWidth - 40, FurnaceMenu.PANEL_Y);
        MachineScreen.panel(graphics, leftPos + FurnaceMenu.LEFT, topPos + FurnaceMenu.INVENTORY_Y, 176, FurnaceMenu.INVENTORY_HEIGHT);
        MachineScreen.panel(graphics, leftPos, topPos + FurnaceMenu.PANEL_Y, imageWidth, FurnaceMenu.PANEL_HEIGHT);
        for (Slot slot : menu.slots) {
            if (!slot.isActive()) continue;
            int x = leftPos + slot.x - 1;
            int y = topPos + slot.y - 1;
            graphics.blit(GuiPipeline.TEXTURED, MachineScreen.SLOT, x, y, 0, 0, 18, 18, 256, 256);
            int augment = slot.index - TierFurnaceEntity.AUGMENT_RECIPES;
            if (augment >= 0 && augment < AUGMENTS.length && !slot.hasItem()) {
                graphics.blit(GuiPipeline.TEXTURED, AUGMENTS[augment], x + 1, y + 1, 0, 0, 16, 16, 16, 16);
            }
        }
        switch (menu.mode()) {
            case FURNACE -> furnace(graphics);
            case FACTORY -> factory(graphics);
            case GENERATOR -> flame(graphics, 79, 43);
        }
        powerBar(graphics);
    }

    private void flame(GuiGraphicsExtractor graphics, int x, int y) {
        x = screenX(x);
        y = screenY(y);
        graphics.blit(GuiPipeline.TEXTURED, MachineScreen.SLOT, x, y, 0, 18, 18, 18, 256, 256);
        int height = Math.ceilDiv(18 * menu.burn(), TierFurnaceEntity.FULL);
        if (height > 0) graphics.blit(GuiPipeline.TEXTURED, MachineScreen.SLOT, x, y + 18 - height, 18, 36 - height, 18, height, 256, 256);
    }

    /** The arrows, or a generator's flame, from the screen's corner. */
    public List<Rect2i> recipeAreas() {
        return switch (menu.mode()) {
            case FURNACE -> List.of(area(82, 36, 24, 16));
            case GENERATOR -> List.of(area(79, 43, 18, 18));
            case FACTORY -> IntStream.range(0, TierFurnaceEntity.FACTORY_COLUMNS).filter(tier::hasFactorySlot)
                    .mapToObj(column -> area(FurnaceMenu.columnX(column) + 1, 33, 15, 22)).toList();
        };
    }

    private static Rect2i area(int x, int y, int width, int height) {
        return new Rect2i(FurnaceMenu.LEFT + x, FurnaceMenu.PANEL_Y + y, width, height);
    }

    private void furnace(GuiGraphicsExtractor graphics) {
        flame(graphics, 55, 35);
        int x = screenX(82);
        int y = screenY(36);
        graphics.blit(GuiPipeline.TEXTURED, MachineScreen.ARROW, x, y, 79, 34, 24, 16, 256, 256);
        int width = Math.ceilDiv(24 * menu.progress(0), TierFurnaceEntity.FULL);
        if (width > 0) graphics.blitSprite(GuiPipeline.TEXTURED, MachineScreen.ARROW_PROGRESS, 24, 16, 0, 0, x, y, width, 16);
        if (MachineScreen.hovering(graphics, x, y, 24, 16)) progress(graphics, 0);
    }

    private void factory(GuiGraphicsExtractor graphics) {
        for (int column = 0; column < TierFurnaceEntity.FACTORY_COLUMNS; column++) {
            if (!tier.hasFactorySlot(column)) continue;
            int x = screenX(FurnaceMenu.columnX(column) + 1);
            int y = screenY(33);
            graphics.blit(GuiPipeline.TEXTURED, DOWN_ARROW, x, y, 0, 0, 15, 22, 30, 22);
            int height = Math.ceilDiv(22 * menu.progress(column), TierFurnaceEntity.FULL);
            if (height > 0) graphics.blit(GuiPipeline.TEXTURED, DOWN_ARROW, x, y, 15, 0, 15, height, 30, 22);
            if (MachineScreen.hovering(graphics, x, y, 15, 22)) progress(graphics, column);
        }
    }

    /** How far it is, and how fast the furnace is. */
    private void progress(GuiGraphicsExtractor graphics, int column) {
        List<Component> lines = new ArrayList<>();
        if (menu.progress(column) > 0) {
            lines.add(Component.translatable("screen.abracadabra.furnace.progress", 100 * menu.progress(column) / TierFurnaceEntity.FULL));
            if (column == 0 && menu.cookTime() > 0 && menu.mode() == TierFurnaceEntity.Mode.FURNACE) {
                lines.add(Component.translatable("screen.abracadabra.furnace.time", FurnaceItem.seconds(menu.cookTime())).withStyle(ChatFormatting.GRAY));
            }
        } else {
            lines.add(Component.translatable("tooltip.abracadabra.furnace.speed", FurnaceItem.seconds(tier.cookTime)));
        }
        if (tier.batch > 1) lines.add(Component.translatable("tooltip.abracadabra.furnace.batch", tier.batch).withStyle(ChatFormatting.GRAY));
        MachineScreen.recipeHint(lines);
        graphics.setTooltipForNextFrame(font, lines, Optional.empty(), graphics.mouseX(), graphics.mouseY());
    }

    /** A plain furnace has no use for power, so it has no bar. */
    private void powerBar(GuiGraphicsExtractor graphics) {
        if (menu.mode() == TierFurnaceEntity.Mode.FURNACE) return;
        int x = leftPos + 6;
        int y = screenY(9);
        graphics.blit(GuiPipeline.TEXTURED, MachineScreen.POWER_BAR, x, y, 0, 0, MachineScreen.BAR_WIDTH, MachineScreen.BAR_HEIGHT, 34, 72);
        int filled = MachineScreen.filled(menu.energy(), tier.energyCapacity());
        if (filled > 0) graphics.blit(GuiPipeline.TEXTURED, MachineScreen.POWER_BAR, x + 1, y + 71 - filled, 18, 70 - filled, 16, filled, 34, 72);
        if (!MachineScreen.hovering(graphics, x, y, MachineScreen.BAR_WIDTH, MachineScreen.BAR_HEIGHT)) return;
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("screen.abracadabra.machine_energy", MachineScreen.number(menu.energy()), MachineScreen.number(tier.energyCapacity())));
        String power = MachineScreen.number(menu.power());
        if (menu.mode() == TierFurnaceEntity.Mode.GENERATOR) {
            lines.add(Component.translatable("screen.abracadabra.machine_status.generator." + (menu.power() > 0 ? 1 : 0), power));
        } else if (menu.power() > 0) {
            lines.add(Component.translatable("screen.abracadabra.forger.using", power));
        }
        graphics.setTooltipForNextFrame(font, lines, Optional.empty(), graphics.mouseX(), graphics.mouseY());
    }

    // --------------------------------------------------
    // TEXT
    // --------------------------------------------------

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, MachineScreen.TEXT, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        Slot hovered = getHoveredSlot() == null ? null : getHoveredSlot().slot();
        if (hovered == null || hovered.hasItem() || !menu.getCarried().isEmpty()) return;
        int augment = hovered.index - TierFurnaceEntity.AUGMENT_RECIPES;
        if (augment >= 0 && augment < AUGMENTS.length) {
            graphics.setTooltipForNextFrame(font, Component.translatable("screen.abracadabra.furnace.augment." + augment), graphics.mouseX(), graphics.mouseY());
        }
    }
}
