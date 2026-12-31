package net.bentleybear.abracadabra.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.util.Util;
import net.minecraft.core.Holder;
import net.bentleybear.abracadabra.machine.ForgingRecipe;
import net.bentleybear.abracadabra.machine.Foundry;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.machine.MachineBlockEntity;
import net.bentleybear.abracadabra.machine.MachineMenu;
import net.bentleybear.abracadabra.machine.MachineSetting;
import net.bentleybear.abracadabra.machine.MachineType;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.ModList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import net.neoforged.neoforge.fluids.FluidStack;

import org.jspecify.annotations.Nullable;

/** The screen of any machine, laid out like the machine's screen in Just Dire Things. */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {

    private static final Identifier PANEL = Identifier.fromNamespaceAndPath(Abracadabra.MODID, "machine/background");
    /** An empty slot, then slots with a pickaxe, a block, a hand and a lightning bolt; below them a flame, out and burning. */
    private static final boolean JEI = ModList.get().isLoaded("jei");
    private static final Identifier SLOT = texture("justslot");
    private static final Identifier POWER_BAR = texture("powerbar");
    private static final Identifier FLUID_BAR = texture("fluidbar");
    private static final Identifier EXPERIENCE_BAR = Identifier.withDefaultNamespace("hud/experience_bar_background");
    private static final Identifier EXPERIENCE_PROGRESS = Identifier.withDefaultNamespace("hud/experience_bar_progress");
    static final int TEXT = 0xFF404040;
    private static final int OFF_TINT = 0xFF545454;
    private static final int BAR_WIDTH = 18;
    private static final int BAR_HEIGHT = 72;

    private final MachineType type;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176 + menu.type.extraWidth(), MachineMenu.INVENTORY_Y + MachineMenu.INVENTORY_HEIGHT);
        type = menu.type;
    }

    /** Opens the Foundry's recipes. JEI sets it, and without JEI it is null. */
    public static @Nullable Runnable foundryRecipes;

    /** JEI opens its recipes when these arrows are clicked. */
    static void recipeHint(List<Component> lines) {
        recipeHint(lines, "screen.abracadabra.show_recipes");
    }

    private static void recipeHint(List<Component> lines, String text) {
        if (JEI) lines.add(Component.translatable(text).withStyle(ChatFormatting.DARK_AQUA));
    }

    /** The Forger's arrow, which shows the recipes when clicked, from the screen's corner. */
    public Rect2i recipesArea() {
        return new Rect2i(menu.left() + ARROW_X, MachineMenu.PANEL_Y + ARROW_Y, 24, 16);
    }

    static Identifier texture(String icon) {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/machine/" + icon.replace('-', '_') + ".png");
    }

    // --------------------------------------------------
    // LAYOUT: x from the left of the inventory's panel, y from the top of the machine's panel
    // --------------------------------------------------

    private record Spot(int x, int y) {}

    private int screenX(int x) {
        return leftPos + menu.left() + x;
    }

    private int screenY(int y) {
        return topPos + MachineMenu.PANEL_Y + y;
    }

    private Spot spot(MachineSetting setting) {
        boolean wide = type.isAdvanced();
        boolean sensor = type == MachineType.SIMPLE_SENSOR || type == MachineType.ADVANCED_SENSOR;
        // A dropper has no radius, so its offsets take that row.
        int offsetY = type == MachineType.ADVANCED_DROPPER ? 12 : 27;
        return switch (setting) {
            case REDSTONE -> switch (type) {
                case FORGER -> new Spot(152, 62);
                case FOUNDRY -> new Spot(119, 72);
                case SIMPLE_BLOCK_BREAKER, SIMPLE_BLOCK_PLACER, SIMPLE_CLICKER, SIMPLE_DROPPER -> new Spot(104, 38);
                case SIMPLE_SWAPPER -> new Spot(124, 38);
                default -> new Spot(134, 62);
            };
            case SPEED -> new Spot(144, 40);
            case RADIUS_X -> new Spot(25, 12);
            case RADIUS_Y -> new Spot(75, 12);
            case RADIUS_Z -> new Spot(125, 12);
            case OFFSET_X -> new Spot(25, offsetY);
            case OFFSET_Y -> new Spot(75, offsetY);
            case OFFSET_Z -> new Spot(125, offsetY);
            case SHOW_AREA -> new Spot(152, 62);
            case SHOW_RECIPES -> new Spot(128, 61);
            case FILTER_MODE -> type == MachineType.SIMPLE_SENSOR ? new Spot(38, 38) : new Spot(8, 62);
            case MATCH_COMPONENTS -> !sensor ? new Spot(26, 62) : wide ? new Spot(62, 62) : new Spot(38, 56);
            case DIRECTION -> wide ? new Spot(116, 62) : new Spot(122, 38);
            case CLICK_TYPE -> wide ? new Spot(44, 44) : new Spot(38, 38);
            case CLICK_TARGET -> wide ? new Spot(44, 62) : new Spot(56, 38);
            case SNEAK -> wide ? new Spot(26, 44) : new Spot(20, 38);
            case DROP_COUNT -> wide ? new Spot(20, 41) : new Spot(50, 41);
            case SWAP_BLOCKS -> wide ? new Spot(8, 44) : new Spot(88, 38);
            case SWAP_ENTITIES -> wide ? new Spot(26, 44) : new Spot(106, 38);
            case SENSE_TARGET -> wide ? new Spot(26, 62) : new Spot(56, 38);
            case STRONG_SIGNAL -> wide ? new Spot(44, 62) : new Spot(20, 38);
            case COMPARE -> wide ? new Spot(104, 62) : new Spot(101, 38);
            case SENSE_AMOUNT -> wide ? new Spot(122, 64) : new Spot(118, 40);
            case PICKUP_DELAY -> new Spot(116, 62);
            case STORE_XP -> new Spot(103, 62);
            case TAKE_XP -> new Spot(55, 62);
            case TARGET_LEVEL -> new Spot(29, 64);
            case OWNER_ONLY -> new Spot(11, 62);
            case COLLECT_ORBS -> new Spot(103, 42);
            case SIDE_UP -> new Spot(80, 22);
            case SIDE_NORTH -> new Spot(80, 40);
            case SIDE_WEST -> new Spot(62, 40);
            case SIDE_EAST -> new Spot(98, 40);
            case SIDE_DOWN -> new Spot(80, 58);
            case SIDE_SOUTH -> new Spot(62, 58);
        };
    }

    /** Where the light is that tells whether the machine is linked, sending a signal and so on. */
    private @Nullable Spot light() {
        return switch (type) {
            case SIMPLE_SWAPPER -> new Spot(70, 38);
            case ADVANCED_SWAPPER -> new Spot(126, 38);
            case SIMPLE_SENSOR -> new Spot(80, 20);
            case ADVANCED_SENSOR, ITEM_COLLECTOR -> new Spot(80, 62);
            case PLAYER_ACCESSOR -> new Spot(134, 40);
            default -> null;
        };
    }

    private int powerBarX() {
        return leftPos + 5;
    }

    private int fluidBarX() {
        return leftPos + menu.fluidBarX();
    }

    // --------------------------------------------------
    // BUTTONS
    // --------------------------------------------------

    private static boolean isAreaNumber(MachineSetting setting) {
        return setting.name().startsWith("RADIUS_") || setting.name().startsWith("OFFSET_");
    }

    @Override
    protected void init() {
        super.init();
        if (type.hasMolten()) {
            addRenderableWidget(new ClearButton(fluidBarX(), screenY(79), false));
            addRenderableWidget(new ClearButton(leftPos + menu.moltenBarX(), screenY(79), true));
        }
        recipeButtons.clear();
        if (type == MachineType.FORGER && ForgerRecipes.all.size() > 1) {
            recipeButtons.add(addRenderableWidget(new RecipeButton(screenX(76), screenY(62), -1)));
            recipeButtons.add(addRenderableWidget(new RecipeButton(screenX(94), screenY(62), 1)));
        }
        for (int i = 0; i < type.settings.size(); i++) {
            MachineSetting setting = type.settings.get(i);
            Spot spot = spot(setting);
            int x = screenX(spot.x);
            int y = screenY(spot.y);
            if (isAreaNumber(setting)) {
                addRenderableWidget(new StepButton(i, x, y, true));
                addRenderableWidget(new StepButton(i, x + 30, y, false));
            } else if (!setting.isAction() && setting.icon(setting.defaultValue) == null) {
                addRenderableWidget(new NumberButton(i, x, y));
            } else if (setting == MachineSetting.SHOW_RECIPES) {
                addRenderableWidget(new BookButton(i, x, y));
            } else {
                addRenderableWidget(new IconButton(i, x, y));
            }
        }
    }

    // --------------------------------------------------
    // FORGER: the arrow, and its recipes shown as faint items in the empty slots
    // --------------------------------------------------

    private static final Identifier ARROW = Identifier.withDefaultNamespace("textures/gui/container/furnace.png");
    private static final Identifier ARROW_PROGRESS = Identifier.withDefaultNamespace("container/furnace/burn_progress");
    private static final int ARROW_X = 124;
    private static final int ARROW_Y = 39;

    private int shownRecipe;
    private final List<RecipeButton> recipeButtons = new ArrayList<>();

    /** Null while the recipe book is closed. */
    private @Nullable ForgingRecipe shownRecipe() {
        if (menu.setting(type.settings.indexOf(MachineSetting.SHOW_RECIPES)) == 0) return null;
        var all = ForgerRecipes.all;
        return all.isEmpty() ? null : all.get(Math.floorMod(shownRecipe, all.size())).value();
    }

    private static final Identifier CROSS = Identifier.withDefaultNamespace("container/beacon/cancel");
    private static final Identifier BOOK = Identifier.withDefaultNamespace("recipe_book/button");
    private static final Identifier BOOK_HOVERED = Identifier.withDefaultNamespace("recipe_book/button_highlighted");

    /** Throws away what is in the tank above it. */
    private class ClearButton extends AbstractButton {
        private final boolean molten;

        ClearButton(int x, int y, boolean molten) {
            super(x, y, 18, 18, Component.translatable("screen.abracadabra.machine_clear"));
            this.molten = molten;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MachineMenu.clearTankId(molten));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            boolean empty = (molten ? menu.moltenAmount() : menu.fluidAmount()) == 0;
            // Faint while there is nothing to clear.
            graphics.blitSprite(GuiPipeline.TEXTURED, CROSS, getX(), getY(), width, height, empty ? 0x50FFFFFF : -1);
            // Only the metal at the bottom goes, so say which.
            if (isHovered()) tooltip(graphics, !empty && molten && type == MachineType.FOUNDRY
                    ? Component.translatable("screen.abracadabra.foundry.clear", new FluidStack(menu.molten(), 1).getHoverName()) : getMessage());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** Shows the next recipe, or the one before. */
    private class RecipeButton extends AbstractButton {
        private final int step;

        RecipeButton(int x, int y, int step) {
            super(x, y, 16, 16, Component.translatable("screen.abracadabra.forger." + (step > 0 ? "next" : "previous")));
            this.step = step;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            shownRecipe += step;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            graphics.blit(GuiPipeline.TEXTURED, texture(step > 0 ? "greaterthan" : "lessthan"), getX(), getY(), 0, 0, width, height, width, height, -1);
            if (isHovered()) tooltip(graphics, getMessage());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** What the shown recipe still needs, by slot: its ingredients that aren't there yet go in the empty slots. */
    private ItemStack[] ghosts() {
        ItemStack[] ghosts = new ItemStack[type.slots];
        ForgingRecipe recipe = shownRecipe();
        if (recipe == null) return ghosts;
        int output = type.outputSlot();
        for (SizedIngredient ingredient : recipe.ingredients()) {
            int free = -1;
            boolean there = false;
            for (int i = output - 1; i >= 0; i--) {
                ItemStack stack = menu.slots.get(i).getItem();
                there |= !stack.isEmpty() && ingredient.ingredient().test(stack);
                if (stack.isEmpty() && ghosts[i] == null) free = i;
            }
            // A tag shows its items in turn.
            List<Holder<Item>> items = ingredient.ingredient().items().toList();
            if (there || free < 0 || items.isEmpty()) continue;
            ghosts[free] = new ItemStack(items.get((int) (Util.getMillis() / 1000 % items.size())), ingredient.count());
        }
        if (!menu.slots.get(output).hasItem()) ghosts[output] = recipe.result().create();
        return ghosts;
    }

    /** The fluid or molten metal the shown recipe needs. A tag shows its fluids in turn. */
    private FluidStack shownFluid(boolean molten) {
        ForgingRecipe recipe = type == MachineType.FORGER ? shownRecipe() : null;
        SizedFluidIngredient wanted = recipe == null ? null : (molten ? recipe.molten() : recipe.fluid()).orElse(null);
        if (wanted == null) return FluidStack.EMPTY;
        List<Holder<Fluid>> fluids = wanted.ingredient().fluids();
        return fluids.isEmpty() ? FluidStack.EMPTY
                : new FluidStack(fluids.get((int) (Util.getMillis() / 1000 % fluids.size())), wanted.amount());
    }

    private static Component clickHint() {
        return Component.translatable("screen.abracadabra.machine_click_tank").withStyle(ChatFormatting.DARK_AQUA);
    }

    private static Component needs(FluidStack fluid) {
        return Component.translatable("screen.abracadabra.forger.fluid", number(fluid.getAmount()), fluid.getHoverName()).withStyle(ChatFormatting.GRAY);
    }

    /** An item in an empty slot, to show what goes there. */
    private static void faint(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
        graphics.fakeItem(stack, x, y);
        graphics.fill(x, y, x + 16, y + 16, 0x908B8B8B);
    }

    private void arrow(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.blit(GuiPipeline.TEXTURED, ARROW, x, y, 79, 34, 24, 16, 256, 256);
        int width = menu.forgingTime() == 0 ? 0 : Math.min(24, (24 * menu.forgingProgress() + menu.forgingTime() - 1) / menu.forgingTime());
        if (width > 0) graphics.blitSprite(GuiPipeline.TEXTURED, ARROW_PROGRESS, 24, 16, 0, 0, x, y, width, 16);
    }

    /** How far it is, or null if it isn't making anything. */
    private @Nullable Component progress() {
        return menu.forgingTime() == 0 ? null : Component.translatable("screen.abracadabra.forger.progress", 100 * menu.forgingProgress() / menu.forgingTime());
    }

    /** A metal in the Foundry's tank, with where it is from the tank's top. */
    private record TankLayer(FluidStack fluid, int top, int height) {
        boolean isBottom() {
            return top + height == 71;
        }
    }

    /** High enough to click on. */
    private static final int LEAST_LAYER = 5;

    /** From the bottom. */
    private List<TankLayer> tankLayers() {
        List<MachineMenu.Layer> metals = menu.layers();
        int[] heights = new int[metals.size()];
        int total = 0;
        for (int i = 0; i < heights.length; i++) {
            int height = filled(metals.get(i).amount(), MachineBlockEntity.TANK_CAPACITY);
            total += heights[i] = heights.length > 1 ? Math.max(LEAST_LAYER, height) : height;
        }
        // The highest ones make room for the ones that are shown higher than they are.
        for (; total > 70; total--) {
            int highest = 0;
            for (int i = 1; i < heights.length; i++) if (heights[i] > heights[highest]) highest = i;
            heights[highest]--;
        }
        List<TankLayer> layers = new ArrayList<>();
        int top = 71;
        for (int i = 0; i < heights.length; i++) {
            top -= heights[i];
            layers.add(new TankLayer(new FluidStack(metals.get(i).fluid(), metals.get(i).amount()), top, heights[i]));
        }
        return layers;
    }

    private boolean overFoundryTank(double mouseX, double mouseY) {
        double x = mouseX - leftPos - MachineMenu.FOUNDRY_TANK_X;
        double y = mouseY - screenY(5);
        return type == MachineType.FOUNDRY && x >= 0 && x < MachineMenu.FOUNDRY_TANK_WIDTH && y >= 0 && y < BAR_HEIGHT;
    }

    /** The metal at a place on the screen, or null. */
    private @Nullable TankLayer layerAt(double mouseX, double mouseY) {
        if (!overFoundryTank(mouseX, mouseY)) return null;
        double y = mouseY - screenY(5);
        for (TankLayer layer : tankLayers()) if (y >= layer.top && y < layer.top + layer.height) return layer;
        return null;
    }

    private boolean overTank(MouseButtonEvent event, boolean molten) {
        if (type == MachineType.FOUNDRY && molten) return overFoundryTank(event.x(), event.y());
        double x = event.x() - leftPos - (molten ? menu.moltenBarX() : menu.fluidBarX());
        double y = event.y() - screenY(5);
        return type.hasMolten() && x >= 0 && x < BAR_WIDTH && y >= 0 && y < BAR_HEIGHT;
    }

    /** A right-click with a bucket or tank on a tank of the Forger or Foundry empties or fills it. A left-click on a metal in the Foundry's
     * tank pours it next, and a right-click with nothing in hand shows the recipes. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (boolean molten : new boolean[] {false, true}) {
            if (event.button() != InputConstants.MOUSE_BUTTON_RIGHT || menu.getCarried().isEmpty() || !overTank(event, molten)) continue;
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MachineMenu.clickTankId(molten));
            return true;
        }
        TankLayer layer = event.button() == InputConstants.MOUSE_BUTTON_LEFT ? layerAt(event.x(), event.y()) : null;
        if (layer != null && !layer.isBottom()) {
            AbstractButton.playButtonClickSound(minecraft.getSoundManager());
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MachineMenu.toBottomId(layer.fluid.getFluid()));
            return true;
        }
        if (foundryRecipes != null && event.button() == InputConstants.MOUSE_BUTTON_RIGHT && menu.getCarried().isEmpty() && overFoundryTank(event.x(), event.y())) {
            foundryRecipes.run();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Tells in the Foundry which items lava doesn't melt. */
    @EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
    static class SoulLavaTooltip {
        @SubscribeEvent
        static void onTooltip(ItemTooltipEvent event) {
            if (event.getEntity() == null || !(event.getEntity().containerMenu instanceof MachineMenu menu) || menu.type != MachineType.FOUNDRY) return;
            Foundry.Melting melting = Foundry.melting(event.getItemStack());
            if (melting == null || !melting.metal().needsSoulLava()) return;
            event.getToolTip().add(1, Component.translatable("screen.abracadabra.foundry.needs_soul_lava").withStyle(ChatFormatting.AQUA));
        }
    }

    /** The wide tank for what has melted, and the heat of each item behind it. */
    private void foundry(GuiGraphicsExtractor graphics) {
        for (int i = 0; i < type.slots; i++) {
            Slot slot = menu.slots.get(i);
            int height = (16 * menu.heat(i) + 99) / 100;
            if (!slot.hasItem() || height == 0) continue;
            int bottom = topPos + slot.y + 16;
            graphics.fillGradient(leftPos + slot.x, bottom - height, leftPos + slot.x + 16, bottom, 0xFFFFB030, 0xFFD8480C);
        }

        int x = leftPos + MachineMenu.FOUNDRY_TANK_X;
        int y = screenY(5);
        int width = MachineMenu.FOUNDRY_TANK_WIDTH;
        graphics.fill(x, y, x + width, y + BAR_HEIGHT, 0xFFFFFFFF);
        graphics.fill(x, y, x + width - 1, y + BAR_HEIGHT - 1, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + width - 1, y + BAR_HEIGHT - 1, 0xFF8B8B8B);
        List<TankLayer> layers = tankLayers();
        TankLayer hovered = layerAt(graphics.mouseX(), graphics.mouseY());
        for (TankLayer layer : layers) {
            fluid(graphics, layer.fluid, x + 1, y + layer.top + layer.height, width - 2, layer.height);
            if (!layer.isBottom()) {
                graphics.fill(x + 1, y + layer.top + layer.height - 1, x + width - 1, y + layer.top + layer.height, 0x80000000);
                if (hovered != null && hovered.top == layer.top) graphics.fill(x + 1, y + layer.top, x + width - 1, y + layer.top + layer.height, 0x50FFFFFF);
            }
        }
        // A line for each bucket, longer for every other one.
        for (int bucket = 1; bucket < 8; bucket++) {
            int lineY = y + 71 - 70 * bucket / 8;
            int length = bucket % 2 == 0 ? 10 : 6;
            graphics.fill(x + 1, lineY, x + 1 + length, lineY + 1, 0xFF373737);
            graphics.fill(x + width - 1 - length, lineY, x + width - 1, lineY + 1, 0xFF373737);
        }
        if (!hovering(graphics, x, y, width, BAR_HEIGHT)) return;
        List<Component> lines = new ArrayList<>();
        int total = layers.stream().mapToInt(layer -> layer.fluid.getAmount()).sum();
        if (hovered == null) {
            lines.add(Component.translatable("screen.abracadabra.machine_fluid", Component.translatable("screen.abracadabra." + (total == 0 ? "machine_no_molten" : "foundry.total")),
                    number(total), number(MachineBlockEntity.TANK_CAPACITY)));
        } else {
            int amount = hovered.fluid.getAmount();
            lines.add(Component.translatable("screen.abracadabra.foundry.layer", hovered.fluid.getHoverName(), number(amount)));
            Foundry.Metal metal = Foundry.metal(hovered.fluid.getFluid());
            if (metal != null) {
                Component ingot = new ItemStack(metal.items().get(Foundry.Form.INGOT).getFirst()).getHoverName();
                lines.add(Component.translatable("screen.abracadabra.foundry.ingots", number(amount / metal.amount(Foundry.Form.INGOT)), ingot).withStyle(ChatFormatting.GRAY));
            }
            if (layers.size() > 1) {
                boolean next = hovered.isBottom();
                lines.add(Component.translatable("screen.abracadabra.foundry." + (next ? "next" : "to_bottom")).withStyle(next ? ChatFormatting.GRAY : ChatFormatting.AQUA));
            }
        }
        lines.add(clickHint());
        recipeHint(lines, "screen.abracadabra.foundry.show_recipes");
        graphics.setTooltipForNextFrame(font, lines, Optional.empty(), graphics.mouseX(), graphics.mouseY());
    }

    private void forger(GuiGraphicsExtractor graphics) {
        int x = screenX(ARROW_X);
        int y = screenY(ARROW_Y);
        arrow(graphics, x, y);
        ItemStack[] ghosts = ghosts();
        for (int i = 0; i < ghosts.length; i++) {
            if (ghosts[i] == null) continue;
            int slotX = leftPos + menu.slots.get(i).x;
            int slotY = topPos + menu.slots.get(i).y;
            faint(graphics, ghosts[i], slotX, slotY);
            graphics.itemDecorations(font, ghosts[i], slotX, slotY);
            if (menu.getCarried().isEmpty() && hovering(graphics, slotX, slotY, 16, 16)) {
                graphics.setTooltipForNextFrame(font, ghosts[i], graphics.mouseX(), graphics.mouseY());
            }
        }

        if (!hovering(graphics, x, y, 24, 16)) return;
        List<Component> lines = new ArrayList<>();
        Component progress = progress();
        if (progress != null) lines.add(progress);
        ForgingRecipe recipe = shownRecipe();
        if (recipe != null) {
            lines.add(recipe.result().create().getHoverName().copy().withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("screen.abracadabra.forger.cost", number(recipe.energy()), (recipe.time() + 19) / 20).withStyle(ChatFormatting.GRAY));
            for (boolean molten : new boolean[] {false, true}) {
                FluidStack fluid = shownFluid(molten);
                if (!fluid.isEmpty()) lines.add(needs(fluid));
            }
        }
        recipeHint(lines);
        if (!lines.isEmpty()) graphics.setTooltipForNextFrame(font, lines, Optional.empty(), graphics.mouseX(), graphics.mouseY());
    }

    /** Left-click for the next value, right-click for the one before; shift takes steps of ten. */
    private abstract class SettingButton extends AbstractButton {
        final int index;
        final MachineSetting setting;

        SettingButton(int index, int x, int y, int width, int height) {
            super(x, y, width, height, type.settings.get(index).title());
            this.index = index;
            this.setting = type.settings.get(index);
        }

        @Override
        protected boolean isValidClickButton(MouseButtonInfo button) {
            return button.isLeftMouse() || button.isRightMouse();
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            click(event.isRightMouse(), event.hasShiftDown());
        }

        @Override
        public void onPress(InputWithModifiers input) {
            click(false, input.hasShiftDown());
        }

        void click(boolean right, boolean shift) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MachineMenu.buttonId(index, right, shift));
        }

        abstract void draw(GuiGraphicsExtractor graphics, int value);

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            int value = menu.setting(index);
            draw(graphics, value);
            if (isHovered()) graphics.setComponentTooltipForNextFrame(font, tooltip(value), graphics.mouseX(), graphics.mouseY());
        }

        void icon(GuiGraphicsExtractor graphics, String icon, int tint) {
            graphics.blit(GuiPipeline.TEXTURED, texture(icon), getX(), getY(), 0, 0, width, height, width, height, tint);
        }

        String hint() {
            return "machine_setting.abracadabra.number_hint";
        }

        private List<Component> tooltip(int value) {
            List<Component> lines = new ArrayList<>();
            lines.add(setting.isAction() ? setting.title()
                    : Component.translatable("machine_setting.abracadabra.line", setting.title(), setting.valueName(value).copy().withStyle(ChatFormatting.AQUA)));
            lines.add(setting.description().copy().withStyle(ChatFormatting.GRAY));
            if (!setting.isAction() && setting.icon(value) == null) {
                lines.add(Component.translatable(hint()).withStyle(ChatFormatting.DARK_GRAY));
            }
            return lines;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** A choice, a switch or an action. Switches turn dark when off. */
    private class IconButton extends SettingButton {
        IconButton(int index, int x, int y) {
            super(index, x, y, 16, 16);
        }

        @Override
        void draw(GuiGraphicsExtractor graphics, int value) {
            icon(graphics, setting.icon(value), setting.isSwitch() && value == 0 ? OFF_TINT : -1);
        }
    }

    /** Looks like Minecraft's recipe book. */
    private class BookButton extends SettingButton {
        BookButton(int index, int x, int y) {
            super(index, x, y, 20, 18);
        }

        @Override
        void draw(GuiGraphicsExtractor graphics, int value) {
            graphics.blitSprite(GuiPipeline.TEXTURED, isHovered() ? BOOK_HOVERED : BOOK, getX(), getY(), width, height);
        }
    }

    /** A box with a number in it. */
    private class NumberButton extends SettingButton {
        NumberButton(int index, int x, int y) {
            super(index, x, y, 24, 12);
        }

        @Override
        void draw(GuiGraphicsExtractor graphics, int value) {
            graphics.fill(getX(), getY(), getX() + width, getY() + height, 0xFF353535);
            graphics.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, 0xFFD8D8D8);
            String text = String.format("%,d", value);
            graphics.pose().pushMatrix();
            graphics.pose().translate(getX() + width / 2F, getY() + 3);
            graphics.pose().scale(0.75F, 0.75F);
            graphics.pose().translate(-font.width(text) / 2F, 0);
            graphics.text(font, text, 0, 0, TEXT, false);
            graphics.pose().popMatrix();
        }
    }

    /** The minus or plus next to one of the area's numbers. */
    private class StepButton extends SettingButton {
        private final boolean minus;

        StepButton(int index, int x, int y, boolean minus) {
            super(index, x, y, 12, 12);
            this.minus = minus;
        }

        @Override
        void click(boolean right, boolean shift) {
            super.click(minus, shift);
        }

        @Override
        protected boolean isValidClickButton(MouseButtonInfo button) {
            return button.isLeftMouse();
        }

        @Override
        String hint() {
            return "machine_setting.abracadabra.step_hint";
        }

        @Override
        void draw(GuiGraphicsExtractor graphics, int value) {
            icon(graphics, minus ? "remove" : "add", -1);
        }
    }

    // --------------------------------------------------
    // BACKGROUND
    // --------------------------------------------------

    private static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.blitSprite(GuiPipeline.TEXTURED, PANEL, x, y, width, height);
    }

    /** The corners next to the title and the inventory aren't part of the screen. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        int margin = y < MachineMenu.PANEL_Y ? 20 : y < MachineMenu.PANEL_Y + MachineMenu.PANEL_HEIGHT ? 0 : menu.left();
        return super.hasClickedOutside(mouseX, mouseY) || x < margin || x >= imageWidth - margin;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        for (RecipeButton button : recipeButtons) button.setVisible(shownRecipe() != null);
        panel(graphics, leftPos + 20, topPos, imageWidth - 40, MachineMenu.PANEL_Y);
        panel(graphics, leftPos + menu.left(), topPos + MachineMenu.INVENTORY_Y, 176, MachineMenu.INVENTORY_HEIGHT);
        panel(graphics, leftPos, topPos + MachineMenu.PANEL_Y, imageWidth, MachineMenu.PANEL_HEIGHT);
        for (Slot slot : menu.slots) {
            graphics.blit(GuiPipeline.TEXTURED, SLOT, leftPos + slot.x - 1, topPos + slot.y - 1, slotPicture(slot), 0, 18, 18, 256, 256);
            if (type.isFluidSlot(slot.index) && !slot.hasItem()) faint(graphics, new ItemStack(Items.BUCKET), leftPos + slot.x, topPos + slot.y);
        }
        if (type == MachineType.FUEL_GENERATOR) flame(graphics);
        if (type == MachineType.FORGER) forger(graphics);
        if (type == MachineType.FOUNDRY) foundry(graphics);
        if (type == MachineType.EXPERIENCE_HOLDER) experience(graphics);
        if (type.hasEnergy()) powerBar(graphics);
        if (type.hasFluid()) fluidBar(graphics, fluidBarX(), menu.fluid(), menu.fluidAmount(), shownFluid(false),
                type == MachineType.FOUNDRY ? "foundry.no_fuel" : "machine_no_fluid");
        if (type == MachineType.FORGER) fluidBar(graphics, leftPos + menu.moltenBarX(), menu.molten(), menu.moltenAmount(), shownFluid(true), "machine_no_molten");
        light(graphics);
    }

    /** An empty slot shows what goes in it. */
    private int slotPicture(Slot slot) {
        if (slot.index >= type.slots || slot.hasItem()) return 0;
        if (slot.index == type.chargeSlot()) return 72;
        return switch (type) {
            case SIMPLE_BLOCK_BREAKER, ADVANCED_BLOCK_BREAKER -> 18;
            case SIMPLE_BLOCK_PLACER, ADVANCED_BLOCK_PLACER -> 36;
            case SIMPLE_CLICKER, ADVANCED_CLICKER -> 54;
            default -> 0;
        };
    }

    /** In the middle, between the slots. */
    private void flame(GuiGraphicsExtractor graphics) {
        int x = screenX(79);
        int y = screenY(38);
        graphics.blit(GuiPipeline.TEXTURED, SLOT, x, y, 0, 18, 18, 18, 256, 256);
        if (menu.fullBurnTime() == 0) return;
        int height = Math.min(18, (18 * menu.burnTime() + menu.fullBurnTime() - 1) / menu.fullBurnTime());
        if (height > 0) graphics.blit(GuiPipeline.TEXTURED, SLOT, x, y + 18 - height, 18, 36 - height, 18, height, 256, 256);
    }

    private void experience(GuiGraphicsExtractor graphics) {
        int points = menu.status();
        int level = MachineMenu.levelFor(points);
        int start = MachineMenu.pointsFor(level);
        int next = MachineMenu.pointsFor(level + 1);
        int x = leftPos + (imageWidth - 182) / 2;
        int y = screenY(87);
        graphics.blitSprite(GuiPipeline.TEXTURED, EXPERIENCE_BAR, x, y, 182, 5);
        int filled = next <= start ? 0 : (int) (182L * (points - start) / (next - start));
        if (filled > 0) graphics.blitSprite(GuiPipeline.TEXTURED, EXPERIENCE_PROGRESS, 182, 5, 0, 0, x, y, filled, 5);
        String text = Integer.toString(level);
        int textX = leftPos + (imageWidth - font.width(text)) / 2;
        int textY = screenY(66);
        graphics.text(font, text, textX + 1, textY, 0xFF000000, false);
        graphics.text(font, text, textX - 1, textY, 0xFF000000, false);
        graphics.text(font, text, textX, textY + 1, 0xFF000000, false);
        graphics.text(font, text, textX, textY - 1, 0xFF000000, false);
        graphics.text(font, text, textX, textY, 0xFF80FF20, false);
        if (hovering(graphics, x, y, 182, 5) || hovering(graphics, textX, textY, font.width(text), 8)) {
            tooltip(graphics, Component.translatable("screen.abracadabra.machine_status.experience", level, points));
        }
    }

    private void powerBar(GuiGraphicsExtractor graphics) {
        int x = powerBarX();
        int y = screenY(5);
        graphics.blit(GuiPipeline.TEXTURED, POWER_BAR, x, y, 0, 0, BAR_WIDTH, BAR_HEIGHT, 34, 72);
        int filled = filled(menu.energy(), type.energyCapacity());
        if (filled > 0) graphics.blit(GuiPipeline.TEXTURED, POWER_BAR, x + 1, y + 71 - filled, 18, 70 - filled, 16, filled, 34, 72);
        if (!hovering(graphics, x, y, BAR_WIDTH, BAR_HEIGHT)) return;
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("screen.abracadabra.machine_energy", number(menu.energy()), number(type.energyCapacity())));
        if (type.isGenerator()) {
            lines.add(Component.translatable("screen.abracadabra.machine_status.generator." + (menu.isGenerating() ? 1 : 0),
                    number(menu.power())));
            if (type == MachineType.FUEL_GENERATOR && menu.burnTime() > 0) {
                lines.add(Component.translatable("screen.abracadabra.machine_status.burn_time", (menu.burnTime() + 19) / 20));
            }
        }
        if (type == MachineType.FORGER && menu.power() > 0) {
            lines.add(Component.translatable("screen.abracadabra.forger.using", number(menu.power())));
        }
        graphics.setTooltipForNextFrame(font, lines, Optional.empty(), graphics.mouseX(), graphics.mouseY());
    }

    private void fluidBar(GuiGraphicsExtractor graphics, int x, Fluid stored, int amount, FluidStack wanted, String none) {
        int y = screenY(5);
        graphics.blit(GuiPipeline.TEXTURED, FLUID_BAR, x, y, 0, 0, BAR_WIDTH, BAR_HEIGHT, 36, 72);
        FluidStack fluid = amount == 0 ? FluidStack.EMPTY : new FluidStack(stored, amount);
        if (!fluid.isEmpty()) fluid(graphics, fluid, x + 1, y + 71, 16, filled(amount, MachineBlockEntity.TANK_CAPACITY));
        if (fluid.isEmpty() && !wanted.isEmpty()) {
            int height = filled(wanted.getAmount(), MachineBlockEntity.TANK_CAPACITY);
            fluid(graphics, wanted, x + 1, y + 71, 16, height);
            graphics.fill(x + 1, y + 71 - height, x + 17, y + 71, 0xA02B2B2B);
        }
        // The marks go over the fluid.
        graphics.blit(GuiPipeline.TEXTURED, FLUID_BAR, x, y, 18, 0, BAR_WIDTH, BAR_HEIGHT, 36, 72);
        if (hovering(graphics, x, y, BAR_WIDTH, BAR_HEIGHT)) {
            Component name = fluid.isEmpty() ? Component.translatable("screen.abracadabra." + none) : fluid.getHoverName();
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("screen.abracadabra.machine_fluid", name, number(amount), number(MachineBlockEntity.TANK_CAPACITY)));
            if (!wanted.isEmpty()) lines.add(needs(wanted));
            if (type == MachineType.FOUNDRY) lines.add(Component.translatable("screen.abracadabra.foundry.fuel", Foundry.SOUL_LAVA_SPEED).withStyle(ChatFormatting.GRAY));
            if (type == MachineType.FOUNDRY) lines.add(Component.translatable("screen.abracadabra.foundry.soul_metals").withStyle(ChatFormatting.GRAY));
            if (type.hasMolten()) lines.add(clickHint());
            graphics.setTooltipForNextFrame(font, lines, Optional.empty(), graphics.mouseX(), graphics.mouseY());
        }
    }

    /** Stack the fluid's texture from the bottom up. */
    private void fluid(GuiGraphicsExtractor graphics, FluidStack fluid, int x, int bottom, int width, int height) {
        FluidModel model = minecraft.getModelManager().getFluidStateModelSet().get(fluid.getFluid().defaultFluidState());
        TextureAtlasSprite sprite = model.stillMaterial().sprite();
        int color = model.fluidTintSource() == null ? -1 : 0xFF000000 | model.fluidTintSource().colorAsStack(fluid);
        graphics.enableScissor(x, bottom - height, x + width, bottom);
        for (int y = bottom - 16; y > bottom - height - 16; y -= 16) {
            for (int column = 0; column < width; column += 16) graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x + column, y, 16, 16, color);
        }
        graphics.disableScissor();
    }

    private void light(GuiGraphicsExtractor graphics) {
        Spot spot = light();
        if (spot == null) return;
        int status = menu.status();
        String key = "screen.abracadabra.machine_status.";
        boolean on;
        Component text;
        switch (type) {
            case SIMPLE_SWAPPER, ADVANCED_SWAPPER -> {
                on = status == 2;
                text = Component.translatable(key + "swapper." + status);
            }
            case SIMPLE_SENSOR, ADVANCED_SENSOR -> {
                on = (status & 1) == 1;
                text = Component.translatable(key + "sensor." + (status & 1), status >> 1);
            }
            default -> {
                on = status == 1;
                text = Component.translatable(key + (type == MachineType.ITEM_COLLECTOR ? "collector." : "accessor.") + status);
            }
        }
        int x = screenX(spot.x);
        int y = screenY(spot.y);
        graphics.blit(GuiPipeline.TEXTURED, texture(on ? "active" : "inactive"), x, y, 0, 0, 16, 16, 16, 16);
        if (hovering(graphics, x, y, 16, 16)) tooltip(graphics, text);
    }

    private static int filled(int amount, int capacity) {
        return amount == 0 ? 0 : Math.clamp(70L * amount / capacity, 1, 70);
    }

    static String number(int value) {
        return String.format("%,d", value);
    }

    static boolean hovering(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private void tooltip(GuiGraphicsExtractor graphics, Component text) {
        graphics.setTooltipForNextFrame(font, text, graphics.mouseX(), graphics.mouseY());
    }

    // --------------------------------------------------
    // TEXT
    // --------------------------------------------------

    private void label(GuiGraphicsExtractor graphics, String text, int x, int y) {
        graphics.text(font, text, menu.left() + x, MachineMenu.PANEL_Y + y, TEXT, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, TEXT, false);
        if (!type.hasArea()) return;
        boolean radius = type.settings.contains(MachineSetting.RADIUS_X);
        if (radius) label(graphics, "Rad", 5, 14);
        label(graphics, "Off", 5, radius ? 29 : 14);
        label(graphics, "X", 44, 4);
        label(graphics, "Y", 94, 4);
        label(graphics, "Z", 144, 4);
        for (int i = 0; i < type.settings.size(); i++) {
            MachineSetting setting = type.settings.get(i);
            if (!isAreaNumber(setting)) continue;
            String value = Integer.toString(menu.setting(i));
            Spot spot = spot(setting);
            label(graphics, value, spot.x + 21 - font.width(value) / 2, spot.y + 2);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        Slot hovered = getHoveredSlot() == null ? null : getHoveredSlot().slot();
        if (hovered != null && hovered.index == type.chargeSlot() && !hovered.hasItem() && menu.getCarried().isEmpty()) {
            tooltip(graphics, Component.translatable("screen.abracadabra." + (type == MachineType.FORGER ? "forger.power_slot" : "machine_charge_slot")));
        }
        if (hovered != null && type.isFluidSlot(hovered.index) && !hovered.hasItem() && menu.getCarried().isEmpty()) {
            tooltip(graphics, Component.translatable("screen.abracadabra.machine_fluid_slot"));
        }
        if (hovered instanceof MachineMenu.FilterSlot && !hovered.hasItem() && menu.getCarried().isEmpty()) {
            tooltip(graphics, Component.translatable("screen.abracadabra.machine_filter_slot"));
        }
    }
}
