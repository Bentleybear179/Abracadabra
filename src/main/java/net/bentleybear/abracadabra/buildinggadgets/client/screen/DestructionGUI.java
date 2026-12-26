package net.bentleybear.abracadabra.buildinggadgets.client.screen;

import net.bentleybear.abracadabra.buildinggadgets.client.KeyBindings;
import net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets.GuiIconActionable;
import net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets.IncrementalSliderWidget;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.AnchorPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.DestructionRangesPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RenderChangePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.ToggleSettingPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.UndoPayload;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nonnull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class DestructionGUI extends Screen {
    private final Set<IncrementalSliderWidget> sliders = new HashSet<>();
    private IncrementalSliderWidget left;
    private IncrementalSliderWidget right;
    private IncrementalSliderWidget up;
    private IncrementalSliderWidget down;
    private IncrementalSliderWidget depth;
    private int originalLeft;
    private int originalRight;
    private int originalUp;
    private int originalDown;
    private int originalDepth;
    private Button confirm;
    private String sizeString = "";
    private boolean isValidSize = true;
    private boolean keyDown = false;
    private final ItemStack destructionGadget;
    private Button renderTypeButton;
    private GadgetNBT.RenderTypes renderType;

    public DestructionGUI(ItemStack tool, boolean keyDown) {
        super(Component.empty());
        this.destructionGadget = tool;
        this.keyDown = keyDown;
        this.renderType = GadgetNBT.getRenderType(tool);
    }

    @Override
    public void init() {
        super.init();
        int x = this.width / 2;
        int y = this.height / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("building_gadgets.abracadabra.screen.revert"), b -> {
            this.depth.setValue(this.originalDepth);
            this.right.setValue(this.originalRight);
            this.left.setValue(this.originalLeft);
            this.up.setValue(this.originalUp);
            this.down.setValue(this.originalDown);
            this.sendPacket();
        }).pos(x - 30, y + 65).size(60, 20).build());
        int buttonSize = 25;
        int buttonGap = 5;
        int numButtons = 5;
        int totalButtonWidth = numButtons * buttonSize + (numButtons - 1) * buttonGap;
        int buttonStartX = x - totalButtonWidth / 2;
        Button undo_button = new GuiIconActionable(buttonStartX, y - 75, "undo", Component.translatable("building_gadgets.abracadabra.radialmenu.undo"), false, send -> {
            if (send) {
                ClientPacketDistributor.sendToServer(new UndoPayload());
            }

            return false;
        });
        this.addRenderableWidget(undo_button);
        Button anchorButton = new GuiIconActionable(
            buttonStartX + buttonSize + buttonGap, y - 75, "anchor", Component.translatable("building_gadgets.abracadabra.radialmenu.anchor"), true, send -> {
                if (send) {
                    ClientPacketDistributor.sendToServer(new AnchorPayload());
                }

                return !GadgetNBT.getAnchorPos(this.destructionGadget).equals(GadgetNBT.nullPos);
            }
        );
        this.addRenderableWidget(anchorButton);
        Button affectTiles = new GuiIconActionable(
            buttonStartX + 2 * (buttonSize + buttonGap), y - 75, "affecttiles", Component.translatable("building_gadgets.abracadabra.screen.affecttiles"), true, send -> {
                if (send) {
                    ClientPacketDistributor.sendToServer(new ToggleSettingPayload(GadgetNBT.ToggleableSettings.AFFECT_TILES.getName()));
                }

                return GadgetNBT.getSetting(this.destructionGadget, GadgetNBT.ToggleableSettings.AFFECT_TILES.getName());
            }
        );
        this.addRenderableWidget(affectTiles);
        Button rayTrace = new GuiIconActionable(
            buttonStartX + 3 * (buttonSize + buttonGap),
            y - 75,
            "raytrace_fluid",
            Component.translatable("building_gadgets.abracadabra.radialmenu.raytracefluids"),
            true,
            send -> {
                if (send) {
                    ClientPacketDistributor.sendToServer(new ToggleSettingPayload(GadgetNBT.ToggleableSettings.RAYTRACE_FLUID.getName()));
                }

                return GadgetNBT.getSetting(this.destructionGadget, GadgetNBT.ToggleableSettings.RAYTRACE_FLUID.getName());
            }
        );
        this.addRenderableWidget(rayTrace);
        this.renderTypeButton = new GuiIconActionable(
            buttonStartX + 4 * (buttonSize + buttonGap), y - 75, "raytrace_fluid", Component.translatable(this.renderType.getLang()), false, send -> {
                if (send) {
                    this.renderType = this.renderType.next();
                    this.renderTypeButton.setMessage(Component.translatable(this.renderType.getLang()));
                    ClientPacketDistributor.sendToServer(new RenderChangePayload(this.renderType.getPosition()));
                }

                return false;
            }
        );
        this.addRenderableWidget(this.renderTypeButton);
        this.sliders.clear();
        this.sliders
            .add(
                this.depth = this.createSlider(
                    x - 35,
                    y - 7,
                    Component.translatable("building_gadgets.abracadabra.screen.depth"),
                    GadgetNBT.getToolValue(this.destructionGadget, GadgetNBT.IntSettings.DEPTH.getName())
                )
            );
        this.sliders
            .add(
                this.right = this.createSlider(
                    x + 75,
                    y - 7,
                    Component.translatable("building_gadgets.abracadabra.screen.right"),
                    GadgetNBT.getToolValue(this.destructionGadget, GadgetNBT.IntSettings.RIGHT.getName())
                )
            );
        this.sliders
            .add(
                this.left = this.createSlider(
                    x - 140 - 5,
                    y - 7,
                    Component.translatable("building_gadgets.abracadabra.screen.left"),
                    GadgetNBT.getToolValue(this.destructionGadget, GadgetNBT.IntSettings.LEFT.getName())
                )
            );
        this.sliders
            .add(
                this.up = this.createSlider(
                    x - 35,
                    y - 35,
                    Component.translatable("building_gadgets.abracadabra.screen.up"),
                    GadgetNBT.getToolValue(this.destructionGadget, GadgetNBT.IntSettings.UP.getName())
                )
            );
        this.sliders
            .add(
                this.down = this.createSlider(
                    x - 35,
                    y + 20,
                    Component.translatable("building_gadgets.abracadabra.screen.down"),
                    GadgetNBT.getToolValue(this.destructionGadget, GadgetNBT.IntSettings.DOWN.getName())
                )
            );
        this.originalDepth = this.depth.getValueInt();
        this.originalLeft = this.left.getValueInt();
        this.originalRight = this.right.getValueInt();
        this.originalUp = this.up.getValueInt();
        this.originalDown = this.down.getValueInt();
        this.updateSizeString();
        this.updateIsValid();
        this.sliders.forEach(gui -> {
            gui.getComponents().forEach(widget -> this.addRenderableWidget(widget));
        });
    }

    public IncrementalSliderWidget createSlider(int x, int y, MutableComponent prefix, int value) {
        return new IncrementalSliderWidget(x, y, 70, 14, 0.0, 16.0, prefix.append(": "), value, this::onSliderUpdate);
    }

    public void onSliderUpdate(IncrementalSliderWidget widget) {
        this.updateSizeString();
        this.updateIsValid();
        this.sendPacket();
    }

    private boolean isWithinBounds() {
        int x = this.left.getValueInt() + this.right.getValueInt();
        int y = this.up.getValueInt() + this.down.getValueInt();
        int z = this.depth.getValueInt();
        int dim = 16;
        return x <= 32 && y <= 32 && z <= 16;
    }

    private String getSizeString() {
        int x = 1 + this.left.getValueInt() + this.right.getValueInt();
        int y = 1 + this.up.getValueInt() + this.down.getValueInt();
        int z = this.depth.getValueInt();
        return String.format("%d x %d x %d", x, y, z);
    }

    private void updateIsValid() {
        this.isValidSize = this.isWithinBounds();
    }

    private void updateSizeString() {
        this.sizeString = this.getSizeString();
    }

    private void sendPacket() {
        if (this.isWithinBounds()) {
            ClientPacketDistributor.sendToServer(
                new DestructionRangesPayload(
                    this.left.getValueInt(), this.right.getValueInt(), this.up.getValueInt(), this.down.getValueInt(), this.depth.getValueInt()
                )
            );
        }
    }

    @Override
    public void extractRenderState(@Nonnull GuiGraphicsExtractor guiGraphics) {
        super.extractRenderState(guiGraphics);
        guiGraphics.centeredText(this.font, this.sizeString, this.width / 2, this.height / 2 + 40, this.isValidSize ? -16711936 : -57344);
        if (!this.isValidSize) {
            guiGraphics.centeredText(
                this.font, Component.translatable("building_gadgets.abracadabra.screen.destructiontoolarge"), this.width / 2, this.height / 2 + 50, -57344
            );
        }
    }

    @Override
    public void tick() {
        if (this.keyDown && !KeyBindings.isMenuKeyHeld()) {
            this.onClose();
        }

        super.tick();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.keyDown) {
            return super.keyPressed(event);
        }

        Key mouseKey = Type.KEYBOARD.getOrCreate(event.key());
        if (event.key() != InputConstants.KEY_ESCAPE && !this.minecraft.options.keyInventory.isActiveAndMatches(mouseKey)) {
            return super.keyPressed(event);
        }

        this.onClose();
        return true;
    }
}
