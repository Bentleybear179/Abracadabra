package net.bentleybear.abracadabra.client;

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
 * right-click it to bind a key. Your inventory is underneath; click another item that
 * has upgrades to configure it instead.
 */
public class AbilitySettingsScreen extends Screen {

    private static final Identifier BACKGROUND = texture("tool_settings");
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 201;
    private static final int ICONS_PER_ROW = 9;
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
    /** The ability picked with right-click: shows its key box, and the slider for Fortune. */
    private Ability selectedAbility;
    private boolean listening;
    /** How far the inventory is pushed down to make room for the slider. */
    private int extra;
    /** The Fortune slider, if the selected item has Fortune, and what the screen was built for. */
    private LevelSlider slider;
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

    private int iconX(int i) {
        return left + 5 + 18 * (i % ICONS_PER_ROW);
    }

    private int iconY(int i) {
        return top + 25 + 18 * (i / ICONS_PER_ROW);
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

    // The settings of a wand's ability are in the same places as in Just Dire Things: the slider next to the item, then
    // how it is used and the key, and the two switches below those.
    private static final int WAND_BUTTON_X = 130;
    private static final int WAND_BUTTON_Y = 7;

    /** The button at a column and row of the four at the top right, or -1: 0 how it's used, 1 key, 2 where it works, 3 preview. */
    private int wandButton(double mouseX, double mouseY) {
        for (int i = 0; i < 4; i++) {
            if (showsWandButton(i) && inside(mouseX, mouseY, wandButtonX(i), wandButtonY(i), 16, 16)) return i;
        }
        return -1;
    }

    private int wandButtonX(int i) {
        return left + WAND_BUTTON_X + 18 * (i % 2);
    }

    private int wandButtonY(int i) {
        return top + WAND_BUTTON_Y + 18 * (i / 2);
    }

    private boolean showsWandButton(int i) {
        if (selectedAbility == null || !selectedAbility.isWandAbility()) return false;
        return switch (i) {
            case 0 -> selectedAbility.usedWithKey();
            case 1, 2 -> usesKey() || !selectedAbility.usedWithKey();
            default -> selectedAbility == Ability.VOID_SHIFT;
        };
    }

    /** Whether the picked wand ability has a key of its own, or is about to get one. */
    private boolean usesKey() {
        Abilities keys = ModAbilities.keys(selected());
        return listening || keys.has(selectedAbility) && keys.setting(selectedAbility) != ModAbilities.LEFT_CLICK;
    }

    private void clickWandButton(int button) {
        switch (button) {
            case 0 -> {
                // Right-click, left-click, own key and round again.
                if (usesKey()) {
                    bind(-1);
                } else if (ModAbilities.keys(selected()).has(selectedAbility)) {
                    listening = true;
                } else {
                    bind(ModAbilities.LEFT_CLICK);
                }
            }
            case 1 -> listening = !listening;
            default -> ClientPacketDistributor.sendToServer(new ToggleAbilityPayload.Option(selectedSlot, selectedAbility,
                    button == 2 ? ModAbilities.ANYWHERE : ModAbilities.HIDE_PREVIEW));
        }
    }

    private void drawWandButtons(GuiGraphicsExtractor graphics, Abilities keys, int mouseX, int mouseY) {
        ItemStack wand = selected();
        boolean anywhere = ModAbilities.hasOption(wand, selectedAbility, ModAbilities.ANYWHERE);
        boolean hidden = ModAbilities.hasOption(wand, selectedAbility, ModAbilities.HIDE_PREVIEW);
        String click = usesKey() ? "click_sneak" : keys.has(selectedAbility) ? "click_left" : "click_right";
        for (int i = 0; i < 4; i++) {
            if (!showsWandButton(i)) continue;
            String icon = switch (i) {
                case 0 -> click;
                case 1 -> "click_hold";
                case 2 -> anywhere ? "notreequireequipped" : "requireequipped";
                default -> hidden ? "hide_preview" : "show_preview";
            };
            int x = wandButtonX(i);
            int y = wandButtonY(i);
            boolean dark = i == 1 && !listening;
            graphics.blit(GuiPipeline.TEXTURED, texture("wand/" + icon), x, y, 0, 0, 16, 16, 16, 16, dark ? OFF_TINT : -1);
            if (!inside(mouseX, mouseY, x, y, 16, 16)) continue;
            graphics.fill(x, y, x + 16, y + 16, 0x40FFFFFF);
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("screen.abracadabra.wand." + switch (i) {
                case 0 -> click;
                case 1 -> listening ? "press_key" : "set_key";
                case 2 -> anywhere ? "anywhere" : "equipped";
                default -> hidden ? "hide_preview" : "show_preview";
            }));
            if (i == 1) {
                lines.add((keys.has(selectedAbility) ? Component.translatable("screen.abracadabra.bound_key", keyName(keys.setting(selectedAbility)))
                        : Component.translatable("screen.abracadabra.no_key")).withStyle(ChatFormatting.GRAY));
            }
            graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mouseX, mouseY);
        }
    }

    private void bind(int code) {
        // A wand ability without a key is used by right-clicking.
        if (selectedAbility.isWandAbility() && code == ModAbilities.RIGHT_CLICK) code = -1;
        ClientPacketDistributor.sendToServer(new ToggleAbilityPayload.Bind(selectedSlot, selectedAbility, code));
        listening = false;
    }

    // The key box at the top right, shown for the ability picked with right-click.
    private int keyBoxX() {
        return left + 120;
    }

    private int keyBoxY() {
        return top + 5;
    }

    @Override
    protected void init() {
        slider = null;
        if (selectedSlot >= 0 && selectedAbility != null && !ModAbilities.get(selected()).has(selectedAbility)) selectedAbility = null;
        builtFor = buildKey();
        int max = selectedSlot >= 0 && selectedAbility != null ? ModAbilities.maxSetting(selected(), selectedAbility) : 0;
        boolean showSlider = max > 1 && selectedAbility.hasSlider();
        if (showSlider && selectedAbility.isWandAbility()) {
            extra = 0;
            left = (width - PANEL_WIDTH) / 2;
            top = (height - PANEL_HEIGHT) / 2;
            slider = addRenderableWidget(new LevelSlider(left + 25, top + 7, 100, 15, selectedAbility, 1, max, level(selectedAbility)));
            return;
        }
        // The slider goes under the last row of icons, and the inventory moves down to make room for it.
        int sliderY = showSlider ? 25 + 18 * ((abilities().size() - 1) / ICONS_PER_ROW) + 20 : 0;
        extra = showSlider ? Math.max(20, sliderY + 22 - 63) : 0;
        left = (width - PANEL_WIDTH) / 2;
        top = (height - PANEL_HEIGHT - extra) / 2;
        if (showSlider) {
            slider = addRenderableWidget(new LevelSlider(left + 5, top + sliderY, 166, 16, selectedAbility, 0, max, level(selectedAbility)));
        }
    }

    /** What the slider shows: 0 for Fortune that is off, but wand abilities still show the level they are set to. */
    private int level(Ability ability) {
        int setting = ModAbilities.get(selected()).setting(ability);
        return ability.isWandAbility() ? Math.abs(setting) : Math.max(0, setting);
    }

    /** Changes when the selected item, the selected ability or the number of Fortune upgrades changes, so the screen is rebuilt. */
    private String buildKey() {
        if (selectedSlot < 0 || player() == null) return "";
        return selectedSlot + ":" + selectedAbility + ":" + ModAbilities.upgrades(selected(), Ability.FORTUNE) + ":" + abilities().size();
    }

    /** Fortune from 0 (off) up to the number of Fortune upgrades installed, or how strong a wand's ability is. */
    private class LevelSlider extends ExtendedSlider {

        private final Ability ability;
        private int sent;

        LevelSlider(int x, int y, int width, int height, Ability ability, int min, int max, int level) {
            super(x, y, width, height, Component.empty(), Component.empty(), min, max, level, 1, 0, true);
            this.ability = ability;
            this.sent = level;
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

        /** Follow changes made by clicking the icon. */
        void sync(int level) {
            if (level != sent) {
                sent = level;
                setValue(level);
            }
        }
    }

    /** Close if the selected item is gone; pick another if it was swapped for one without upgrades. */
    @Override
    public void tick() {
        if (player() == null) {
            onClose();
            return;
        }
        if (!hasAbilities(selected())) {
            selectedSlot = firstSlot(player());
            selectedAbility = null;
            listening = false;
            if (selectedSlot < 0) {
                onClose();
                return;
            }
        }
        if (!buildKey().equals(builtFor)) {
            rebuildWidgets();
        } else if (slider != null) {
            slider.sync(level(slider.ability));
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        super.extractBackground(graphics);
        // Top part, a stretched plain strip for the slider room, then the inventory part.
        int split = 63;
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, left, top, 0, 0, PANEL_WIDTH, split, 256, 256);
        if (extra > 0) {
            graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, left, top + split, 0, 40, PANEL_WIDTH, extra, PANEL_WIDTH, 1, 256, 256);
        }
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, left, top + split + extra, 0, split, PANEL_WIDTH, PANEL_HEIGHT - split, 256, 256);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        super.extractRenderState(graphics);
        if (selectedSlot < 0) return;
        ItemStack tool = selected();

        // The selected item and its name.
        graphics.item(tool, left + 5, top + 5);
        boolean wandSlider = slider != null && slider.ability.isWandAbility();
        if (!wandSlider) graphics.text(font, font.plainSubstrByWidth(tool.getHoverName().getString(), 92), left + 25, top + 9, 0xFF404040, false);

        // Ability icons, grey when off.
        Abilities settings = ModAbilities.get(tool);
        Abilities keys = ModAbilities.keys(tool);
        List<Ability> abilities = abilities();
        for (int i = 0; i < abilities.size(); i++) {
            Ability ability = abilities.get(i);
            int setting = settings.setting(ability);
            int x = iconX(i);
            int y = iconY(i);
            graphics.blit(GuiPipeline.TEXTURED, icon(ability, setting), x, y, 0, 0, 16, 16, 16, 16,
                    setting > 0 ? -1 : OFF_TINT);
            if (ability == selectedAbility) graphics.outline(x - 1, y - 1, 18, 18, 0xFFFFD700);
            if (inside(mouseX, mouseY, x, y, 16, 16)) {
                graphics.fill(x, y, x + 16, y + 16, 0x40FFFFFF);
                List<Component> lines = new ArrayList<>();
                lines.add(ability.displayName().copy().withStyle(ChatFormatting.GOLD).append(Component.literal(": ")
                        .append(ability.settingName(setting)).withStyle(setting > 0 ? ChatFormatting.GREEN : ChatFormatting.RED)));
                lines.add(Component.translatable("ability.abracadabra." + ability.id() + ".desc").withStyle(ChatFormatting.GRAY));
                if (ability.cooldownSeconds() > 0) {
                    lines.add(Component.translatable(ability.usedWithKey() ? "screen.abracadabra.active" : "screen.abracadabra.automatic",
                            ability.cooldownSeconds()).withStyle(ChatFormatting.YELLOW));
                }
                if (ability.maxUpgrades() > 1) {
                    lines.add(Component.translatable("screen.abracadabra.upgrades", ModAbilities.upgrades(tool, ability), ability.maxUpgrades())
                            .withStyle(ChatFormatting.GRAY));
                }
                lines.add(ability.isWandAbility() && ability.usedWithKey() && (!keys.has(ability) || keys.setting(ability) == ModAbilities.LEFT_CLICK)
                        ? Component.translatable("screen.abracadabra.wand." + (keys.has(ability) ? "click_left" : "click_right")).withStyle(ChatFormatting.AQUA)
                        : keys.has(ability) ? Component.translatable("screen.abracadabra.bound_key", keyName(keys.setting(ability))).withStyle(ChatFormatting.AQUA)
                        : Component.translatable("screen.abracadabra.no_key").withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.translatable("screen.abracadabra.ability_hint").withStyle(ChatFormatting.DARK_GRAY));
                graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mouseX, mouseY);
            }
        }

        // The key box for the ability being bound.
        if (selectedAbility != null && selectedAbility.isWandAbility()) {
            drawWandButtons(graphics, keys, mouseX, mouseY);
        } else if (selectedAbility != null) {
            int x = keyBoxX();
            int y = keyBoxY();
            boolean hovered = inside(mouseX, mouseY, x, y, 51, 16);
            graphics.fill(x, y, x + 51, y + 16, listening ? 0xFF3A3A10 : hovered ? 0xFF505050 : 0xFF2A2A2A);
            graphics.outline(x, y, 51, 16, listening ? 0xFFFFD700 : 0xFF000000);
            Component label = listening ? Component.literal("> ? <")
                    : keys.has(selectedAbility) ? keyName(keys.setting(selectedAbility)) : Component.translatable("screen.abracadabra.key_none");
            graphics.centeredText(font, font.plainSubstrByWidth(label.getString(), 47), x + 26, y + 4, listening ? 0xFFFFD700 : 0xFFFFFFFF);
            if (hovered) {
                graphics.setTooltipForNextFrame(font, Component.translatable("screen.abracadabra.key_hint", selectedAbility.displayName()), mouseX, mouseY);
            }
        }

        // The inventory: items without upgrades are dimmed, the selected one is highlighted.
        Inventory inventory = player().getInventory();
        for (int[] slot : SLOTS) {
            ItemStack stack = inventory.getItem(slot[0]);
            int x = left + slot[1];
            int y = top + slot[2] + extra;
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

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (selectedSlot < 0) return super.mouseClicked(event, doubleClick);
        int wandButton = wandButton(mouseX, mouseY);
        if (wandButton >= 0) {
            clickWandButton(wandButton);
            click();
            return true;
        }
        if (listening && selectedAbility != null) {
            bind(ModAbilities.mouseCode(event.button()));
            return true;
        }

        List<Ability> abilities = abilities();
        for (int i = 0; i < abilities.size(); i++) {
            if (!inside(mouseX, mouseY, iconX(i), iconY(i), 16, 16)) continue;
            Ability ability = abilities.get(i);
            if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                // Right-click picks the ability (or unpicks it), showing its key box and slider.
                selectedAbility = selectedAbility == ability ? null : ability;
                listening = false;
                rebuildWidgets();
            } else {
                ClientPacketDistributor.sendToServer(new ToggleAbilityPayload(selectedSlot, ability));
            }
            click();
            return true;
        }

        if (selectedAbility != null && !selectedAbility.isWandAbility() && inside(mouseX, mouseY, keyBoxX(), keyBoxY(), 51, 16)) {
            listening = !listening;
            click();
            return true;
        }

        for (int[] slot : SLOTS) {
            if (inside(mouseX, mouseY, left + slot[1], top + slot[2] + extra, 16, 16)
                    && slot[0] != selectedSlot && hasAbilities(player().getInventory().getItem(slot[0]))) {
                selectedSlot = slot[0];
                selectedAbility = null;
                listening = false;
                rebuildWidgets();
                click();
                return true;
            }
        }
        listening = false;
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

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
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
