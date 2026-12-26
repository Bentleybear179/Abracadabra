package net.bentleybear.abracadabra.buildinggadgets.client.screen;

import net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets.GuiIncrementer;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RelativePastePayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class PasteGUI extends Screen {
    private GuiIncrementer X;
    private GuiIncrementer Y;
    private GuiIncrementer Z;
    private List<GuiIncrementer> fields = new ArrayList<>();
    private ItemStack copyPasteTool;

    PasteGUI(ItemStack tool) {
        super(Component.literal(""));
        this.copyPasteTool = tool;
    }

    @Override
    public void init() {
        super.init();
        int x = this.width / 2;
        final int y = this.height / 2;
        this.fields.add(this.X = new GuiIncrementer(x - 96 - 10, y - 10, -16, 16, this::onChange));
        this.fields.add(this.Y = new GuiIncrementer(x - 32, y - 10, -16, 16, this::onChange));
        this.fields.add(this.Z = new GuiIncrementer(x + 32 + 10, y - 10, -16, 16, this::onChange));
        BlockPos currentOffset = GadgetNBT.getRelativePaste(this.copyPasteTool);
        this.X.setValue(currentOffset.getX());
        this.Y.setValue(currentOffset.getY());
        this.Z.setValue(currentOffset.getZ());
        List<AbstractButton> buttons = new ArrayList<AbstractButton>() {
            {
                this.add(new CopyGUI.CenteredButton(y + 20, 70, Component.translatable("building_gadgets.abracadabra.screen.confirm"), button -> {
                    PasteGUI.this.sendPacket();
                    PasteGUI.this.onClose();
                }));
                this.add(new CopyGUI.CenteredButton(y + 20, 40, Component.translatable("building_gadgets.abracadabra.screen.clear"), button -> {
                    PasteGUI.this.X.setValue(0);
                    PasteGUI.this.Y.setValue(0);
                    PasteGUI.this.Z.setValue(0);
                    PasteGUI.this.sendPacket();
                }));
            }
        };
        CopyGUI.CenteredButton.centerButtonList(buttons, x);
        buttons.forEach(x$0 -> this.addRenderableWidget(x$0));
        this.fields.forEach(x$0 -> this.addRenderableWidget(x$0));
    }

    private void sendPacket() {
        ClientPacketDistributor.sendToServer(new RelativePastePayload(new BlockPos(this.X.getValue(), this.Y.getValue(), this.Z.getValue())));
    }

    private void onChange(int value) {
        this.sendPacket();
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

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
        super.extractRenderState(guiGraphics);
        this.drawLabel(guiGraphics, "X", -75);
        this.drawLabel(guiGraphics, "Y", 0);
        this.drawLabel(guiGraphics, "Z", 75);
        guiGraphics.centeredText(this.font, Component.translatable("building_gadgets.abracadabra.screen.pasteheading"), this.width / 2, this.height / 2 - 60, -1);
    }

    private void drawLabel(GuiGraphicsExtractor guiGraphics, String name, int x) {
        guiGraphics.text(this.font, name, this.width / 2 + x, this.height / 2 - 30, -1, false);
    }
}
