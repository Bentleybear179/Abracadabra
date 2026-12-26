package net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiGraphicsExtractor.HoveredTextEffects;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;

public class DireButton extends Button {
    public DireButton(int x, int y, int widthIn, int heightIn, Component buttonText, OnPress action) {
        super(builder(buttonText, action).size(widthIn, heightIn).pos(x, y));
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        this.extractDefaultSprite(graphics);
        this.extractDefaultLabel(graphics.textRendererForWidget(this, HoveredTextEffects.NONE));
    }
}
