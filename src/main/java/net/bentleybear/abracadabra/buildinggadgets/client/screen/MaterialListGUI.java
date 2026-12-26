package net.bentleybear.abracadabra.buildinggadgets.client.screen;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets.ScrollingMaterialList;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

public class MaterialListGUI extends Screen {
    public static final int BUTTON_HEIGHT = 20;
    public static final int BUTTONS_PADDING = 4;
    public static final Identifier BACKGROUND_TEXTURE = Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/building_gadgets/material_list.png");
    public static final int BACKGROUND_WIDTH = 256;
    public static final int BACKGROUND_HEIGHT = 200;
    public static final int BORDER_SIZE = 4;
    public static final int WINDOW_WIDTH = 248;
    public static final int WINDOW_HEIGHT = 192;
    private int backgroundX;
    private int backgroundY;
    private ItemStack gadget;
    private String title;
    private int titleLeft;
    private int titleTop;
    private ScrollingMaterialList scrollingList;
    private Button buttonClose;
    private Button buttonSortingModes;
    private Button buttonCopyList;

    public MaterialListGUI(ItemStack itemStack) {
        super(Component.translatable("building_gadgets.abracadabra.screen.componentslist"));
        this.gadget = itemStack;
    }

    @Override
    public void init() {
        this.backgroundX = getXForAlignedCenter(0, this.width, 256);
        this.backgroundY = getYForAlignedCenter(0, this.height, 200);
        this.scrollingList = new ScrollingMaterialList(
            this, this.getWindowLeftX(), this.getWindowTopY() + 16, this.getWindowWidth(), this.getWindowHeight() - 16 - 32, this.gadget
        );
        this.setFocused(this.scrollingList);
        this.addRenderableWidget(this.scrollingList);
        int buttonY = this.getWindowBottomY() - 26;
        this.buttonClose = Button.builder(Component.translatable("building_gadgets.abracadabra.screen.close"), b -> this.getMinecraft().player.closeContainer())
            .pos(0, buttonY)
            .size(0, 20)
            .build();
        this.buttonSortingModes = Button.builder(this.scrollingList.getSortingMode().getTranslatable(), button -> {
            this.scrollingList.setSortingMode(this.scrollingList.getSortingMode().next());
            this.buttonSortingModes.setMessage(this.scrollingList.getSortingMode().getTranslatable());
        }).pos(0, buttonY).size(0, 20).build();
        this.addRenderableWidget(this.buttonSortingModes);
        this.addRenderableWidget(this.buttonClose);
        this.calculateButtonsWidthAndX();
    }

    @Override
    protected void extractBlurredBackground(GuiGraphicsExtractor graphics) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
        int mouseX = guiGraphics.mouseX();
        int mouseY = guiGraphics.mouseY();
        guiGraphics.blit(GuiPipeline.TEXTURED, BACKGROUND_TEXTURE, this.backgroundX, this.backgroundY, 0.0F, 0.0F, 256, 200, 256, 200);
        super.extractRenderState(guiGraphics);
        if (this.scrollingList.hoveringText != null) {
            guiGraphics.setTooltipForNextFrame(this.font, this.scrollingList.hoveringText, Optional.empty(), mouseX, mouseY);
            this.scrollingList.hoveringText = null;
        }
    }

    private void calculateButtonsWidthAndX() {
        int amountButtons = (int)this.children().stream().filter(e -> e instanceof Button).count();
        int amountMargins = amountButtons - 1;
        int totalMarginWidth = amountMargins * 4;
        int usableWidth = this.getWindowWidth();
        int buttonWidth = (usableWidth - totalMarginWidth) / amountButtons;
        int nextX = this.getWindowLeftX();

        for (GuiEventListener widget : this.children()) {
            if (widget instanceof Button btn) {
                btn.setWidth(buttonWidth);
                btn.setX(nextX);
                nextX += buttonWidth + 4;
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public int getWindowLeftX() {
        return this.backgroundX + 4;
    }

    public int getWindowRightX() {
        return this.backgroundX + 256 - 4;
    }

    public int getWindowTopY() {
        return this.backgroundY + 4;
    }

    public int getWindowBottomY() {
        return this.backgroundY + 200 - 4;
    }

    public int getWindowWidth() {
        return 248;
    }

    public int getWindowHeight() {
        return 192;
    }

    public ItemStack getTemplateItem() {
        return this.gadget;
    }

    public static int getXForAlignedRight(int right, int width) {
        return right - width;
    }

    public static int getXForAlignedCenter(int left, int right, int width) {
        return left + (right - left) / 2 - width / 2;
    }

    public static int getYForAlignedCenter(int top, int bottom, int height) {
        return top + (bottom - top) / 2 - height / 2;
    }

    public static void renderTextVerticalCenter(GuiGraphicsExtractor guiGraphics, String text, int leftX, int rightX, int top, int bottom, int color) {
        Font fontRenderer = Minecraft.getInstance().font;
        int y = getYForAlignedCenter(top, bottom, 9);
        renderScrollingString(guiGraphics, fontRenderer, Component.literal(text), leftX, y, rightX, color);
    }

    public static void renderTextHorizontalRight(GuiGraphicsExtractor guiGraphics, String text, int right, int y, int color) {
        Font fontRenderer = Minecraft.getInstance().font;
        int x = getXForAlignedRight(right, fontRenderer.width(text));
        guiGraphics.text(fontRenderer, text, x, y, color, false);
    }

    protected static void renderScrollingString(
        GuiGraphicsExtractor graphics, Font fontRenderer, Component text, int xStart, int yStart, int xEnd, int textColor
    ) {
        int textWidth = fontRenderer.width(text);
        int yEnd = yStart + 9;
        int maxRenderWidth = xEnd - xStart;
        if (textWidth > maxRenderWidth) {
            int textOverflow = textWidth - maxRenderWidth;
            double currentTime = Util.getMillis() / 1000.0;
            double scrollDuration = Math.max(textOverflow * 0.5, 3.0);
            double oscillation = Math.sin((Math.PI / 2) * Math.cos((Math.PI * 2) * currentTime / scrollDuration)) / 2.0 + 0.5;
            double scrollOffset = Mth.lerp(oscillation, 0.0, textOverflow);
            graphics.enableScissor(xStart, yStart, xEnd, yEnd);
            graphics.text(fontRenderer, text, xStart - (int)scrollOffset, yStart, textColor);
            graphics.disableScissor();
        } else {
            graphics.text(fontRenderer, text, xStart, yStart, textColor, false);
        }
    }

    public static boolean isPointInBox(double x, double y, int bx, int by, int width, int height) {
        return x >= bx && y >= by && x < bx + width && y < by + height;
    }
}
