package net.bentleybear.abracadabra.buildinggadgets.client.screen;

import net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets.GuiIncrementer;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.CopyCoordsPayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiGraphicsExtractor.HoveredTextEffects;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class CopyGUI extends Screen {
    private GuiIncrementer startX;
    private GuiIncrementer startY;
    private GuiIncrementer startZ;
    private GuiIncrementer endX;
    private GuiIncrementer endY;
    private GuiIncrementer endZ;
    private boolean absoluteCoords = false;
    private int x;
    private int y;
    private ItemStack copyPasteTool;
    private BlockPos startPos;
    private BlockPos endPos;
    private Button absoluteButton;
    private List<GuiIncrementer> fields = new ArrayList<>();

    public CopyGUI(ItemStack tool) {
        super(Component.literal(""));
        this.copyPasteTool = tool;
    }

    @Override
    public void init() {
        super.init();
        this.fields.clear();
        this.x = this.width / 2;
        this.y = this.height / 2;
        this.startPos = GadgetNBT.getCopyStartPos(this.copyPasteTool);
        this.endPos = GadgetNBT.getCopyEndPos(this.copyPasteTool);
        int incrementerWidth = 96;
        this.fields.add(this.startX = new GuiIncrementer(this.x - incrementerWidth - 35, this.y - 40, this::onChange));
        this.fields.add(this.startY = new GuiIncrementer(this.x - 32, this.y - 40, this::onChange));
        this.fields.add(this.startZ = new GuiIncrementer(this.x + 32 + 35, this.y - 40, this::onChange));
        this.fields.add(this.endX = new GuiIncrementer(this.x - incrementerWidth - 35, this.y - 15, this::onChange));
        this.fields.add(this.endY = new GuiIncrementer(this.x - 32, this.y - 15, this::onChange));
        this.fields.add(this.endZ = new GuiIncrementer(this.x + 32 + 35, this.y - 15, this::onChange));
        this.fields.forEach(x$0 -> this.addRenderableWidget(x$0));
        List<AbstractButton> buttons = new ArrayList<AbstractButton>() {
            {
                this.add(new CopyGUI.CenteredButton(CopyGUI.this.y + 20, 50, Component.translatable("building_gadgets.abracadabra.screen.confirm"), button -> {
                    CopyGUI.this.sendPacket();
                    CopyGUI.this.onClose();
                }));
                this.add(
                    new CopyGUI.CenteredButton(CopyGUI.this.y + 20, 50, Component.translatable("building_gadgets.abracadabra.screen.close"), button -> CopyGUI.this.onClose())
                );
                this.add(new CopyGUI.CenteredButton(CopyGUI.this.y + 20, 50, Component.translatable("building_gadgets.abracadabra.screen.clear"), button -> {
                    ClientPacketDistributor.sendToServer(new CopyCoordsPayload(GadgetNBT.nullPos, GadgetNBT.nullPos));
                    CopyGUI.this.onClose();
                }));
                CopyGUI.this.absoluteButton = new CopyGUI.CenteredButton(
                    CopyGUI.this.y + 20, 120, Component.translatable("building_gadgets.abracadabra.screen.absolutecoords"), button -> {
                        CopyGUI.this.coordsModeSwitch();
                        CopyGUI.this.updateTextFields();
                    }
                );
                this.add(CopyGUI.this.absoluteButton);
            }
        };
        this.updateTextFields();
        CopyGUI.CenteredButton.centerButtonList(buttons, this.x);
        buttons.forEach(x$0 -> this.addRenderableWidget(x$0));
    }

    private void drawFieldLabel(GuiGraphicsExtractor guiGraphics, Component name, int x, int y) {
        guiGraphics.text(this.font, name, this.x + x, this.y + y, -1);
    }

    private void onChange(int value) {
        this.sendPacket();
    }

    private void sendPacket() {
        if (this.absoluteCoords) {
            this.startPos = new BlockPos(this.startX.getValue(), this.startY.getValue(), this.startZ.getValue());
            this.endPos = new BlockPos(this.endX.getValue(), this.endY.getValue(), this.endZ.getValue());
        } else {
            this.startPos = new BlockPos(
                this.startPos.getX() + this.startX.getValue(), this.startPos.getY() + this.startY.getValue(), this.startPos.getZ() + this.startZ.getValue()
            );
            this.endPos = new BlockPos(
                this.startPos.getX() + this.endX.getValue(), this.startPos.getY() + this.endY.getValue(), this.startPos.getZ() + this.endZ.getValue()
            );
            this.startX.setValue(0, false);
            this.startY.setValue(0, false);
            this.startZ.setValue(0, false);
        }

        ClientPacketDistributor.sendToServer(new CopyCoordsPayload(this.startPos, this.endPos));
    }

    private void coordsModeSwitch() {
        this.absoluteCoords = !this.absoluteCoords;
    }

    private void updateTextFields() {
        if (this.absoluteCoords) {
            this.absoluteButton.setMessage(Component.translatable("building_gadgets.abracadabra.screen.relativecoords"));
            BlockPos start = this.startX.getValue() != 0
                ? new BlockPos(
                    this.startPos.getX() + this.startX.getValue(), this.startPos.getY() + this.startY.getValue(), this.startPos.getZ() + this.startZ.getValue()
                )
                : this.startPos;
            BlockPos end = this.endX.getValue() != 0
                ? new BlockPos(
                    this.startPos.getX() + this.endX.getValue(), this.startPos.getY() + this.endY.getValue(), this.startPos.getZ() + this.endZ.getValue()
                )
                : this.endPos;
            this.startX.setValue(start.getX(), false);
            this.startY.setValue(start.getY(), false);
            this.startZ.setValue(start.getZ(), false);
            this.endX.setValue(end.getX(), false);
            this.endY.setValue(end.getY(), false);
            this.endZ.setValue(end.getZ(), false);
        } else {
            this.absoluteButton.setMessage(Component.translatable("building_gadgets.abracadabra.screen.absolutecoords"));
            this.startX.setValue(this.startX.getValue() != 0 ? this.startX.getValue() - this.startPos.getX() : 0, false);
            this.startY.setValue(this.startY.getValue() != 0 ? this.startY.getValue() - this.startPos.getY() : 0, false);
            this.startZ.setValue(this.startZ.getValue() != 0 ? this.startZ.getValue() - this.startPos.getZ() : 0, false);
            this.endX.setValue(this.endX.getValue() != 0 ? this.endX.getValue() - this.startPos.getX() : this.endPos.getX() - this.startPos.getX(), false);
            this.endY.setValue(this.endY.getValue() != 0 ? this.endY.getValue() - this.startPos.getY() : this.endPos.getY() - this.startPos.getY(), false);
            this.endZ.setValue(this.endZ.getValue() != 0 ? this.endZ.getValue() - this.startPos.getZ() : this.endPos.getZ() - this.startPos.getZ(), false);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
        super.extractRenderState(guiGraphics);
        this.drawFieldLabel(guiGraphics, Component.translatable("building_gadgets.abracadabra.screen.start").append(" X"), -175, -36);
        this.drawFieldLabel(guiGraphics, Component.literal("Y"), -45, -36);
        this.drawFieldLabel(guiGraphics, Component.literal("Z"), 55, -36);
        this.drawFieldLabel(guiGraphics, Component.translatable("building_gadgets.abracadabra.screen.end").append(" X"), -167, -11);
        this.drawFieldLabel(guiGraphics, Component.literal("Y"), -45, -11);
        this.drawFieldLabel(guiGraphics, Component.literal("Z"), 55, -11);
        guiGraphics.centeredText(this.font, Component.translatable("building_gadgets.abracadabra.screen.copyheading"), this.x, this.y - 80, -1);
        guiGraphics.centeredText(this.font, Component.translatable("building_gadgets.abracadabra.screen.copysubheading"), this.x, this.y - 68, -1);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        this.fields.forEach(field -> field.keyPressed(event));
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        this.fields.forEach(field -> field.charTyped(event));
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    static class CenteredButton extends Button {
        CenteredButton(int y, int width, Component text, OnPress onPress) {
            super(builder(text, onPress).pos(0, y).size(width, 20));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            this.extractDefaultSprite(graphics);
            this.extractDefaultLabel(graphics.textRendererForWidget(this, HoveredTextEffects.NONE));
        }

        static void centerButtonList(List<AbstractButton> buttons, int startX) {
            int collectiveWidth = buttons.stream().mapToInt(AbstractWidget::getWidth).sum() + (buttons.size() - 1) * 5;
            int nextX = startX - collectiveWidth / 2;

            for (AbstractButton button : buttons) {
                button.setX(nextX);
                nextX += button.getWidth() + 5;
            }
        }
    }
}
