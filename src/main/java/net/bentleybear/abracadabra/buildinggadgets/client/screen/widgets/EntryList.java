package net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Mth;

public class EntryList<E extends ObjectSelectionList.Entry<E>> extends ObjectSelectionList<E> {
    public static final int SCROLL_BAR_WIDTH = 6;

    public EntryList(int left, int top, int width, int height, int slotHeight) {
        super(Minecraft.getInstance(), width, height, top, slotHeight);
        this.setX(left);
    }

    @Override
    protected void extractScrollbar(GuiGraphicsExtractor graphics) {
        if (this.scrollable()) {
            int left = this.scrollBarX();
            int right = left + 6;
            int top = this.getY();
            int bottom = this.getBottom();
            int scrollerHeight = this.scrollerHeight();
            scrollerHeight = Math.clamp(scrollerHeight, 32, bottom - top - 8);
            int scrollerTop = this.scrollBarY();
            graphics.fill(left, top, right, bottom, -16777216);
            graphics.fill(left, scrollerTop, right, scrollerTop + scrollerHeight, -8355712);
            graphics.fill(left, scrollerTop, right - 1, scrollerTop + scrollerHeight - 1, -4144960);
        }
    }

    @Override
    protected void extractListBackground(GuiGraphicsExtractor graphics) {
        graphics.fillGradient(this.getX(), this.getY(), this.getRight(), this.getBottom(), -1072689136, -804253680);
    }

    protected void extractSelection(GuiGraphicsExtractor graphics, E entry, int outlineColor) {
        int top = entry.getY();
        int bottom = top + entry.getHeight();
        int left = this.getX() + 3;
        int right = this.getX() + (this.width + this.getRowWidth()) / 2;
        graphics.fill(left, top - 2, right, bottom + 2, outlineColor);
        graphics.fill(left + 1, top - 1, right - 1, bottom + 1, -16777216);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.setDragging(true);
        super.mouseClicked(event, doubleClick);
        return this.isMouseOver(event.x(), event.y());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.setDragging(false);
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (super.mouseDragged(event, dx, dy)) {
            return true;
        }

        if (this.isMouseOver(event.x(), event.y())) {
            this.setScrollAmount(this.scrollAmount() - dy);
        }

        return true;
    }

    @Override
    public int getRowWidth() {
        return this.getWidth() - 30;
    }
}
