package net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets;

import com.mojang.blaze3d.platform.InputConstants;

import net.bentleybear.abracadabra.buildinggadgets.client.screen.MaterialListGUI;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetDataClient;
import net.bentleybear.abracadabra.buildinggadgets.util.BuildingUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.ItemStackKey;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class ScrollingMaterialList extends EntryList<ScrollingMaterialList.Entry> {
    private static final int UPDATE_MILLIS = 1000;
    public static final int TOP = 16;
    public static final int BOTTOM = 32;
    private static final int SLOT_SIZE = 18;
    private static final int MARGIN = 2;
    private static final int ENTRY_HEIGHT = Math.max(22, 9 * 2 + 6);
    private static final int LINE_SIDE_MARGIN = 8;
    private Screen gui;
    private ScrollingMaterialList.SortingModes sortingMode;
    private long lastUpdate;
    private ArrayList<StatePos> statePosArrayList;
    private Map<ItemStackKey, Integer> itemCountsMap;
    private ItemStack templateItem;
    public List<Component> hoveringText;

    public ScrollingMaterialList(Screen gui, int windowLeftX, int windowTopY, int windowWidth, int windowHeight, ItemStack templateItem) {
        super(windowLeftX, windowTopY, windowWidth, windowHeight, ENTRY_HEIGHT);
        this.gui = gui;
        this.setSortingMode(ScrollingMaterialList.SortingModes.NAME);
        this.setTemplateItem(templateItem);
        this.updateEntries();
    }

    public void setTemplateItem(ItemStack templateItem) {
        this.templateItem = templateItem;
        this.statePosArrayList = new ArrayList<>();
        this.updateEntries();
    }

    private void updateEntries() {
        this.lastUpdate = System.currentTimeMillis();
        this.clearEntries();
        this.setScrollAmount(0.0);
        if (this.statePosArrayList == null || this.statePosArrayList.isEmpty()) {
            this.statePosArrayList = GadgetDataClient.getLookupFromUUID(GadgetNBT.getUUID(this.templateItem));
        }

        Player player = Minecraft.getInstance().player;
        if (player != null) {
            this.itemCountsMap = StatePos.getItemList(this.statePosArrayList, Minecraft.getInstance().level, player);

            for (Map.Entry<ItemStackKey, Integer> entry : this.itemCountsMap.entrySet()) {
                if (!entry.getKey().getStack().isEmpty()) {
                    int itemCount = BuildingUtils.countItemStacks(player, entry.getKey().getStack());
                    this.addEntry(new ScrollingMaterialList.Entry(this, entry.getKey().getStack(), entry.getValue(), itemCount));
                }
            }

            this.sort();
        }
    }

    @Override
    protected int scrollBarX() {
        return this.getRight() - 2 - 6;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_E) {
            assert Minecraft.getInstance().player != null;
            Minecraft.getInstance().player.closeContainer();
            return true;
        } else {
            return super.keyPressed(event);
        }
    }

    public void reset() {
        this.itemCountsMap = null;
    }

    public ScrollingMaterialList.SortingModes getSortingMode() {
        return this.sortingMode;
    }

    public void setSortingMode(ScrollingMaterialList.SortingModes sortingMode) {
        this.sortingMode = sortingMode;
        this.sort();
    }

    private void sort() {
        super.sort(this.sortingMode.getComparator());
    }

    public static class Entry extends ObjectSelectionList.Entry<ScrollingMaterialList.Entry> {
        private ScrollingMaterialList parent;
        private int required;
        private int available;
        private ItemStack stack;
        private String itemName;
        private String amount;
        private int widthItemName;
        private int widthAmount;
        private int hoveringTextX;
        private int hoveringTextY;

        public Entry(ScrollingMaterialList parent, ItemStack item, int required, int available) {
            this.parent = parent;
            this.required = required;
            this.available = Math.clamp(available, 0, required);
            this.stack = item;
            this.itemName = this.stack.getHoverName().getString();
            this.amount = this.available + "/" + required;
            this.widthItemName = Minecraft.getInstance().font.width(this.itemName);
            this.widthAmount = Minecraft.getInstance().font.width(this.amount);
        }

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
            int mouseX = graphics.mouseX();
            int mouseY = graphics.mouseY();
            int leftX = this.getX();
            int topY = this.getY();
            int entryWidth = this.getWidth();
            int entryHeight = this.getHeight();
            int right = leftX + entryWidth - 4;
            int bottom = topY + entryHeight;
            int slotX = leftX + 2 - 15;
            int slotY = topY + 2;
            this.drawIcon(graphics, this.stack, slotX, slotY);
            this.drawTextOverlay(graphics, right, topY, bottom, slotX);
            this.drawHoveringText(this.stack, slotX, slotY, mouseX, mouseY);
        }

        private void drawTextOverlay(GuiGraphicsExtractor graphics, int right, int top, int bottom, int slotX) {
            int itemNameX = slotX + 18 + 2;
            Font fontRenderer = Minecraft.getInstance().font;
            int rightEdge = MaterialListGUI.getXForAlignedRight(right, fontRenderer.width(this.amount)) - 5;
            MaterialListGUI.renderTextVerticalCenter(graphics, this.itemName, itemNameX, rightEdge, top, bottom, Color.WHITE.getRGB());
            MaterialListGUI.renderTextHorizontalRight(graphics, this.amount, right, MaterialListGUI.getYForAlignedCenter(top, bottom, 9), this.getTextColor());
        }

        private void drawHoveringText(ItemStack item, int slotX, int slotY, int mouseX, int mouseY) {
            if (MaterialListGUI.isPointInBox(mouseX, mouseY, slotX, slotY, 18, 18)) {
                this.setTaskHoveringText(mouseX, mouseY, MaterialListGUI.getTooltipFromItem(Minecraft.getInstance(), item));
            }
        }

        private void drawIcon(GuiGraphicsExtractor graphics, ItemStack item, int slotX, int slotY) {
            graphics.item(item, slotX, slotY);
        }

        private boolean hasEnoughItems() {
            return this.required == this.available;
        }

        private int getTextColor() {
            return this.hasEnoughItems() ? Color.GREEN.getRGB() : (this.available == 0 ? Color.RED.getRGB() : Color.YELLOW.getRGB());
        }

        public int getRequired() {
            return this.required;
        }

        public int getAvailable() {
            return this.available;
        }

        public int getMissing() {
            return this.required - this.available;
        }

        public ItemStack getStack() {
            return this.stack;
        }

        public String getItemName() {
            return this.itemName;
        }

        public String getFormattedRequired() {
            int maxSize = this.stack.getMaxStackSize();
            int stacks = this.required / maxSize;
            int leftover = this.required % maxSize;
            return stacks == 0 ? String.valueOf(leftover) : stacks + "×" + maxSize + "+" + leftover;
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (this.isMouseOver(event.x(), event.y())) {
                this.parent.setSelected(this);
                return true;
            } else {
                return false;
            }
        }

        public boolean isSelected() {
            return this.parent.getSelected() == this;
        }

        @Override
        public Component getNarration() {
            return Component.empty();
        }

        public void setTaskHoveringText(int x, int y, List<Component> text) {
            this.hoveringTextX = x;
            this.hoveringTextY = y;
            this.parent.hoveringText = text;
        }
    }

    public enum SortingModes {
        NAME(Comparator.comparing(ScrollingMaterialList.Entry::getItemName), Component.translatable("building_gadgets.abracadabra.screen.sortaz")),
        NAME_REVERSED(NAME.getComparator().reversed(), Component.translatable("building_gadgets.abracadabra.screen.sortza")),
        REQUIRED(Comparator.comparingInt(ScrollingMaterialList.Entry::getRequired), Component.translatable("building_gadgets.abracadabra.screen.requiredasc")),
        REQUIRED_REVERSED(REQUIRED.getComparator().reversed(), Component.translatable("building_gadgets.abracadabra.screen.requireddesc")),
        MISSING(Comparator.comparingInt(ScrollingMaterialList.Entry::getMissing), Component.translatable("building_gadgets.abracadabra.screen.missingasc")),
        MISSING_REVERSED(MISSING.getComparator().reversed(), Component.translatable("building_gadgets.abracadabra.screen.missingdesc"));

        private final Comparator<ScrollingMaterialList.Entry> comparator;
        private final Component translatable;
        public static final ScrollingMaterialList.SortingModes[] VALUES = values();

        SortingModes(Comparator<ScrollingMaterialList.Entry> comparator, Component translatable) {
            this.comparator = comparator;
            this.translatable = translatable;
        }

        public Comparator<ScrollingMaterialList.Entry> getComparator() {
            return this.comparator;
        }

        public Component getTranslatable() {
            return this.translatable;
        }

        public ScrollingMaterialList.SortingModes next() {
            int nextIndex = this.ordinal() + 1;
            return VALUES[nextIndex >= VALUES.length ? 0 : nextIndex];
        }
    }
}
