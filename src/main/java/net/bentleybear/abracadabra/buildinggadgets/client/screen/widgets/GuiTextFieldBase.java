package net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets;

import java.util.function.BiConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class GuiTextFieldBase extends EditBox {
    private boolean numeric;
    private boolean suspended;
    private String valueDefault;
    private String valueOld;
    private BiConsumer<GuiTextFieldBase, String> postModification;

    public GuiTextFieldBase(Font fontRenderer, int x, int y, int width) {
        super(fontRenderer, x, y, width, 15, Component.empty());
        this.setMaxLength(50);
    }

    @Override
    public void setValue(String textIn) {
        this.valueOld = this.getValue();
        if (this.numeric && !isNumeric(textIn)) {
            return;
        }

        super.setValue(textIn);
        this.postModification(textIn);
    }

    public void postModification(String text) {
        if (!this.suspended && this.postModification != null) {
            this.suspended = true;
            this.postModification.accept(this, this.valueOld);
            this.suspended = false;
        }
    }

    public GuiTextFieldBase restrictToNumeric() {
        this.numeric = true;
        return this;
    }

    private static boolean isNumeric(String text) {
        if (text.isEmpty() || "-".equals(text)) {
            return true;
        }

        try {
            Integer.parseInt(text);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    public void insertText(String input) {
        String before = this.getValue();
        int cursor = this.getCursorPosition();
        this.valueOld = before;
        super.insertText(input);
        if (this.numeric && !isNumeric(this.getValue())) {
            super.setValue(before);
            this.moveCursorTo(cursor, false);
        }
    }

    public int getInt() {
        try {
            return Integer.parseInt(this.getValue());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public GuiTextFieldBase setDefaultInt(int defaultInt) {
        return this.setDefaultValue(Integer.toString(defaultInt));
    }

    public GuiTextFieldBase setDefaultValue(String defaultValue) {
        this.valueDefault = defaultValue;
        return this;
    }
}
