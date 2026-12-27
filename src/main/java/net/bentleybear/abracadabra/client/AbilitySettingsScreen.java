package net.bentleybear.abracadabra.client;

import org.jspecify.annotations.Nullable;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.components.AbstractButton;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.blaze3d.platform.InputConstants;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Abilities;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.ability.ToggleAbilityPayload;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import net.neoforged.neoforge.client.gui.widget.ExtendedSlider;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Just Dire Things style tool settings. The selected item is at the top left with its
 * ability icons below it: left-click an icon to switch it on or off (grey = off), and
 * right-click it for how strong it is and how it is used. Your inventory is underneath; click another item that
 * has upgrades to configure it instead.
 */
public class AbilitySettingsScreen extends Screen {

    private static final Identifier BACKGROUND = texture("tool_settings");
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 201;
    private static final int OFF_TINT = 0xFF545454;

    /** Where each inventory slot is drawn on the background: index, x, y. */
    private static final List<int[]> SLOTS = new ArrayList<>();

    static {
        int[] topRow = {39, 38, 37, 36, Inventory.SLOT_OFFHAND}; // helmet, chestplate, leggings, boots, offhand
        for (int i = 0; i < topRow.length; i++) SLOTS.add(new int[] {topRow[i], 44 + 18 * i, 66});
        for (int i = 9; i < Inventory.INVENTORY_SIZE; i++) SLOTS.add(new int[] {i, 8 + 18 * (i % 9), 84 + 18 * (i / 9 - 1)});
        for (int i = 0; i < 9; i++) SLOTS.add(new int[] {i, 8 + 18 * i, 142});
    }

    private int left;
    private int top;
    private int selectedSlot;
    /** The ability picked with right-click: shows its slider and buttons. */
    private @Nullable Ability selectedAbility;
    /** Waiting for a key for the picked ability. */
    private boolean listening;
    private @Nullable LevelSlider slider;
    /** What the widgets were made for. */
    private String builtFor = "";

    public AbilitySettingsScreen(int selectedSlot) {
        super(Component.translatable("screen.abracadabra.tool_settings"));
        this.selectedSlot = selectedSlot;
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/" + name + ".png");
    }

    /** The slot to open on: the held item if it has upgrades, otherwise the first item that does, or -1. */
    static int firstSlot(Player player) {
        Inventory inventory = player.getInventory();
        if (hasAbilities(inventory.getSelectedItem())) return inventory.getSelectedSlot();
        for (int[] slot : SLOTS) {
            if (hasAbilities(inventory.getItem(slot[0]))) return slot[0];
        }
        return -1;
    }

    private static boolean hasAbilities(ItemStack stack) {
        return !ModAbilities.get(stack).settings().isEmpty();
    }

    private static Player player() {
        return Minecraft.getInstance().player;
    }

    private ItemStack selected() {
        return player().getInventory().getItem(selectedSlot);
    }

    /** The installed abilities of the selected item, in icon order. */
    private List<Ability> abilities() {
        Abilities abilities = ModAbilities.get(selected());
        List<Ability> list = new ArrayList<>();
        for (Ability ability : Ability.values()) {
            if (abilities.has(ability)) list.add(ability);
        }
        return list;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private static Identifier icon(Ability ability, int setting) {
        return texture("ability/" + (ability == Ability.HAMMER ? "hammer" + (1 + 2 * Math.max(setting, 1)) : ability.id()));
    }

    private static Component keyName(int code) {
        return code >= 0 ? InputConstants.Type.KEYBOARD.getOrCreate(code).getDisplayName()
                : InputConstants.Type.MOUSE.getOrCreate(-2 - code).getDisplayName();
    }

    // --------------------------------------------------
    // LAYOUT, as in Just Dire Things: the slider next to the item, buttons for how the ability is used to the right,
    // and the abilities in two rows
    // --------------------------------------------------

    @Override
    protected void init() {
        slider = null;
        left = (width - PANEL_WIDTH) / 2;
        top = (height - PANEL_HEIGHT) / 2;
        builtFor = buildKey();
        if (selectedSlot < 0) return;
        List<Ability> abilities = abilities();
        if (!abilities.contains(selectedAbility)) selectedAbility = null;
        for (int i = 0; i < abilities.size(); i++) {
            addRenderableWidget(new AbilityButton(abilities.get(i), left + 5 + 18 * (i / 2), top + 25 + 18 * (i % 2)));
        }
        if (selectedAbility == null) return;
        int max = ModAbilities.maxSetting(selected(), selectedAbility);
        if (selectedAbility.hasSlider() && max > 1) {
            slider = addRenderableWidget(new LevelSlider(left + 25, top + 7, 100, 15, selectedAbility, max));
        }
        for (Option option : Option.values()) addRenderableWidget(new OptionButton(option));
    }

    /** Changes when the widgets have to be made anew. */
    private String buildKey() {
        if (selectedSlot < 0 || player() == null) return "";
        return selectedSlot + ":" + selectedAbility + ":" + abilities()
                + (selectedAbility == null ? "" : ModAbilities.maxSetting(selected(), selectedAbility));
    }

    /** Close if the selected item is gone; pick another if it was swapped for one without upgrades. */
    @Override
    public void tick() {
        if (player() == null) {
            onClose();
            return;
        }
        if (!hasAbilities(selected())) {
            select(firstSlot(player()));
            if (selectedSlot < 0) {
                onClose();
                return;
            }
        }
        if (!buildKey().equals(builtFor)) rebuildWidgets();
        else if (slider != null) slider.sync();
    }

    private void select(int slot) {
        selectedSlot = slot;
        selectedAbility = null;
        listening = false;
    }

    // --------------------------------------------------
    // ABILITIES
    // --------------------------------------------------

    /** Left-click switches an ability on or off, right-click (or shift) shows its settings. Dark when off. */
    private class AbilityButton extends AbstractButton {

        private final Ability ability;

        AbilityButton(Ability ability, int x, int y) {
            super(x, y, 16, 16, ability.displayName());
            this.ability = ability;
        }

        @Override
        protected boolean isValidClickButton(MouseButtonInfo button) {
            return button.isLeftMouse() || button.isRightMouse();
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            use(event.isRightMouse());
        }

        @Override
        public void onPress(InputWithModifiers input) {
            use(input.hasShiftDown());
        }

        /** The other widgets follow on the next tick. */
        private void use(boolean settings) {
            if (settings) {
                selectedAbility = selectedAbility == ability ? null : ability;
                listening = false;
            } else {
                ClientPacketDistributor.sendToServer(new ToggleAbilityPayload(selectedSlot, ability));
            }
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            int setting = ModAbilities.get(selected()).setting(ability);
            graphics.blit(GuiPipeline.TEXTURED, icon(ability, setting), getX(), getY(), 0, 0, 16, 16, 16, 16, setting > 0 ? -1 : OFF_TINT);
            if (ability == selectedAbility) graphics.outline(getX() - 1, getY() - 1, 18, 18, 0xFFFFD700);
            if (!isHovered()) return;
            graphics.fill(getX(), getY(), getX() + 16, getY() + 16, 0x40FFFFFF);
            graphics.setTooltipForNextFrame(font, tooltip(setting), Optional.empty(), graphics.mouseX(), graphics.mouseY());
        }

        private List<Component> tooltip(int setting) {
            List<Component> lines = new ArrayList<>();
            lines.add(ability.displayName().copy().withStyle(ChatFormatting.GOLD).append(Component.literal(": ")
                    .append(ability.settingName(setting)).withStyle(setting > 0 ? ChatFormatting.GREEN : ChatFormatting.RED)));
            lines.add(Component.translatable("ability.abracadabra." + ability.id() + ".desc").withStyle(ChatFormatting.GRAY));
            if (ability.cooldownSeconds() > 0) {
                lines.add(Component.translatable(ability.usedWithKey() ? "screen.abracadabra.active" : "screen.abracadabra.automatic",
                        ability.cooldownSeconds()).withStyle(ChatFormatting.YELLOW));
            }
            if (ability.isLayered()) {
                lines.add(Component.translatable("screen.abracadabra.upgrades", ModAbilities.upgrades(selected(), ability), ability.maxUpgrades(selected()))
                        .withStyle(ChatFormatting.GRAY));
            }
            Click click = click(ability);
            lines.add(click == Click.KEY ? keyLine(ability) : click.text().withStyle(ChatFormatting.AQUA));
            lines.add(Component.translatable("screen.abracadabra.ability_hint").withStyle(ChatFormatting.DARK_GRAY));
            return lines;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** The level an ability is set to, also while it is off. */
    private int level(Ability ability) {
        return Math.max(1, Math.abs(ModAbilities.get(selected()).setting(ability)));
    }

    /** How strong an ability is, for those with more than a few steps. Moving it switches the ability on. */
    private class LevelSlider extends ExtendedSlider {

        private final Ability ability;
        private int sent;

        LevelSlider(int x, int y, int width, int height, Ability ability, int max) {
            super(x, y, width, height, Component.empty(), Component.empty(), 1, max, level(ability), 1, 0, true);
            this.ability = ability;
            this.sent = level(ability);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            if (ability != null) {
                setMessage(ability.displayName().copy().append(": ").append(ability.settingName(getValueInt())));
            }
        }

        @Override
        protected void applyValue() {
            if (getValueInt() != sent) {
                sent = getValueInt();
                ClientPacketDistributor.sendToServer(new ToggleAbilityPayload.SetLevel(selectedSlot, ability, sent));
            }
        }

        /** Follow changes made elsewhere. */
        void sync() {
            int level = level(ability);
            if (level != sent) {
                sent = level;
                setValue(level);
            }
        }
    }

    // --------------------------------------------------
    // HOW THE PICKED ABILITY IS USED
    // --------------------------------------------------

    private enum Click {
        RIGHT, LEFT, KEY;

        MutableComponent text() {
            return Component.translatable("screen.abracadabra.ability.click_" + name().toLowerCase(Locale.ROOT));
        }
    }

    private Click click(Ability ability) {
        Abilities keys = ModAbilities.keys(selected());
        if (!ability.usedWithClick() || listening && ability == selectedAbility) return Click.KEY;
        return !keys.has(ability) ? Click.RIGHT : keys.setting(ability) == ModAbilities.LEFT_CLICK ? Click.LEFT : Click.KEY;
    }

    private Component keyLine(Ability ability) {
        Abilities keys = ModAbilities.keys(selected());
        return keys.has(ability) ? Component.translatable("screen.abracadabra.bound_key", keyName(keys.setting(ability))).withStyle(ChatFormatting.AQUA)
                : Component.translatable("screen.abracadabra.no_key").withStyle(ChatFormatting.DARK_GRAY);
    }

    /** Sets the picked ability's key; -1 removes it. */
    private void bind(int code) {
        // Without a key, a right-click uses it.
        if (selectedAbility.usedWithClick() && code == ModAbilities.RIGHT_CLICK) code = -1;
        ClientPacketDistributor.sendToServer(new ToggleAbilityPayload.Bind(selectedSlot, selectedAbility, code));
        listening = false;
    }

    /** The buttons at the top right, in two columns. */
    private enum Option {
        CLICK, KEY, ANYWHERE, PREVIEW
    }

    private class OptionButton extends AbstractButton {

        private final Option option;
        private final Ability ability = selectedAbility;

        OptionButton(Option option) {
            super(left + 130 + 18 * (option.ordinal() % 2), top + 7 + 18 * (option.ordinal() / 2), 16, 16, Component.empty());
            this.option = option;
            update();
        }

        /** Shown only where it does something. */
        void update() {
            boolean key = click(ability) == Click.KEY;
            visible = switch (option) {
                case CLICK -> ability.usedWithClick();
                case KEY -> key;
                case ANYWHERE -> key && ability.isHeld();
                case PREVIEW -> ability == Ability.VOID_SHIFT;
            };
            setMessage(Component.translatable("screen.abracadabra.ability." + state()));
        }

        private boolean has(int flag) {
            return ModAbilities.hasOption(selected(), ability, flag);
        }

        private String state() {
            return switch (option) {
                case CLICK -> "click_" + click(ability).name().toLowerCase(Locale.ROOT);
                case KEY -> listening ? "press_key" : "set_key";
                case ANYWHERE -> has(ModAbilities.ANYWHERE) ? "anywhere" : "equipped";
                case PREVIEW -> has(ModAbilities.HIDE_PREVIEW) ? "hide_preview" : "show_preview";
            };
        }

        @Override
        public void onPress(InputWithModifiers input) {
            if (ability != selectedAbility) return;
            switch (option) {
                case CLICK -> {
                    // Right-click, left-click, own key and round again.
                    switch (click(ability)) {
                        case RIGHT -> bind(ModAbilities.LEFT_CLICK);
                        case LEFT -> listening = true;
                        case KEY -> bind(-1);
                    }
                }
                case KEY -> listening = !listening;
                case ANYWHERE -> flip(ModAbilities.ANYWHERE);
                case PREVIEW -> flip(ModAbilities.HIDE_PREVIEW);
            }
        }

        private void flip(int flag) {
            ClientPacketDistributor.sendToServer(new ToggleAbilityPayload.Option(selectedSlot, ability, flag));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            boolean dark = option == Option.KEY && !listening;
            graphics.blit(GuiPipeline.TEXTURED, texture("ability_option/" + (option == Option.KEY ? "key" : state())), getX(), getY(), 0, 0, 16, 16, 16, 16,
                    dark ? OFF_TINT : -1);
            if (!isHovered()) return;
            graphics.fill(getX(), getY(), getX() + 16, getY() + 16, 0x40FFFFFF);
            List<Component> lines = new ArrayList<>();
            lines.add(getMessage());
            if (option == Option.KEY) lines.add(keyLine(ability));
            graphics.setTooltipForNextFrame(font, lines, Optional.empty(), graphics.mouseX(), graphics.mouseY());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    // --------------------------------------------------
    // DRAWING
    // --------------------------------------------------

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, left, top, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, 256, 256);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        for (var child : children()) {
            if (child instanceof OptionButton button) button.update();
        }
        super.extractRenderState(graphics);
        if (selectedSlot < 0) return;

        // The item, and its name or the picked ability's unless the slider is there.
        ItemStack tool = selected();
        graphics.item(tool, left + 5, top + 5);
        if (slider == null) {
            Component name = selectedAbility == null ? tool.getHoverName() : selectedAbility.displayName();
            graphics.text(font, shortened(name, selectedAbility == null ? 146 : 102), left + 25, top + 9, 0xFF404040, false);
        }

        // The inventory: items without upgrades are dimmed, the selected one is highlighted.
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        Inventory inventory = player().getInventory();
        for (int[] slot : SLOTS) {
            ItemStack stack = inventory.getItem(slot[0]);
            int x = left + slot[1];
            int y = top + slot[2];
            graphics.item(stack, x, y);
            graphics.itemDecorations(font, stack, x, y);
            if (slot[0] == selectedSlot) {
                graphics.outline(x - 1, y - 1, 18, 18, 0xFFFFD700);
            } else if (!stack.isEmpty() && !hasAbilities(stack)) {
                graphics.fill(x, y, x + 16, y + 16, 0x908B8B8B);
            }
            if (inside(mouseX, mouseY, x, y, 16, 16)) {
                graphics.fill(x, y, x + 16, y + 16, 0x80FFFFFF);
                if (!stack.isEmpty()) graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY);
            }
        }
    }

    private String shortened(Component text, int width) {
        String whole = text.getString();
        return font.width(whole) <= width ? whole : font.plainSubstrByWidth(whole, width - font.width("...")).stripTrailing() + "...";
    }

    // --------------------------------------------------
    // INPUT
    // --------------------------------------------------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        // While waiting for a key any click is bound, except a left-click on the buttons, which stops the waiting.
        // The mouse is usually still on one of them, so other mouse buttons have to work there.
        if (listening && selectedAbility != null && (event.button() != InputConstants.MOUSE_BUTTON_LEFT
                || children().stream().noneMatch(child -> child instanceof OptionButton button && button.isMouseOver(mouseX, mouseY)))) {
            bind(ModAbilities.mouseCode(event.button()));
            return true;
        }
        for (int[] slot : SLOTS) {
            if (inside(mouseX, mouseY, left + slot[1], top + slot[2], 16, 16)
                    && slot[0] != selectedSlot && hasAbilities(player().getInventory().getItem(slot[0]))) {
                select(slot[0]);
                rebuildWidgets();
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** While waiting for a key, the next key press or mouse click is bound; Escape removes the binding. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (listening && selectedAbility != null) {
            bind(event.key() == InputConstants.KEY_ESCAPE ? -1 : event.key());
            return true;
        }
        if (minecraft.options.keyInventory.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    /** Dim the world like an inventory screen instead of blurring it. */
    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
