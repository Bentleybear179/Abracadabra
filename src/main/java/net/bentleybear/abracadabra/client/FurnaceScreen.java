package net.bentleybear.abracadabra.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.furnace.FurnaceItem;
import net.bentleybear.abracadabra.furnace.FurnaceMenu;
import net.bentleybear.abracadabra.furnace.FurnaceSetting;
import net.bentleybear.abracadabra.furnace.FurnaceTier;
import net.bentleybear.abracadabra.furnace.TierFurnaceEntity;
import net.bentleybear.abracadabra.furnace.TierFurnaceEntity.Mode;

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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The screen of any furnace, as in Iron Furnaces: a page that changes with the augments, another page for the
 * augments themselves, and a panel with the settings that folds out on the left.
 */
public class FurnaceScreen extends AbstractContainerScreen<FurnaceMenu> {

    private static final Identifier AUGMENTS = texture("augments");
    private static final Identifier FACTORY = texture("factory");
    private static final Identifier ENERGY = texture("energy");
    private static final Identifier WIDGETS = texture("widgets");

    private static final int BAR_WIDTH = 14;
    private static final int BAR_HEIGHT = 42;

    /** Stays open for the next furnace too. */
    private static boolean settingsOpen;

    private final FurnaceTier tier;
    /** With the flame that suits the tier. */
    private final Identifier furnaceTexture;
    private final Identifier generatorTexture;
    private final List<Button> buttons = new ArrayList<>();

    public FurnaceScreen(FurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
        tier = menu.tier;
        String flame = switch (tier) {
            case NETHERITE, ALLTHEMODIUM, VIBRANIUM, UNOBTAINIUM -> "_" + tier.name().toLowerCase(Locale.ROOT);
            default -> "";
        };
        furnaceTexture = texture("furnace" + flame);
        generatorTexture = texture("generator" + flame);
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/furnace/" + name + ".png");
    }

    /** From the screen's corner. */
    private void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int u, int v, int width, int height) {
        graphics.blit(GuiPipeline.TEXTURED, texture, leftPos + x, topPos + y, u, v, width, height, 256, 256);
    }

    private boolean shows(Mode mode) {
        return !menu.augmentPage && menu.mode() == mode;
    }

    private void tooltip(GuiGraphicsExtractor graphics, List<Component> lines) {
        graphics.setTooltipForNextFrame(font, lines, Optional.empty(), graphics.mouseX(), graphics.mouseY());
    }

    // --------------------------------------------------
    // BUTTONS. The background has their pictures, so they only draw what changes.
    // --------------------------------------------------

    @Override
    protected void init() {
        super.init();
        buttons.clear();
        add(new Button(161, 4, 11, 11, () -> true, Component.empty()) {
            @Override
            void click(boolean right, boolean shift) {
                menu.augmentPage = !menu.augmentPage;
            }

            @Override
            List<Component> lines() {
                return List.of(Component.translatable("screen.abracadabra.furnace.show_" + (menu.augmentPage ? "furnace" : "augments")));
            }
        });
        add(new Button(-13, 2, 12, 16, () -> true, Component.empty()) {
            @Override
            void click(boolean right, boolean shift) {
                settingsOpen = !settingsOpen;
            }

            @Override
            List<Component> lines() {
                return List.of(Component.translatable("screen.abracadabra.furnace." + (settingsOpen ? "close" : "open") + "_settings"));
            }
        });
        BooleanSupplier open = () -> settingsOpen;
        add(new SettingButton(FurnaceSetting.AUTO_SPLIT, 1, 9, 56, 70, () -> shows(Mode.FACTORY) && menu.has(FurnaceSetting.AUTO_SPLIT)));
        add(new SettingButton(FurnaceSetting.AUTO_INPUT, 1, -47, 8, 0, open));
        add(new SettingButton(FurnaceSetting.AUTO_OUTPUT, 1, -29, 8, 14, open));
        for (int i = 0; i < 3; i++) add(new SettingButton(FurnaceSetting.REDSTONE, i, -47 + 16 * i, 66, 28 + 14 * i, open));
        // The furnace unfolded, as seen from the front, with the back in the corner.
        add(new SideButton(FurnaceSetting.SIDE_UP, -32, 27));
        add(new SideButton(FurnaceSetting.SIDE_LEFT, -44, 39));
        add(new SideButton(FurnaceSetting.SIDE_FRONT, -32, 39));
        add(new SideButton(FurnaceSetting.SIDE_RIGHT, -20, 39));
        add(new SideButton(FurnaceSetting.SIDE_DOWN, -32, 51));
        add(new SideButton(FurnaceSetting.SIDE_BACK, -20, 51));
    }

    private void add(Button button) {
        buttons.add(button);
        addRenderableWidget(button);
    }

    private void send(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private static List<Component> lines(FurnaceSetting setting, int value) {
        return List.of(Component.translatable("machine_setting.abracadabra.line", setting.title(), setting.valueName(value).copy().withStyle(ChatFormatting.AQUA)),
                setting.description().copy().withStyle(ChatFormatting.GRAY));
    }

    private abstract class Button extends AbstractButton {
        private final BooleanSupplier shown;

        Button(int x, int y, int width, int height, BooleanSupplier shown, Component name) {
            super(leftPos + x, topPos + y, width, height, name);
            this.shown = shown;
            update();
        }

        final void update() {
            visible = shown.getAsBoolean();
        }

        abstract void click(boolean right, boolean shift);

        abstract List<Component> lines();

        void draw(GuiGraphicsExtractor graphics) {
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

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            draw(graphics);
            if (isHovered()) tooltip(graphics, lines());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** Lights up while the setting has its value. A switch goes off again with another click. */
    private class SettingButton extends Button {
        private final FurnaceSetting setting;
        private final int value;
        private final int u;

        SettingButton(FurnaceSetting setting, int value, int x, int y, int u, BooleanSupplier shown) {
            super(x, y, 14, 14, shown, setting.title());
            this.setting = setting;
            this.value = value;
            this.u = u;
        }

        @Override
        void click(boolean right, boolean shift) {
            boolean off = setting != FurnaceSetting.REDSTONE && menu.setting(setting) == value;
            send(FurnaceMenu.buttonId(setting, off ? 0 : value));
        }

        @Override
        List<Component> lines() {
            return FurnaceScreen.lines(setting, setting == FurnaceSetting.REDSTONE ? value : menu.setting(setting));
        }

        @Override
        void draw(GuiGraphicsExtractor graphics) {
            if (menu.setting(setting) == value || isHovered()) {
                graphics.blit(GuiPipeline.TEXTURED, WIDGETS, getX(), getY(), u, 132, width, height, 256, 256);
            }
        }
    }

    /** Left-click for the next use of a side, right-click for the one before. */
    private class SideButton extends Button {
        private final FurnaceSetting setting;

        SideButton(FurnaceSetting setting, int x, int y) {
            super(x, y, 10, 10, () -> settingsOpen, setting.title());
            this.setting = setting;
        }

        @Override
        void click(boolean right, boolean shift) {
            send(shift && setting == FurnaceSetting.SIDE_FRONT ? FurnaceMenu.CLEAR_SIDES
                    : FurnaceMenu.buttonId(setting, Math.floorMod(menu.setting(setting) + (right ? -1 : 1), setting.max + 1)));
        }

        @Override
        List<Component> lines() {
            List<Component> lines = new ArrayList<>(FurnaceScreen.lines(setting, menu.setting(setting)));
            if (setting == FurnaceSetting.SIDE_FRONT) {
                lines.add(Component.translatable("screen.abracadabra.furnace.clear_sides").withStyle(ChatFormatting.GRAY));
            }
            return lines;
        }

        @Override
        void draw(GuiGraphicsExtractor graphics) {
            int value = menu.setting(setting);
            if (value > 0) graphics.blit(GuiPipeline.TEXTURED, WIDGETS, getX(), getY(), 10 * value - 10, 104, width, height, 256, 256);
        }
    }

    // --------------------------------------------------
    // BACKGROUND
    // --------------------------------------------------

    /** Where the settings or the gear for them are, next to the screen. */
    public Rect2i settingsArea() {
        return settingsOpen ? new Rect2i(leftPos - 56, topPos, 56, 91) : new Rect2i(leftPos - 13, topPos + 2, 13, 16);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY) {
        return super.hasClickedOutside(mouseX, mouseY) && !settingsArea().contains((int) mouseX, (int) mouseY);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        blit(graphics, menu.augmentPage ? AUGMENTS : switch (menu.mode()) {
            case FURNACE -> furnaceTexture;
            case FACTORY -> FACTORY;
            case GENERATOR -> generatorTexture;
        }, 0, 0, 0, 0, imageWidth, imageHeight);
        if (!menu.augmentPage) {
            switch (menu.mode()) {
                case FURNACE -> furnace(graphics);
                case FACTORY -> factory(graphics);
                case GENERATOR -> {
                    flame(graphics, generatorTexture, 23);
                    powerBar(graphics, 109, 22);
                }
            }
        }
        if (settingsOpen) {
            blit(graphics, WIDGETS, -56, 0, 0, 13, 60, 91);
            if (!menu.augmentPage) outlines(graphics);
        } else {
            blit(graphics, WIDGETS, -13, 2, 0, 0, 12, 13);
        }
    }

    private void flame(GuiGraphicsExtractor graphics, Identifier texture, int y) {
        int height = Math.ceilDiv(13 * menu.burn(), TierFurnaceEntity.FULL);
        if (height > 0) blit(graphics, texture, 56, y + 13 - height, 176, 13 - height, 14, height);
    }

    private void furnace(GuiGraphicsExtractor graphics) {
        flame(graphics, furnaceTexture, 36);
        int width = Math.ceilDiv(24 * menu.progress(0), TierFurnaceEntity.FULL);
        if (width > 0) blit(graphics, furnaceTexture, 79, 34, 176, 14, width, 16);
        if (MachineScreen.hovering(graphics, leftPos + 79, topPos + 34, 24, 16)) progress(graphics, 0);
    }

    private void factory(GuiGraphicsExtractor graphics) {
        for (int column = 0; column < TierFurnaceEntity.FACTORY_COLUMNS; column++) {
            if (!tier.hasFactorySlot(column)) continue;
            int x = FurnaceMenu.columnX(column);
            // The background has the two in the middle.
            if (column != 2 && column != 3) blit(graphics, FACTORY, x - 1, 5, 176, 64, 18, 67);
            int height = Math.ceilDiv(22 * menu.progress(column), TierFurnaceEntity.FULL);
            if (height > 0) blit(graphics, FACTORY, x + 1, 27, 176, 0, 15, height);
            if (MachineScreen.hovering(graphics, leftPos + x + 1, topPos + 27, 15, 22)) progress(graphics, column);
        }
        powerBar(graphics, 9, 7);
        // The background has this button too, but furnaces that smelt whole batches don't split.
        if (!menu.has(FurnaceSetting.AUTO_SPLIT)) graphics.fill(leftPos + 9, topPos + 56, leftPos + 23, topPos + 70, 0xFFC6C6C6);
    }

    /** With the settings open, slots that some side uses get the side's colour. */
    private void outlines(GuiGraphicsExtractor graphics) {
        boolean[] uses = new boolean[5];
        for (FurnaceSetting setting : FurnaceSetting.values()) if (setting.isSide()) uses[menu.setting(setting)] = true;
        boolean input = uses[1] || uses[3];
        boolean output = uses[2] || uses[3];
        boolean fuel = uses[4];
        switch (menu.mode()) {
            case FURNACE -> {
                if (input) blit(graphics, WIDGETS, 55, 16, 0, 114, 18, 18);
                if (fuel) blit(graphics, WIDGETS, 55, 52, 18, 114, 18, 18);
                if (output) blit(graphics, WIDGETS, 111, 30, 0, 146, 26, 26);
            }
            case FACTORY -> IntStream.range(0, TierFurnaceEntity.FACTORY_COLUMNS).filter(tier::hasFactorySlot).map(FurnaceMenu::columnX).forEach(x -> {
                if (input) blit(graphics, WIDGETS, x - 1, 5, 0, 114, 18, 18);
                if (output) blit(graphics, WIDGETS, x - 1, 54, 36, 114, 18, 18);
            });
            case GENERATOR -> {
                if (fuel) blit(graphics, WIDGETS, 55, 39, 18, 114, 18, 18);
            }
        }
    }

    /** How far it is, and how fast the furnace is. */
    private void progress(GuiGraphicsExtractor graphics, int column) {
        List<Component> lines = new ArrayList<>();
        if (menu.progress(column) > 0) {
            lines.add(Component.translatable("screen.abracadabra.furnace.progress", 100 * menu.progress(column) / TierFurnaceEntity.FULL));
            if (menu.cookTime() > 0 && menu.mode() == Mode.FURNACE) {
                lines.add(Component.translatable("screen.abracadabra.furnace.time", FurnaceItem.seconds(menu.cookTime())).withStyle(ChatFormatting.GRAY));
            }
        } else {
            lines.add(Component.translatable("tooltip.abracadabra.furnace.speed", FurnaceItem.seconds(tier.cookTime)));
        }
        if (tier.batch > 1) lines.add(Component.translatable("tooltip.abracadabra.furnace.batch", tier.batch).withStyle(ChatFormatting.GRAY));
        MachineScreen.recipeHint(lines);
        tooltip(graphics, lines);
    }

    private void powerBar(GuiGraphicsExtractor graphics, int x, int y) {
        int filled = (int) Math.min(BAR_HEIGHT, Math.ceilDiv((long) BAR_HEIGHT * menu.energy(), (long) tier.energyCapacity()));
        if (filled > 0) blit(graphics, ENERGY, x, y + BAR_HEIGHT - filled, 0, BAR_HEIGHT - filled, BAR_WIDTH, filled);
        if (!MachineScreen.hovering(graphics, leftPos + x, topPos + y, BAR_WIDTH, BAR_HEIGHT)) return;
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("screen.abracadabra.machine_energy", MachineScreen.number(menu.energy()), MachineScreen.number(tier.energyCapacity())));
        String power = MachineScreen.number(menu.power());
        if (menu.mode() == Mode.GENERATOR) {
            lines.add(Component.translatable("screen.abracadabra.machine_status.generator." + (menu.power() > 0 ? 1 : 0), power));
        } else if (menu.power() > 0) {
            lines.add(Component.translatable("screen.abracadabra.forger.using", power));
        }
        tooltip(graphics, lines);
    }

    /** The arrows, from the screen's corner. */
    public List<Rect2i> recipeAreas() {
        if (menu.augmentPage) return List.of();
        return switch (menu.mode()) {
            case FURNACE, GENERATOR -> List.of(new Rect2i(79, 34, 24, 16));
            case FACTORY -> IntStream.range(0, TierFurnaceEntity.FACTORY_COLUMNS).filter(tier::hasFactorySlot)
                    .mapToObj(column -> new Rect2i(FurnaceMenu.columnX(column) + 1, 27, 15, 22)).toList();
        };
    }

    // --------------------------------------------------
    // TEXT
    // --------------------------------------------------

    /** A factory has no room for its name, so it is above the screen. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        boolean above = tier == FurnaceTier.RAINBOW || shows(Mode.FACTORY);
        graphics.text(font, tier == FurnaceTier.RAINBOW ? rainbow(title.getString()) : title, (imageWidth - font.width(title)) / 2, above ? -10 : 6,
                above ? 0xFFFFFFFF : MachineScreen.TEXT, false);
        graphics.text(font, playerInventoryTitle, 8, imageHeight - 93, MachineScreen.TEXT, false);
    }

    /** Colours that move through the text. */
    private static Component rainbow(String text) {
        MutableComponent colored = Component.empty();
        for (int i = 0; i < text.length(); i++) {
            float hue = Mth.positiveModulo(i / 16F - Util.getMillis() % 4000 / 4000F, 1);
            colored.append(Component.literal(text.substring(i, i + 1)).withColor(Mth.hsvToRgb(hue, 0.7F, 1)));
        }
        return colored;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        buttons.forEach(Button::update);
        super.extractRenderState(graphics);
        Slot hovered = getHoveredSlot() == null ? null : getHoveredSlot().slot();
        if (hovered == null || hovered.hasItem() || !menu.getCarried().isEmpty()) return;
        int augment = hovered.index - TierFurnaceEntity.AUGMENT_RECIPES;
        if (menu.augmentPage && augment >= 0 && augment < 3) {
            tooltip(graphics, List.of(Component.translatable("screen.abracadabra.furnace.augment." + augment)));
        }
    }
}
