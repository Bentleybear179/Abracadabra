package net.bentleybear.abracadabra.buildinggadgets.client.screen;

import com.mojang.blaze3d.platform.InputConstants;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.client.renderer.GuiTemplatePreview;
import net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets.ScrollingMaterialList;
import net.bentleybear.abracadabra.buildinggadgets.common.blockentities.TemplateManagerBE;
import net.bentleybear.abracadabra.buildinggadgets.common.containers.TemplateManagerContainer;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCopyPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCutPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.items.Redprint;
import net.bentleybear.abracadabra.buildinggadgets.common.items.TemplateItem;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.SendPastePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.UpdateTemplateManagerPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetDataClient;
import net.bentleybear.abracadabra.buildinggadgets.setup.GadgetDataComponents;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.Template;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.joml.Matrix3x2f;

public class TemplateManagerGUI extends AbstractContainerScreen<TemplateManagerContainer> {
    private static final Identifier background = Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/building_gadgets/template_manager.png");
    private final Rect2i panel = new Rect2i(-12, 12, 136, 80);
    private boolean panelClicked;
    private int clickButton;
    private int clickX;
    private int clickY;
    private float initRotX;
    private float initRotY;
    private float initZoom;
    private float initPanX;
    private float initPanY;
    private float momentumX;
    private float momentumY;
    private float rotX = 0.0F;
    private float rotY = 0.0F;
    private float zoom = 1.0F;
    private float panX = 0.0F;
    private float panY = 0.0F;
    private EditBox nameField;
    private Button buttonSave;
    private Button buttonLoad;
    private Button buttonCopy;
    private Button buttonPaste;
    private Button buttonToggleViewport;
    private int renderSlot = 0;
    private static final UUID EMPTY_UUID = new UUID(0L, 0L);
    public static UUID gadgetUUID = EMPTY_UUID;
    public static UUID templateUUID = EMPTY_UUID;
    public static UUID copyPasteUUIDCache = EMPTY_UUID;
    private static ArrayList<StatePos> statePosCache;
    private final TemplateManagerBE be;
    private final TemplateManagerContainer container;
    private ScrollingMaterialList scrollingList;
    private boolean showMaterialList = false;

    public TemplateManagerGUI(TemplateManagerContainer container, Inventory playerInventory, Component title) {
        super(container, playerInventory, Component.literal(""));
        this.container = container;
        this.be = container.getTe();
    }

    @Override
    public void init() {
        super.init();
        this.nameField = new EditBox(
            this.font, this.leftPos - 20 + 8, this.topPos - 5, this.imageWidth - 16, 9 + 3, Component.translatable("building_gadgets.abracadabra.screen.namefieldtext")
        );
        this.updateNameField();
        int x = this.leftPos - 20 + 180;
        this.buttonSave = this.addRenderableWidget(
            Button.builder(Component.translatable("building_gadgets.abracadabra.buttons.save"), b -> this.onSave()).pos(x, this.topPos + 15).size(60, 15).build()
        );
        this.buttonLoad = this.addRenderableWidget(
            Button.builder(Component.translatable("building_gadgets.abracadabra.buttons.load"), b -> this.onLoad()).pos(x, this.topPos + 32).size(60, 15).build()
        );
        this.buttonCopy = this.addRenderableWidget(
            Button.builder(Component.translatable("building_gadgets.abracadabra.buttons.copy"), b -> this.onCopy()).pos(x, this.topPos + 50).size(60, 15).build()
        );
        this.buttonPaste = this.addRenderableWidget(
            Button.builder(Component.translatable("building_gadgets.abracadabra.buttons.paste"), b -> this.onPaste()).pos(x, this.topPos + 67).size(60, 15).build()
        );
        this.buttonToggleViewport = this.addRenderableWidget(
            Button.builder(Component.translatable("building_gadgets.abracadabra.buttons.render"), b -> this.onToggleViewport()).pos(x, this.topPos + 85).size(60, 15).build()
        );
        this.renderSlot = 1;
        this.nameField.setMaxLength(50);
        this.nameField.setVisible(true);
        this.addRenderableWidget(this.nameField);
        this.scrollingList = new ScrollingMaterialList(
            this,
            this.leftPos + this.panel.getX(),
            this.topPos + this.panel.getY(),
            this.panel.getWidth(),
            this.panel.getHeight(),
            this.container.getSlot(this.renderSlot).getItem()
        );
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        this.updateAsNeeded();
        if (this.showMaterialList) {
            if (!this.renderables.contains(this.scrollingList)) {
                this.addRenderableWidget(this.scrollingList);
            }
        } else {
            this.removeWidget(this.scrollingList);
            this.submit3DPreview(graphics);
        }
    }

    private void submit3DPreview(GuiGraphicsExtractor graphics) {
        int x0 = this.leftPos + this.panel.getX();
        int y0 = this.topPos + this.panel.getY();
        int x1 = x0 + this.panel.getWidth();
        int y1 = y0 + this.panel.getHeight();
        graphics.fill(x0, y0, x1, y1, -14671840);
        if (statePosCache != null && !statePosCache.isEmpty()) {
            int guiScale = Minecraft.getInstance().getWindow().getGuiScale();
            if (guiScale < 1) {
                guiScale = 1;
            }

            ScreenRectangle scissor = graphics.peekScissorStack();
            GuiTemplatePreview.State state = new GuiTemplatePreview.State(
                x0,
                y0,
                x1,
                y1,
                new Matrix3x2f(graphics.pose()),
                scissor,
                guiScale,
                this.rotX,
                this.rotY,
                this.zoom,
                this.panX,
                this.panY,
                copyPasteUUIDCache,
                statePosCache
            );
            graphics.submitPictureInPictureRenderState(state);
        }
    }

    public void updateNameField() {
        ItemStack gadgetStack = this.container.getSlot(0).getItem();
        ItemStack templateStack = this.container.getSlot(1).getItem();
        String gadgetName = GadgetNBT.getTemplateName(gadgetStack);
        String templateName = GadgetNBT.getTemplateName(templateStack);
        this.nameField.setValue(templateName.isEmpty() ? gadgetName : templateName);
    }

    public void updateAsNeeded() {
        if (this.scrollingList != null) {
            ItemStack gadgetStack = this.container.getSlot(0).getItem();
            ItemStack templateStack = this.container.getSlot(1).getItem();
            boolean updatePanel = false;
            UUID gadgetStackUUID = EMPTY_UUID;
            if (gadgetStack.has(GadgetDataComponents.GADGET_UUID)) {
                gadgetStackUUID = GadgetNBT.getUUID(gadgetStack);
            }

            UUID templateStackUUID = EMPTY_UUID;
            if (templateStack.has(GadgetDataComponents.GADGET_UUID)) {
                templateStackUUID = GadgetNBT.getUUID(templateStack);
            }

            if (!gadgetStackUUID.equals(gadgetUUID)) {
                gadgetUUID = gadgetStackUUID;
                updatePanel = true;
            }

            if (!templateStackUUID.equals(templateUUID)) {
                templateUUID = templateStackUUID;
                updatePanel = true;
            }

            if (updatePanel) {
                this.updateNameField();
            }

            this.updatePanelIfNeeded();
        }
    }

    public boolean updatePanelIfNeeded() {
        ItemStack gadget = this.container.getSlot(this.renderSlot).getItem();
        UUID gadgetUUID = GadgetNBT.getUUID(gadget);
        if (!gadget.isEmpty()
            && (
                gadget.getItem() instanceof GadgetCopyPaste
                    || gadget.getItem() instanceof TemplateItem
                    || gadget.getItem() instanceof Redprint
                    || gadget.getItem() instanceof GadgetCutPaste
            )) {
            if (!GadgetDataClient.isClientUpToDate(gadget)) {
                return false;
            }

            UUID BGClientUUID = GadgetDataClient.getCopyUUID(gadgetUUID);
            if (BGClientUUID != null && copyPasteUUIDCache.equals(BGClientUUID)) {
                return false;
            }

            copyPasteUUIDCache = BGClientUUID;
            statePosCache = GadgetDataClient.getLookupFromUUID(gadgetUUID);
            this.scrollingList.setTemplateItem(gadget);
            return true;
        } else {
            copyPasteUUIDCache = UUID.randomUUID();
            this.resetViewport();
            this.scrollingList.setTemplateItem(gadget);
            return false;
        }
    }

    /** The panel with the buttons, which JEI keeps clear. */
    public Rect2i buttonsArea() {
        return new Rect2i(this.leftPos - 20 + this.imageWidth, this.topPos + 8, 71, 105);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, background, this.leftPos - 20, this.topPos - 12, 0.0F, 0.0F, this.imageWidth, this.imageHeight + 25, 256, 256);
        graphics.blit(
            GuiPipeline.TEXTURED,
            background,
            this.leftPos - 20 + this.imageWidth,
            this.topPos + 8,
            this.imageWidth + 3,
            30.0F,
            71,
            this.imageHeight,
            256,
            256
        );
        if (this.buttonCopy != null && this.buttonPaste != null && this.buttonLoad != null && !this.buttonCopy.isHovered() && !this.buttonPaste.isHovered()) {
            if (this.buttonLoad.isHovered()) {
                graphics.blit(
                    GuiPipeline.TEXTURED, background, this.leftPos + this.imageWidth - 44, this.topPos + 38, this.imageWidth, 0.0F, 17, 24, 256, 256
                );
            } else {
                graphics.blit(
                    GuiPipeline.TEXTURED, background, this.leftPos + this.imageWidth - 44, this.topPos + 38, this.imageWidth + 17, 0.0F, 16, 24, 256, 256
                );
            }
        }
    }

    private void resetViewport() {
        this.rotX = 0.0F;
        this.rotY = 0.0F;
        this.zoom = 1.0F;
        this.momentumX = 0.0F;
        this.momentumY = 0.0F;
        this.panX = 0.0F;
        this.panY = 0.0F;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int mouseButton = event.isLeftMouse() ? 0 : event.isRightMouse() ? 1 : event.isMiddleMouse() ? 2 : -1;
        if (this.panel.contains((int)mouseX - this.leftPos, (int)mouseY - this.topPos)) {
            if (this.showMaterialList) {
                this.setFocused(this.scrollingList);
            } else {
                this.clickButton = mouseButton;
                this.panelClicked = true;
                this.clickX = this.mouseX();
                this.clickY = this.mouseY();
            }
        }

        if (!this.panel.contains((int)mouseX - this.leftPos, (int)mouseY - this.topPos)) {
            this.scrollingList.setSelected(null);
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.panelClicked = false;
        this.initRotX = this.rotX;
        this.initRotY = this.rotY;
        this.initPanX = this.panX;
        this.initPanY = this.panY;
        this.initZoom = this.zoom;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return !this.showMaterialList
            ? super.mouseDragged(event, dx, dy)
            : this.getFocused() != null && this.isDragging() && event.isLeftMouse() && this.getFocused().mouseDragged(event, dx, dy);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            this.onClose();
            return true;
        } else {
            return this.nameField.isFocused() ? this.nameField.keyPressed(event) : super.keyPressed(event);
        }
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        super.extractContents(graphics);
        if (this.buttonSave != null
            && this.buttonLoad != null
            && this.buttonPaste != null
            && (this.buttonSave.isHovered() || this.buttonLoad.isHovered() || this.buttonPaste.isHovered())) {
            graphics.nextStratum();
            graphics.pose().pushMatrix();
            graphics.pose().translate(this.leftPos, this.topPos);
            this.drawSlotOverlay(graphics, this.buttonLoad.isHovered() ? this.container.getSlot(0) : this.container.getSlot(1));
            graphics.pose().popMatrix();
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        if (this.panelClicked) {
            if (this.clickButton == 0) {
                this.rotX = this.initRotX - (this.mouseY() - this.clickY);
                this.rotY = this.initRotY + (this.mouseX() - this.clickX);
            } else if (this.clickButton == 1) {
                this.panX = this.initPanX + (this.mouseX() - this.clickX) / 8.0F;
                this.panY = this.initPanY + (this.mouseY() - this.clickY) / 8.0F;
            } else if (this.clickButton == 2) {
                this.resetViewport();
            }
        }

        this.rotX = this.rotX + this.momentumX;
        this.rotY = this.rotY + this.momentumY;
        float momentumDampening = 0.98F;
        this.momentumX *= momentumDampening;
        this.momentumY *= momentumDampening;
        if (!this.nameField.isFocused() && this.nameField.getValue().isEmpty()) {
            graphics.text(
                this.font,
                Component.translatable("building_gadgets.abracadabra.screen.templateplaceholder"),
                this.nameField.getX() - this.leftPos + 4,
                this.nameField.getY() + 2 - this.topPos,
                -10263709
            );
        }
    }

    /** The pointer's position in the window's own pixels. */
    private int mouseX() {
        return (int)(this.getMinecraft().mouseHandler.getScaledXPos(this.getMinecraft().getWindow()) * this.getMinecraft().getWindow().getGuiScale());
    }

    private int mouseY() {
        return (int)(this.getMinecraft().mouseHandler.getScaledYPos(this.getMinecraft().getWindow()) * this.getMinecraft().getWindow().getGuiScale());
    }

    private void drawSlotOverlay(GuiGraphicsExtractor graphics, Slot slot) {
        graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, -1677656065);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double mouseDeltaX, double mouseDeltaY) {
        this.zoom = this.initZoom + (float)mouseDeltaY * 2.0F;
        if (this.zoom < -200.0F) {
            this.zoom = -200.0F;
        }

        if (this.zoom > 5000.0F) {
            this.zoom = 5000.0F;
        }

        return super.mouseScrolled(mouseX, mouseY, mouseDeltaX, mouseDeltaY);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (!this.panelClicked) {
            this.initRotX = this.rotX;
            this.initRotY = this.rotY;
            this.initZoom = this.zoom;
            this.initPanX = this.panX;
            this.initPanY = this.panY;
        }
    }

    private void onToggleViewport() {
        this.showMaterialList = !this.showMaterialList;
        if (this.showMaterialList) {
            this.buttonToggleViewport.setMessage(Component.translatable("building_gadgets.abracadabra.buttons.materials"));
        } else {
            this.buttonToggleViewport.setMessage(Component.translatable("building_gadgets.abracadabra.buttons.render"));
        }
    }

    private void onSave() {
        ClientPacketDistributor.sendToServer(new UpdateTemplateManagerPayload(this.be.getBlockPos(), 0, this.nameField.getValue()));
    }

    private void onLoad() {
        ClientPacketDistributor.sendToServer(new UpdateTemplateManagerPayload(this.be.getBlockPos(), 1, this.nameField.getValue()));
    }

    private Template getTemplate() {
        ItemStack templateStack = this.container.getSlot(1).getItem();
        Template template = new Template("", new ArrayList<>());
        if (templateStack.isEmpty()) {
            return template;
        }

        UUID templateUUID = GadgetNBT.getUUID(templateStack);
        ArrayList<StatePos> statePosCache = GadgetDataClient.getLookupFromUUID(templateUUID);
        return statePosCache != null && !statePosCache.isEmpty() ? new Template(this.nameField.getValue(), statePosCache) : template;
    }

    private void onCopy() {
        Template template = this.getTemplate();
        if (!template.statePosArrayList.isEmpty()) {
            try {
                String json = template.toJson();
                this.getMinecraft().keyboardHandler.setClipboard(json);
            } catch (Exception e) {
                System.out.println(e);
            }
        }
    }

    private void onPaste() {
        assert this.getMinecraft().player != null;
        String CBString = this.getMinecraft().keyboardHandler.getClipboard();
        ArrayList<StatePos> statePosArrayList;
        try {
            Template template = new Template(CBString);
            if (template.statePosArrayList == null || template.statePosArrayList.equals("")) {
                return;
            }

            CompoundTag deserializedNBT = TagParser.parseCompoundFully(template.statePosArrayList);
            statePosArrayList = GadgetData.statePosListFromNBTMapArray(deserializedNBT);
        } catch (Exception e) {
            this.getMinecraft().gui.hud.setOverlayMessage(Component.translatable("building_gadgets.abracadabra.screen.invalidjson"), false);
            return;
        }

        if (!statePosArrayList.isEmpty()) {
            CompoundTag serverTag = GadgetData.statePosListToNBTMapArray(statePosArrayList);
            UUID copyUUID = UUID.randomUUID();
            ClientPacketDistributor.sendToServer(new SendPastePayload(copyUUID, serverTag));
        }
    }
}
