package net.bentleybear.abracadabra.compat.jei;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.worldgen.OreGeneration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Where an ore generates, with a page for each place. See {@link OrePages} for which pages an item has. */
final class OreCategory implements IRecipeCategory<OreGeneration> {

    private static final int WIDTH = 162;
    private static final int HEIGHT = 138;
    private static final int GRAPH_Y = 44;
    private static final int GRAPH_HEIGHT = 40;
    private static final int PLACE_Y = 21;
    private static final int BIOMES_Y = 33;
    private static final int AXIS = 0xFF8B8B8B;
    private static final int BAR = 0xFF1F5FA8;
    private static final int POINTER = 0xFF404040;
    /** Most biomes in a tooltip. */
    private static final int MOST_BIOMES = 20;

    private final IRecipeType<OreGeneration> type;
    private final IDrawable icon;

    OreCategory(IRecipeType<OreGeneration> type, IGuiHelper gui) {
        this.type = type;
        icon = gui.createDrawableItemLike(Items.DIAMOND_ORE);
    }

    @Override
    public IRecipeType<OreGeneration> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.abracadabra.ore_generation");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    /** JEI puts two on a page when they fit, so with room for that they are a bit too tall for it. */
    @Override
    public int getHeight() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight() < 300 ? HEIGHT : HEIGHT + 8;
    }

    /** They are inputs, so JEI shows the page as a use of the ore and not as a way to make it. */
    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, OreGeneration ore, IFocusGroup focuses) {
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
    public Identifier getIdentifier(OreGeneration ore) {
        Identifier dimension = ore.dimension().identifier();
        Identifier item = BuiltInRegistries.ITEM.getKey(ore.ores().getFirst());
        Identifier biome = ore.biomes().getFirst();
        return getRecipeType().getUid().withPath(path -> "/" + String.join("/", path, dimension.getNamespace(), dimension.getPath(),
                item.getNamespace(), item.getPath(), biome.getNamespace(), biome.getPath()));
    }

    /** The dimension, the biomes, and a graph of how much of the ore there is at each height. */
    @Override
    public void draw(OreGeneration ore, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        text(graphics, name("dimension", ore.dimension().identifier()), PLACE_Y);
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
    public void getTooltip(ITooltipBuilder tooltip, OreGeneration ore, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (ore.biomes().size() > 1 && over(mouseX, mouseY, BIOMES_Y - 1, 10)) {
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
