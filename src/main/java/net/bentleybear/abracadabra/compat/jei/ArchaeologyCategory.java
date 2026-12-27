package net.bentleybear.abracadabra.compat.jei;

import java.util.Locale;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.placement.VerticalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.worldgen.ArchaeologyLoot;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

/** What a suspicious block holds, how likely each of it is, and where the block generates. */
final class ArchaeologyCategory extends AbstractRecipeCategory<ArchaeologyLoot> {

    private static final int WIDTH = 162;
    private static final int COLUMNS = 8;
    private static final int ROWS = 4;

    ArchaeologyCategory(IRecipeType<ArchaeologyLoot> type, IGuiHelper gui) {
        super(type, Component.translatable("jei.abracadabra.archaeology"), gui.createDrawableItemLike(Items.BRUSH), WIDTH, 24 + ROWS * 18);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ArchaeologyLoot loot, IFocusGroup focuses) {
        builder.addInputSlot(1, 1).setStandardSlotBackground().add(loot.block());
        for (ArchaeologyLoot.Find find : loot.finds()) {
            String chance = String.format(Locale.ROOT, "%.1f", find.chance() * 100).replace(".0", "");
            builder.addOutputSlot().add(find.item()).addRichTooltipCallback((slot, tooltip) ->
                    tooltip.add(Component.translatable("jei.abracadabra.archaeology.chance", chance).withStyle(ChatFormatting.GOLD)));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ArchaeologyLoot loot, IFocusGroup focuses) {
        String table = loot.table().getPath();
        builder.addText(Component.translatable("jei.abracadabra.archaeology." + table.substring(table.lastIndexOf('/') + 1)), WIDTH - 24, 20)
                .setPosition(24, 0).setTextAlignment(HorizontalAlignment.LEFT).setTextAlignment(VerticalAlignment.CENTER).setColor(ForgingCategory.TEXT);
        builder.addScrollGridWidget(builder.getRecipeSlots().getSlots(RecipeIngredientRole.OUTPUT), COLUMNS, ROWS).setPosition(0, 24);
    }

    /** For bookmarks. The slash tells that there is no such recipe in the game. */
    @Override
    public Identifier getIdentifier(ArchaeologyLoot loot) {
        return getRecipeType().getUid().withPath(path -> "/" + path + "/" + loot.table().getNamespace() + "/" + loot.table().getPath());
    }
}
