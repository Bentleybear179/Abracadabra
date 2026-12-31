package net.bentleybear.abracadabra.compat.jei;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.inputs.RecipeSlotUnderMouse;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.gui.widgets.ISlottedRecipeWidget;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.worldgen.OreGeneration;
import net.bentleybear.abracadabra.worldgen.OreType;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Where the ores of one kind generate. Each page has all of its places, and shows one at a time. */
final class OreCategory extends AbstractRecipeCategory<OreType> {

    private static final int WIDTH = 162;
    private static final int GRAPH_Y = 44;
    private static final int GRAPH_HEIGHT = 40;
    private static final int PLACE_Y = 21;
    private static final int BIOMES_Y = 33;
    private static final int BUTTON = 12;
    private static final int AXIS = 0xFF8B8B8B;
    private static final int BAR = 0xFF1F5FA8;
    private static final int POINTER = 0xFF404040;
    /** Most biomes in a tooltip. */
    private static final int MOST_BIOMES = 20;

    OreCategory(IRecipeType<OreType> type, IGuiHelper gui) {
        super(type, Component.translatable("jei.abracadabra.ore_generation"), gui.createDrawableItemLike(Items.DIAMOND_ORE), WIDTH, 138);
    }

    /** The slots of all places. They are inputs, so JEI shows the page as a use of the ore and not as a way to make it. */
    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, OreType type, IFocusGroup focuses) {
        for (OreGeneration ore : type.places()) {
            int x = 1;
            for (Item item : ore.ores()) {
                builder.addInputSlot(x, 1).setStandardSlotBackground().add(item);
                x += 18;
            }
            x = WIDTH - 17 - 18 * (ore.drops().size() - 1);
            for (Item item : ore.drops()) {
                builder.addInputSlot(x, 1).setStandardSlotBackground().add(item);
                x += 18;
            }
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, OreType type, IFocusGroup focuses) {
        List<IRecipeSlotDrawable> slots = builder.getRecipeSlots().getSlots(RecipeIngredientRole.INPUT);
        Places places = new Places(type.places(), slots, first(type, focuses));
        builder.addSlottedWidget(places, slots);
        if (type.places().size() == 1) return;
        builder.addButton(BUTTON, BUTTON, () -> places.step(-1)).setMessage(Component.literal("<")).setPosition(0, PLACE_Y - 2);
        builder.addButton(BUTTON, BUTTON, () -> places.step(1)).setMessage(Component.literal(">")).setPosition(WIDTH - BUTTON, PLACE_Y - 2);
    }

    /** Someone who looks up nether iron ore wants to see the Nether first. */
    private static int first(OreType type, IFocusGroup focuses) {
        List<Item> items = focuses.getItemStackFocuses().map(focus -> focus.getTypedValue().getIngredient().getItem()).toList();
        for (int i = 0; i < type.places().size(); i++) if (!Collections.disjoint(type.places().get(i).ores(), items)) return i;
        return 0;
    }

    private static Component biomes(OreGeneration ore) {
        int count = ore.biomes().size();
        if (ore.otherBiomes().isEmpty()) return Component.translatable("jei.abracadabra.ore_generation.all_biomes");
        if (count == 1) return name("biome", ore.biomes().getFirst());
        return Component.translatable("jei.abracadabra.ore_generation.biomes", count, count + ore.otherBiomes().size());
    }

    /** Not every mod names its dimensions and biomes. */
    private static Component name(String type, Identifier id) {
        String path = id.getPath().substring(id.getPath().lastIndexOf('/') + 1);
        return Component.translatableWithFallback(id.toLanguageKey(type), capitalize(path));
    }

    /** Turns "deep_dark" into "Deep Dark". */
    private static String capitalize(String path) {
        return Arrays.stream(path.split("_")).filter(word -> !word.isEmpty())
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1)).collect(Collectors.joining(" "));
    }

    /** Small numbers need their decimals. */
    static String number(float value) {
        return String.format(Locale.ROOT, value >= 10 ? "%,.0f" : value >= 0.1F ? "%.1f" : value >= 0.01F ? "%.2f" : "%.3f", value);
    }

    /** For bookmarks. The slash tells that there is no such recipe in the game. */
    @Override
    public Identifier getIdentifier(OreType type) {
        return getRecipeType().getUid().withPath(path -> "/" + path + "/" + type.name());
    }

    /** The dimension, the biomes, and a graph of how much of the ore there is at each height, for the place that is chosen. */
    private static final class Places implements ISlottedRecipeWidget {
        private final List<OreGeneration> places;
        private final List<List<IRecipeSlotDrawable>> slots = new ArrayList<>();
        private int chosen;

        Places(List<OreGeneration> places, List<IRecipeSlotDrawable> all, int chosen) {
            this.places = places;
            this.chosen = chosen;
            int from = 0;
            for (OreGeneration ore : places) {
                int to = from + ore.ores().size() + ore.drops().size();
                slots.add(List.copyOf(all.subList(from, to)));
                from = to;
            }
        }

        void step(int by) {
            chosen = Math.floorMod(chosen + by, places.size());
        }

        @Override
        public ScreenPosition getPosition() {
            return new ScreenPosition(0, 0);
        }

        @Override
        public Optional<RecipeSlotUnderMouse> getSlotUnderMouse(double mouseX, double mouseY) {
            return slots.get(chosen).stream().filter(slot -> slot.isMouseOver(mouseX, mouseY)).findFirst().map(slot -> new RecipeSlotUnderMouse(slot, 0, 0));
        }

        @Override
        public void drawWidget(GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
            OreGeneration ore = places.get(chosen);
            for (IRecipeSlotDrawable slot : slots.get(chosen)) slot.draw(graphics, slot.isMouseOver(mouseX, mouseY));
            Component dimension = name("dimension", ore.dimension().identifier());
            text(graphics, places.size() == 1 ? dimension : Component.translatable("jei.abracadabra.ore_generation.place", dimension, chosen + 1, places.size()), PLACE_Y);
            text(graphics, biomes(ore), BIOMES_Y);

            Range range = Range.of(ore);
            int bottom = GRAPH_Y + GRAPH_HEIGHT;
            for (int x = 0; x < WIDTH; x++) {
                int height = Math.round(range.at(ore, x) / range.most * GRAPH_HEIGHT);
                if (height > 0) graphics.fill(x, bottom - height, x + 1, bottom, BAR);
            }
            graphics.fill(0, bottom, WIDTH, bottom + 1, AXIS);
            if (over(mouseX, mouseY, GRAPH_Y, GRAPH_HEIGHT)) graphics.fill((int) mouseX, GRAPH_Y, (int) mouseX + 1, bottom, POINTER);
            Font font = Minecraft.getInstance().font;
            String to = "Y " + range.to;
            graphics.text(font, "Y " + range.from, 0, bottom + 2, ForgingCategory.TEXT, false);
            graphics.text(font, to, WIDTH - font.width(to), bottom + 2, ForgingCategory.TEXT, false);

            text(graphics, range.bestFrom == range.bestTo ? Component.translatable("jei.abracadabra.ore_generation.best", range.bestFrom)
                    : Component.translatable("jei.abracadabra.ore_generation.best_range", range.bestFrom, range.bestTo), 97);
            if (ore.caves()) {
                text(graphics, Component.translatable("jei.abracadabra.ore_generation.caves"), 107);
                text(graphics, Component.translatable("jei.abracadabra.ore_generation.caves.rare"), 117);
                return;
            }
            text(graphics, Component.translatable("jei.abracadabra.ore_generation.vein_size", number(ore.veinSize())), 107);
            text(graphics, Component.translatable("jei.abracadabra.ore_generation.veins", number(ore.veins())), 117);
            text(graphics, Component.translatable("jei.abracadabra.ore_generation.blocks", number(ore.blocksPerChunk())), 127);
        }

        private static void text(GuiGraphicsExtractor graphics, Component text, int y) {
            Font font = Minecraft.getInstance().font;
            graphics.text(font, text, (WIDTH - font.width(text)) / 2, y, ForgingCategory.TEXT, false);
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip, double mouseX, double mouseY) {
            OreGeneration ore = places.get(chosen);
            if (places.size() > 1 && mouseX >= BUTTON && mouseX < WIDTH - BUTTON && over(mouseX, mouseY, PLACE_Y - 1, 10)) {
                for (int i = 0; i < places.size(); i++) {
                    tooltip.add(Component.translatable("jei.abracadabra.ore_generation.place_biomes", name("dimension", places.get(i).dimension().identifier()),
                            biomes(places.get(i))).withStyle(i == chosen ? ChatFormatting.AQUA : ChatFormatting.GRAY));
                }
            } else if (ore.biomes().size() > 1 && over(mouseX, mouseY, BIOMES_Y - 1, 10)) {
                // The shorter list says more.
                boolean others = !ore.otherBiomes().isEmpty() && ore.otherBiomes().size() < ore.biomes().size();
                List<Identifier> listed = others ? ore.otherBiomes() : ore.biomes();
                if (others) tooltip.add(Component.translatable("jei.abracadabra.ore_generation.except"));
                listed.stream().limit(MOST_BIOMES).forEach(biome -> tooltip.add(name("biome", biome)));
                if (listed.size() > MOST_BIOMES) tooltip.add(Component.translatable("jei.abracadabra.ore_generation.more", listed.size() - MOST_BIOMES));
            } else if (over(mouseX, mouseY, GRAPH_Y, GRAPH_HEIGHT + 1)) {
                Range range = Range.of(ore);
                tooltip.add(Component.literal("Y " + range.y((int) mouseX)));
                if (!ore.caves()) tooltip.add(Component.translatable("jei.abracadabra.ore_generation.at", number(range.at(ore, (int) mouseX))));
            }
        }

        private static boolean over(double mouseX, double mouseY, int y, int height) {
            return mouseX >= 0 && mouseX < WIDTH && mouseY >= y && mouseY < y + height;
        }
    }

    /** The heights that a graph shows, the most ore at any of them, and the heights around it that have nearly as much. */
    private record Range(int from, int to, float most, int bestFrom, int bestTo) {

        static Range of(OreGeneration ore) {
            float[] blocks = ore.blocks();
            int best = 0;
            for (int i = 1; i < blocks.length; i++) if (blocks[i] > blocks[best]) best = i;
            float most = blocks[best];
            int from = 0;
            int to = blocks.length - 1;
            while (blocks[from] < most / 100) from++;
            while (blocks[to] < most / 100) to--;
            int bestFrom = best;
            int bestTo = best;
            while (bestFrom > from && blocks[bestFrom - 1] >= most * 0.9F) bestFrom--;
            while (bestTo < to && blocks[bestTo + 1] >= most * 0.9F) bestTo++;
            return new Range(from + ore.minY(), to + ore.minY(), most, bestFrom + ore.minY(), bestTo + ore.minY());
        }

        int y(int x) {
            return from + x * (to - from + 1) / WIDTH;
        }

        float at(OreGeneration ore, int x) {
            return ore.blocks()[y(x) - ore.minY()];
        }
    }
}
