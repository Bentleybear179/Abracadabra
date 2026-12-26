package net.bentleybear.abracadabra.buildinggadgets.client.screen;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.api.gadgets.GadgetModes;
import net.bentleybear.abracadabra.buildinggadgets.client.KeyBindings;
import net.bentleybear.abracadabra.buildinggadgets.client.OurSounds;
import net.bentleybear.abracadabra.buildinggadgets.client.renderer.OurRenderTypes;
import net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets.GuiIconActionable;
import net.bentleybear.abracadabra.buildinggadgets.client.screen.widgets.IncrementalSliderWidget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetBuilding;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCopyPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCutPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetExchanger;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.AnchorPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.CutPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.ModeSwitchPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RangeChangePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RenderChangePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.RotatePayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.ToggleSettingPayload;
import net.bentleybear.abracadabra.buildinggadgets.common.network.data.UndoPayload;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.BaseMode;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableSortedSet;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

public class ModeRadialMenu extends Screen {
    private static final ImmutableList<Identifier> signsCopyPaste = ImmutableList.of(
        Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/building_gadgets/mode/copy.png"),
        Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/building_gadgets/mode/paste.png")
    );
    private final List<Button> conditionalButtons = new ArrayList<>();
    private int timeIn = 0;
    private int slotSelected = -1;
    private int segments;
    private ArrayList<BaseMode> arrayOfModes = new ArrayList<>();
    private boolean cutForSure = false;
    private BaseMode mode;
    private Button renderTypeButton;
    private GadgetNBT.RenderTypes renderType;

    public ModeRadialMenu(ItemStack stack) {
        super(Component.literal(""));
        if (stack.getItem() instanceof BaseGadget) {
            this.setSocketable(stack);
        }

        this.mode = GadgetNBT.getMode(stack);
    }

    private static float mouseAngle(int x, int y, int mx, int my) {
        ModeRadialMenu.Vector2f baseVec = new ModeRadialMenu.Vector2f(1.0F, 0.0F);
        ModeRadialMenu.Vector2f mouseVec = new ModeRadialMenu.Vector2f(mx - x, my - y);
        float ang = (float)(Math.acos(baseVec.dot(mouseVec) / (baseVec.length() * mouseVec.length())) * (180.0 / Math.PI));
        return my < y ? 360.0F - ang : ang;
    }

    public void setSocketable(ItemStack stack) {
        if (stack.getItem() instanceof BaseGadget actualGadget) {
            this.segments = GadgetModes.INSTANCE.getModesForGadget(actualGadget.gadgetTarget()).size();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
    }

    @Override
    public void init() {
        ItemStack tool = this.getGadget();
        this.renderType = GadgetNBT.getRenderType(tool);
        if (tool.getItem() instanceof BaseGadget actualGadget) {
            ImmutableSortedSet<BaseMode> modesForGadget = GadgetModes.INSTANCE.getModesForGadget(actualGadget.gadgetTarget());
            this.arrayOfModes = new ArrayList<>(modesForGadget);
            this.conditionalButtons.clear();
            ModeRadialMenu.PositionedIconActionable var8 = new ModeRadialMenu.PositionedIconActionable(
                Component.translatable("building_gadgets.abracadabra.radialmenu.raytracefluids"), "raytrace_fluid", ModeRadialMenu.ScreenPosition.RIGHT, send -> {
                    if (send) {
                        ClientPacketDistributor.sendToServer(new ToggleSettingPayload(GadgetNBT.ToggleableSettings.RAYTRACE_FLUID.getName()));
                    }

                    return GadgetNBT.getSetting(tool, GadgetNBT.ToggleableSettings.RAYTRACE_FLUID.getName());
                }
            );
            this.addRenderableWidget(var8);
            if (tool.getItem() instanceof GadgetBuilding) {
                Button placeOnTop = new ModeRadialMenu.PositionedIconActionable(
                    Component.translatable("building_gadgets.abracadabra.screen.placeatop"), "building_place_atop", ModeRadialMenu.ScreenPosition.RIGHT, true, send -> {
                        if (send) {
                            ClientPacketDistributor.sendToServer(new ToggleSettingPayload(GadgetNBT.ToggleableSettings.PLACE_ON_TOP.getName()));
                        }

                        return GadgetNBT.getSetting(tool, GadgetNBT.ToggleableSettings.PLACE_ON_TOP.getName());
                    }
                );
                this.addRenderableWidget(placeOnTop);
            }

            if (tool.getItem() instanceof GadgetBuilding || tool.getItem() instanceof GadgetExchanger) {
                int widthSlider = 82;
                IncrementalSliderWidget sliderRange = new IncrementalSliderWidget(
                    this.width / 2 - widthSlider / 2,
                    this.height / 2 + 72,
                    widthSlider,
                    14,
                    1.0,
                    15.0,
                    Component.translatable("building_gadgets.abracadabra.gui.range").append(": "),
                    GadgetNBT.getToolRange(tool),
                    slider -> this.sendRangeUpdate(slider.getValueInt())
                );
                sliderRange.getComponents().forEach(x$0 -> this.addRenderableWidget(x$0));
            }

            if (tool.getItem() instanceof GadgetExchanger) {
                Button affectTiles = new ModeRadialMenu.PositionedIconActionable(
                    Component.translatable("building_gadgets.abracadabra.screen.affecttiles"), "affecttiles", ModeRadialMenu.ScreenPosition.RIGHT, true, send -> {
                        if (send) {
                            ClientPacketDistributor.sendToServer(new ToggleSettingPayload(GadgetNBT.ToggleableSettings.AFFECT_TILES.getName()));
                        }

                        return GadgetNBT.getSetting(tool, GadgetNBT.ToggleableSettings.AFFECT_TILES.getName());
                    }
                );
                this.addRenderableWidget(affectTiles);
            }

            if (tool.getItem() instanceof GadgetCutPaste) {
                this.addRenderableWidget(
                    new ModeRadialMenu.PositionedIconActionable(
                        Component.translatable("building_gadgets.abracadabra.radialmenu.cut"), "cut", ModeRadialMenu.ScreenPosition.LEFT, false, send -> {
                            if (send) {
                                if (GadgetNBT.hasCopyUUID(tool) && !this.cutForSure) {
                                    this.getMinecraft().player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.overwritecut"));
                                    this.cutForSure = true;
                                    return false;
                                }

                                ClientPacketDistributor.sendToServer(new CutPayload());
                                int modeIndex = this.arrayOfModes.indexOf(this.mode);
                                modeIndex = modeIndex == 0 ? 1 : 0;
                                ClientPacketDistributor.sendToServer(new ModeSwitchPayload(false, this.arrayOfModes.get(modeIndex).getId()));
                                this.mode = this.arrayOfModes.get(modeIndex);
                            }

                            return false;
                        }
                    )
                );
            }

            if (tool.getItem() instanceof GadgetCopyPaste) {
                Button materialList = new ModeRadialMenu.PositionedIconActionable(
                    Component.translatable("building_gadgets.abracadabra.radialmenu.materiallist"),
                    "copypaste_materiallist",
                    ModeRadialMenu.ScreenPosition.RIGHT,
                    false,
                    send -> {
                        if (send) {
                            BaseMode mode = GadgetNBT.getMode(tool);
                            if (GadgetNBT.hasCopyUUID(tool) && mode.getId().getPath().equals("paste")) {
                                this.getMinecraft().gui.setScreen(new MaterialListGUI(tool));
                            }
                        }

                        return false;
                    }
                );
                this.addRenderableWidget(materialList);
                this.conditionalButtons.add(materialList);
            }

            if (tool.getItem() instanceof GadgetCutPaste || tool.getItem() instanceof GadgetCopyPaste) {
                Button pastereplace = new ModeRadialMenu.PositionedIconActionable(
                    Component.translatable("building_gadgets.abracadabra.screen.paste_replace"), "paste_replace", ModeRadialMenu.ScreenPosition.RIGHT, true, send -> {
                        if (send) {
                            ClientPacketDistributor.sendToServer(new ToggleSettingPayload(GadgetNBT.ToggleableSettings.PASTE_REPLACE.getName()));
                        }

                        return GadgetNBT.getPasteReplace(tool);
                    }
                );
                this.addRenderableWidget(pastereplace);
                this.addRenderableWidget(
                    new ModeRadialMenu.PositionedIconActionable(
                        Component.translatable("building_gadgets.abracadabra.radialmenu.copypastemenu"),
                        "copypaste_opengui",
                        ModeRadialMenu.ScreenPosition.RIGHT,
                        false,
                        send -> {
                            if (!send) {
                                return false;
                            }

                            assert this.getMinecraft().player != null;
                            this.getMinecraft().player.closeContainer();
                            if (this.mode.getId().getPath().equals("paste")) {
                                this.getMinecraft().gui.setScreen(new PasteGUI(tool));
                            } else {
                                this.getMinecraft().gui.setScreen(new CopyGUI(tool));
                            }

                            return true;
                        }
                    )
                );
                this.addRenderableWidget(
                    new ModeRadialMenu.PositionedIconActionable(
                        Component.translatable("building_gadgets.abracadabra.radialmenu.rotate"), "rotate", ModeRadialMenu.ScreenPosition.LEFT, false, send -> {
                            if (send) {
                                ClientPacketDistributor.sendToServer(new RotatePayload());
                            }

                            return false;
                        }
                    )
                );
            }

            if (!(tool.getItem() instanceof GadgetCutPaste)) {
                Button undo_button = new ModeRadialMenu.PositionedIconActionable(
                    Component.translatable("building_gadgets.abracadabra.radialmenu.undo"), "undo", ModeRadialMenu.ScreenPosition.LEFT, false, send -> {
                        if (send) {
                            ClientPacketDistributor.sendToServer(new UndoPayload());
                        }

                        return false;
                    }
                );
                this.addRenderableWidget(undo_button);
                Button bind_button = new ModeRadialMenu.PositionedIconActionable(
                    Component.translatable("building_gadgets.abracadabra.radialmenu.bind"), "building_place_atop", ModeRadialMenu.ScreenPosition.LEFT, true, send -> {
                        if (send) {
                            ClientPacketDistributor.sendToServer(new ToggleSettingPayload(GadgetNBT.ToggleableSettings.BIND.getName()));
                        }

                        return GadgetNBT.getSetting(tool, GadgetNBT.ToggleableSettings.BIND.getName());
                    }
                );
                this.addRenderableWidget(bind_button);
            }

            Button fuzzy_button = new ModeRadialMenu.PositionedIconActionable(
                Component.translatable("building_gadgets.abracadabra.radialmenu.fuzzy"), "fuzzy", ModeRadialMenu.ScreenPosition.RIGHT, send -> {
                    if (send) {
                        ClientPacketDistributor.sendToServer(new ToggleSettingPayload(GadgetNBT.ToggleableSettings.FUZZY.getName()));
                    }

                    return GadgetNBT.getSetting(this.getGadget(), GadgetNBT.ToggleableSettings.FUZZY.getName());
                }
            );
            this.addRenderableWidget(fuzzy_button);
            this.conditionalButtons.add(fuzzy_button);
            Button connected_button = new ModeRadialMenu.PositionedIconActionable(
                Component.translatable("building_gadgets.abracadabra.radialmenu.connected_area"), "connected_area", ModeRadialMenu.ScreenPosition.RIGHT, send -> {
                    if (send) {
                        ClientPacketDistributor.sendToServer(new ToggleSettingPayload(GadgetNBT.ToggleableSettings.CONNECTED_AREA.getName()));
                    }

                    return GadgetNBT.getSetting(this.getGadget(), GadgetNBT.ToggleableSettings.CONNECTED_AREA.getName());
                }
            );
            this.addRenderableWidget(connected_button);
            this.conditionalButtons.add(connected_button);
            this.addRenderableWidget(
                new ModeRadialMenu.PositionedIconActionable(
                    Component.translatable("building_gadgets.abracadabra.radialmenu.anchor"), "anchor", ModeRadialMenu.ScreenPosition.LEFT, send -> {
                        if (send) {
                            ClientPacketDistributor.sendToServer(new AnchorPayload());
                        }

                        return !GadgetNBT.getAnchorPos(tool).equals(GadgetNBT.nullPos);
                    }
                )
            );
            this.renderTypeButton = new ModeRadialMenu.PositionedIconActionable(
                Component.translatable(this.renderType.getLang()), "raytrace_fluid", ModeRadialMenu.ScreenPosition.LEFT, false, send -> {
                    if (send) {
                        this.renderType = this.renderType.next();
                        this.renderTypeButton.setMessage(Component.translatable(this.renderType.getLang()));
                        ClientPacketDistributor.sendToServer(new RenderChangePayload(this.renderType.getPosition()));
                    }

                    return false;
                }
            );
            this.addRenderableWidget(this.renderTypeButton);
            this.updateButtons();
        }
    }

    private void updateButtons() {
        int buttonSize = 24;
        int paddingBetweenButtonsY = 10;
        int step = buttonSize + paddingBetweenButtonsY;
        int countLeft = 0;
        int countRight = 0;

        for (GuiEventListener widget : this.children()) {
            if (widget instanceof ModeRadialMenu.PositionedIconActionable button && button.isVisible()) {
                if (button.position == ModeRadialMenu.ScreenPosition.LEFT) {
                    countLeft++;
                } else if (button.position == ModeRadialMenu.ScreenPosition.RIGHT) {
                    countRight++;
                }
            }
        }

        int centerY = this.height / 2;
        int totalLeftHeight = countLeft * buttonSize + (countLeft - 1) * paddingBetweenButtonsY;
        int totalRightHeight = countRight * buttonSize + (countRight - 1) * paddingBetweenButtonsY;
        int yPosLeft = centerY - totalLeftHeight / 2;
        int yPosRight = centerY - totalRightHeight / 2;

        for (GuiEventListener widget : this.children()) {
            if (widget instanceof ModeRadialMenu.PositionedIconActionable button && button.isVisible()) {
                if (button.position == ModeRadialMenu.ScreenPosition.RIGHT) {
                    int xPos = this.width / 2 + 70;
                    button.setWidth(buttonSize);
                    button.setHeight(buttonSize);
                    button.setX(xPos);
                    button.setY(yPosRight);
                    yPosRight += step;
                } else if (button.position == ModeRadialMenu.ScreenPosition.LEFT) {
                    int xPos = this.width / 2 - 70 - buttonSize;
                    button.setWidth(buttonSize);
                    button.setHeight(buttonSize);
                    button.setX(xPos);
                    button.setY(yPosLeft);
                    yPosLeft += step;
                }
            }
        }
    }

    private ItemStack getGadget() {
        assert this.getMinecraft().player != null;
        return BaseGadget.getGadget(this.getMinecraft().player);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
        int mx = guiGraphics.mouseX();
        int my = guiGraphics.mouseY();
        float partialTicks = guiGraphics.partialTicks();
        Matrix3x2fStack matrices = guiGraphics.pose();
        float speedOfButtonGrowth = 7.0F;
        float fract = Math.min(speedOfButtonGrowth, this.timeIn + partialTicks) / speedOfButtonGrowth;
        int x = this.width / 2;
        int y = this.height / 2;
        int radiusMin = 26;
        int radiusMax = 60;
        double dist = new Vec3(x, y, 0.0).distanceTo(new Vec3(mx, my, 0.0));
        boolean inRange = this.segments != 0 && dist > radiusMin && dist < radiusMax;
        matrices.pushMatrix();
        matrices.translate((1.0F - fract) * x, (1.0F - fract) * y);
        matrices.scale(fract, fract);
        super.extractRenderState(guiGraphics);
        matrices.popMatrix();
        if (this.segments != 0) {
            float angle = mouseAngle(x, y, mx, my);
            float totalDeg = 0.0F;
            float degPer = 360.0F / this.segments;
            List<ModeRadialMenu.NameDisplayData> nameData = new ArrayList<>();
            ItemStack tool = this.getGadget();
            if (!tool.isEmpty()) {
                this.slotSelected = -1;
                int modeIndex = this.arrayOfModes.indexOf(this.mode);
                boolean shouldCenter = (this.segments + 2) % 4 == 0;
                int indexBottom = this.segments / 4;
                int indexTop = indexBottom + this.segments / 2;
                Matrix3x2f sliceMatrix = new Matrix3x2f(matrices);
                ScreenRectangle scissorArea = guiGraphics.peekScissorStack();

                for (int seg = 0; seg < this.segments; seg++) {
                    boolean mouseInSector = this.isCursorInSlice(angle, totalDeg, degPer, inRange);
                    float delayBetweenSegments = 1.0F;
                    float speedOfSegmentGrowth = 10.0F;
                    float radius = Math.max(
                        0.0F, Math.min((this.timeIn + partialTicks - seg * delayBetweenSegments / this.segments) * speedOfSegmentGrowth, radiusMax)
                    );
                    float gs = 0.25F;
                    if (seg % 2 == 0) {
                        gs += 0.1F;
                    }

                    float r = gs;
                    float g = gs + (seg == modeIndex ? 1.0F : 0.0F);
                    float b = gs;
                    float a = 0.4F;
                    if (mouseInSector) {
                        this.slotSelected = seg;
                        b = 1.0F;
                        g = 1.0F;
                        r = 1.0F;
                    }

                    float midRad = (float)((degPer / 2.0F + totalDeg) / 180.0F * Math.PI);
                    int xp = (int)(x + Math.cos(midRad) * radius);
                    int yp = (int)(y + Math.sin(midRad) * radius);
                    nameData.add(new ModeRadialMenu.NameDisplayData(xp, yp, mouseInSector, shouldCenter && (seg == indexBottom || seg == indexTop)));
                    int color = ARGB.color((int)(a * 255.0F), (int)(r * 255.0F), (int)(g * 255.0F), (int)(b * 255.0F));
                    guiGraphics.submitGuiElementRenderState(
                        new ModeRadialMenu.PieSliceRenderState(GuiPipeline.DEFAULT, sliceMatrix, x, y, totalDeg, degPer, radius, color, scissorArea)
                    );
                    totalDeg += degPer;
                }

                for (int i = 0; i < nameData.size(); i++) {
                    matrices.pushMatrix();
                    ModeRadialMenu.NameDisplayData data = nameData.get(i);
                    int xp = data.getX();
                    int yp = data.getY();
                    String name = Component.translatable(this.arrayOfModes.get(i).i18n()).getString();
                    int xsp = xp - 4;
                    int ysp = yp;
                    int width = this.font.width(name);
                    if (xsp < x) {
                        xsp -= width - 8;
                    }

                    if (ysp < y) {
                        ysp -= 9;
                    }

                    Color color = i == modeIndex ? Color.GREEN : Color.WHITE;
                    if (data.isSelected()) {
                        guiGraphics.text(this.font, name, xsp + (data.isCentralized() ? width / 2 - 4 : 0), ysp, color.getRGB(), true);
                    }

                    double mod = 0.7;
                    int xdp = (int)((xp - x) * mod + x);
                    int ydp = (int)((yp - y) * mod + y);
                    int tint = ARGB.color(color.getRed(), color.getGreen(), color.getBlue());
                    guiGraphics.blit(GuiPipeline.TEXTURED, this.arrayOfModes.get(i).icon(), xdp - 8, ydp - 8, 0.0F, 0.0F, 16, 16, 16, 16, tint);
                    matrices.popMatrix();
                }

                float s = 1.8F * fract;
                matrices.pushMatrix();
                matrices.scale(s, s);
                matrices.translate(x / s - (tool.getItem() instanceof GadgetCopyPaste ? 8.0F : 8.5F), y / s - 8.0F);
                guiGraphics.item(tool, 0, 0);
                matrices.popMatrix();
            }
        }
    }

    private boolean isCursorInSlice(float angle, float totalDeg, float degPer, boolean inRange) {
        return inRange && angle > totalDeg && angle < totalDeg + degPer;
    }

    private void changeMode() {
        if (this.slotSelected >= 0) {
            assert this.getMinecraft().player != null;
            ClientPacketDistributor.sendToServer(new ModeSwitchPayload(false, this.arrayOfModes.get(this.slotSelected).getId()));
            this.mode = this.arrayOfModes.get(this.slotSelected);
            OurSounds.playSound(Registration.BEEP.get());
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.changeMode();
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void tick() {
        if (!KeyBindings.isMenuKeyHeld()) {
            this.onClose();
            this.changeMode();
        }

        for (KeyMapping k : ImmutableSet.of(
            this.getMinecraft().options.keyUp,
            this.getMinecraft().options.keyLeft,
            this.getMinecraft().options.keyDown,
            this.getMinecraft().options.keyRight,
            this.getMinecraft().options.keyShift,
            this.getMinecraft().options.keySprint,
            this.getMinecraft().options.keyJump
        )) {
            KeyMapping.set(k.getKey(), k.isDown());
        }

        this.timeIn++;
        ItemStack tool = this.getGadget();
        boolean showButton = true;
        boolean changed = false;

        for (Button button : this.conditionalButtons) {
            if (!button.getMessage().equals(Component.translatable("building_gadgets.abracadabra.radialmenu.fuzzy"))
                && !button.getMessage().equals(Component.translatable("building_gadgets.abracadabra.radialmenu.connected_area"))) {
                if (button.getMessage().equals(Component.translatable("building_gadgets.abracadabra.radialmenu.materiallist"))) {
                    showButton = this.mode.getId().getPath().equals("paste");
                }
            } else if (tool.getItem() instanceof GadgetBuilding) {
                showButton = this.mode.getId().getPath().equals("surface");
            } else {
                showButton = tool.getItem() instanceof GadgetExchanger;
            }

            if (button.isVisible() != showButton) {
                button.setVisible(showButton);
                changed = true;
            }
        }

        if (changed) {
            this.updateButtons();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void sendRangeUpdate(int valueNew) {
        if (valueNew != GadgetNBT.getToolRange(this.getGadget())) {
            ClientPacketDistributor.sendToServer(new RangeChangePayload(valueNew));
        }
    }

    private static final class NameDisplayData {
        private final int x;
        private final int y;
        private final boolean selected;
        private final boolean centralize;

        private NameDisplayData(int x, int y, boolean selected, boolean centralize) {
            this.x = x;
            this.y = y;
            this.selected = selected;
            this.centralize = centralize;
        }

        private int getX() {
            return this.x;
        }

        private int getY() {
            return this.y;
        }

        private boolean isSelected() {
            return this.selected;
        }

        private boolean isCentralized() {
            return this.centralize;
        }
    }

    private record PieSliceRenderState(
        GuiPipeline pipeline,
        Matrix3x2f pose,
        int cx,
        int cy,
        float startDeg,
        float spanDeg,
        float outerRadius,
        int color,
        @Nullable ScreenRectangle scissorArea
    ) implements GuiElementRenderState {
        private static final float INNER_RATIO = 0.43478262F;

        @Override
        public void buildVertices(VertexConsumer buffer) {
            if (!(this.outerRadius <= 0.0F) && !(this.spanDeg <= 0.0F)) {
                float innerRadius = this.outerRadius * 0.43478262F;

                for (float i = this.spanDeg; i >= 1.0F; i--) {
                    this.vertex(buffer, i, innerRadius);
                    this.vertex(buffer, i, this.outerRadius);
                    this.vertex(buffer, i - 1.0F, this.outerRadius);
                    this.vertex(buffer, i - 1.0F, innerRadius);
                }
            }
        }

        private void vertex(VertexConsumer buffer, float degrees, float radius) {
            float rad = (degrees + this.startDeg) * (float) Math.PI / 180.0F;
            buffer.addVertexWith2DPose(this.pose, this.cx + (float)Math.cos(rad) * radius, this.cy + (float)Math.sin(rad) * radius).setColor(this.color);
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public @Nullable ScreenRectangle bounds() {
            int r = (int)Math.ceil(this.outerRadius) + 1;
            ScreenRectangle rect = new ScreenRectangle(this.cx - r, this.cy - r, r * 2, r * 2).transformMaxBounds(this.pose);
            return this.scissorArea != null ? this.scissorArea.intersection(rect) : rect;
        }
    }

    private static class PositionedIconActionable extends GuiIconActionable {
        private ModeRadialMenu.ScreenPosition position;

        PositionedIconActionable(Component message, String icon, ModeRadialMenu.ScreenPosition position, boolean isSelectable, Predicate<Boolean> action) {
            super(0, 0, icon, message, isSelectable, action);
            this.position = position;
        }

        PositionedIconActionable(Component message, String icon, ModeRadialMenu.ScreenPosition position, Predicate<Boolean> action) {
            this(message, icon, position, true, action);
        }
    }

    public enum ScreenPosition {
        RIGHT,
        LEFT,
        BOTTOM,
        TOP;
    }

    private static class Vector2f {
        public float x;
        public float y;

        public Vector2f(float x, float y) {
            this.x = x;
            this.y = y;
        }

        public final float dot(ModeRadialMenu.Vector2f v1) {
            return this.x * v1.x + this.y * v1.y;
        }

        public final float length() {
            return (float)Math.sqrt(this.x * this.x + this.y * this.y);
        }
    }
}
