package net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets;

import net.minecraft.core.Holder;
import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import java.awt.Color;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class GuiIconActionable extends Button {
    private Predicate<Boolean> action;
    private boolean selected;
    private boolean isSelectable;
    private final Color selectedColor = new Color(0, 255, 0, 50);
    private final Color deselectedColor = new Color(255, 255, 255, 50);
    private Color activeColor = this.deselectedColor;
    private final Identifier selectedTexture;
    private final Identifier deselectedTexture;

    public GuiIconActionable(int x, int y, String texture, Component message, boolean isSelectable, Predicate<Boolean> action) {
        super(x, y, 25, 25, message, button -> {}, Button.DEFAULT_NARRATION);
        this.isSelectable = isSelectable;
        this.action = action;
        this.setSelected(action.test(false));
        String assetLocation = "textures/gui/building_gadgets/setting/%s.png";
        this.deselectedTexture = Identifier.fromNamespaceAndPath(Abracadabra.MODID, String.format(assetLocation, texture));
        this.selectedTexture = !isSelectable
            ? this.deselectedTexture
            : Identifier.fromNamespaceAndPath(Abracadabra.MODID, String.format(assetLocation, texture + "_selected"));
    }

    public GuiIconActionable(int x, int y, String texture, Component message, Predicate<Boolean> action) {
        this(x, y, texture, message, false, action);
    }

    public void setFaded(boolean faded) {
        this.alpha = faded ? 0.6F : 1.0F;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        this.activeColor = selected ? this.selectedColor : this.deselectedColor;
    }

    @Override
    public void playDownSound(SoundManager soundHandler) {
        soundHandler.play(SimpleSoundInstance.forUI(Holder.direct(Registration.BEEP.get()), this.selected ? 0.6F : 1.0F, 0.25F));
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        super.onClick(event, doubleClick);
        this.action.test(true);
        if (this.isSelectable) {
            this.setSelected(!this.selected);
        }
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor guiGraphics) {
        int mouseX = guiGraphics.mouseX();
        int mouseY = guiGraphics.mouseY();
        guiGraphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, this.activeColor.getRGB());
        Identifier texture = this.selected ? this.selectedTexture : this.deselectedTexture;
        int tint = ARGB.multiplyAlpha(ARGB.color(this.activeColor.getRed(), this.activeColor.getGreen(), this.activeColor.getBlue()), this.alpha);
        guiGraphics.blit(GuiPipeline.TEXTURED, texture, this.getX(), this.getY(), 0.0F, 0.0F, this.width, this.height, this.width, this.height, tint);
        if (mouseX >= this.getX() && mouseY >= this.getY() && mouseX < this.getX() + this.width && mouseY < this.getY() + this.height) {
            Minecraft minecraft = Minecraft.getInstance();
            int labelX = mouseX > minecraft.getWindow().getGuiScaledWidth() / 2 ? mouseX + 2 : mouseX - minecraft.font.width(this.getMessage().getString());
            guiGraphics.text(minecraft.font, this.getMessage().getString(), labelX, mouseY - 10, this.activeColor.getRGB() | 0xFF000000);
        }
    }
}
