package net.bentleybear.abracadabra.compat.jei;

import java.util.stream.Collectors;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.worldgen.OreGeneration;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;


/** Where an ore generates: the dimension, the biomes, and a graph of how much of it there is at each height. */
final class OreCategory extends AbstractRecipeCategory<OreGeneration> {

    private static final int WIDTH = 162;
    private static final int GRAPH_Y = 44;
    private static final int GRAPH_HEIGHT = 40;
    private static final int AXIS = 0xFF8B8B8B;
    private static final int BAR = 0xFF1F5FA8;
    private static final int POINTER = 0xFF404040;
    /** Most biomes in a tooltip. */
    private static final int MOST_BIOMES = 20;

    OreCategory(IRecipeType<OreGeneration> type, IGuiHelper gui) {
        super(type, Component.translatable("jei.abracadabra.ore_generation"), gui.createDrawableItemLike(Items.DIAMOND_ORE), WIDTH, 138);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, OreGeneration ore, IFocusGroup focuses) {
        int x = 1;
        for (Item item : ore.ores()) {
            builder.addOutputSlot(x, 1).setStandardSlotBackground().add(item);
            x += 18;
        }
        x = WIDTH - 17;
        for (Item item : ore.drops().reversed()) {
            builder.addOutputSlot(x, 1).setStandardSlotBackground().add(item);
            x -= 18;
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, OreGeneration ore, IFocusGroup focuses) {
        text(builder, name("dimension", ore.dimension().identifier()), 22);
        var biomes = builder.addText(biomes(ore), WIDTH, 10);
        biomes.setPosition(0, 32).setTextAlignment(HorizontalAlignment.CENTER).setColor(ForgingCategory.TEXT);
        if (ore.biomes().size() > 1) {
            // The shorter list says more.
            boolean others = !ore.otherBiomes().isEmpty() && ore.otherBiomes().size() < ore.biomes().size();
            List<Identifier> listed = others ? ore.otherBiomes() : ore.biomes();
            List<FormattedText> names = new ArrayList<>();
            if (others) names.add(Component.translatable("jei.abracadabra.ore_generation.except"));
            listed.stream().limit(MOST_BIOMES).forEach(biome -> names.add(name("biome", biome)));
            if (listed.size() > MOST_BIOMES) names.add(Component.translatable("jei.abracadabra.ore_generation.more", listed.size() - MOST_BIOMES));
            biomes.setTooltip(names);
        }
        Range range = Range.of(ore);
        int axis = GRAPH_Y + GRAPH_HEIGHT + 2;
        builder.addText(Component.literal("Y " + range.from), WIDTH / 2, 10).setPosition(0, axis).setColor(ForgingCategory.TEXT);
        builder.addText(Component.literal("Y " + range.to), WIDTH / 2, 10).setPosition(WIDTH / 2, axis).setTextAlignment(HorizontalAlignment.RIGHT)
                .setColor(ForgingCategory.TEXT);
        text(builder, range.bestFrom == range.bestTo ? Component.translatable("jei.abracadabra.ore_generation.best", range.bestFrom)
                : Component.translatable("jei.abracadabra.ore_generation.best_range", range.bestFrom, range.bestTo), 97);
        if (ore.caves()) {
            text(builder, Component.translatable("jei.abracadabra.ore_generation.caves"), 107);
            text(builder, Component.translatable("jei.abracadabra.ore_generation.caves.rare"), 117);
            return;
        }
        text(builder, Component.translatable("jei.abracadabra.ore_generation.vein_size", number(ore.veinSize())), 107);
        text(builder, Component.translatable("jei.abracadabra.ore_generation.veins", number(ore.veins())), 117);
        text(builder, Component.translatable("jei.abracadabra.ore_generation.blocks", number(ore.blocksPerChunk())), 127);
    }

    private static void text(IRecipeExtrasBuilder builder, Component text, int y) {
        builder.addText(text, WIDTH, 10).setPosition(0, y).setTextAlignment(HorizontalAlignment.CENTER).setColor(ForgingCategory.TEXT);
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

    @Override
    public void draw(OreGeneration ore, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        Range range = Range.of(ore);
        int bottom = GRAPH_Y + GRAPH_HEIGHT;
        for (int x = 0; x < WIDTH; x++) {
            int height = Math.round(range.at(ore, x) / range.most * GRAPH_HEIGHT);
            if (height > 0) graphics.fill(x, bottom - height, x + 1, bottom, BAR);
        }
        graphics.fill(0, bottom, WIDTH, bottom + 1, AXIS);
        if (overGraph(mouseX, mouseY)) graphics.fill((int) mouseX, GRAPH_Y, (int) mouseX + 1, bottom, POINTER);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, OreGeneration ore, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (!overGraph(mouseX, mouseY)) return;
        Range range = Range.of(ore);
        tooltip.add(Component.literal("Y " + range.y((int) mouseX)));
        if (!ore.caves()) tooltip.add(Component.translatable("jei.abracadabra.ore_generation.at", number(range.at(ore, (int) mouseX))));
    }

    private static boolean overGraph(double mouseX, double mouseY) {
        return mouseX >= 0 && mouseX < WIDTH && mouseY >= GRAPH_Y && mouseY <= GRAPH_Y + GRAPH_HEIGHT;
    }

    /** For bookmarks. */
    @Override
    public Identifier getIdentifier(OreGeneration ore) {
        Identifier dimension = ore.dimension().identifier();
        Identifier item = BuiltInRegistries.ITEM.getKey(ore.ores().getFirst());
        Identifier biome = ore.biomes().getFirst();
        // The slash tells that there is no such recipe in the game.
        return getRecipeType().getUid().withPath(path -> "/" + String.join("/", path, dimension.getNamespace(), dimension.getPath(), item.getNamespace(),
                item.getPath(), biome.getNamespace(), biome.getPath()));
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
