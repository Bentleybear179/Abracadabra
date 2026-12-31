package net.bentleybear.abracadabra.compat.jei;

import java.util.Arrays;
import java.util.List;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.VerticalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.spawner.SpawnerModifier;
import net.bentleybear.abracadabra.spawner.Spawners;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** The items that change an Arcane Spawner. */
final class SpawnerCategory extends AbstractRecipeCategory<SpawnerModifier> {

    private static final int WIDTH = 170;

    SpawnerCategory(IRecipeType<SpawnerModifier> type, IGuiHelper gui) {
        super(type, Component.translatable("jei.abracadabra.spawner"), gui.createDrawableItemLike(Items.SPAWNER), WIDTH, 32);
    }

    static List<SpawnerModifier> all() {
        return Arrays.asList(SpawnerModifier.values());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SpawnerModifier modifier, IFocusGroup focuses) {
        builder.addInputSlot(29, 1).setStandardSlotBackground().add(Items.SPAWNER);
        builder.addInputSlot(73, 1).setStandardSlotBackground().add(Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(modifier.items)));
        builder.addOutputSlot(125, 1).setStandardSlotBackground().add(Items.SPAWNER);
        // Shown as vanilla's, but it can be looked up with ours too.
        builder.addInvisibleIngredients(RecipeIngredientRole.INPUT).add(Spawners.ITEM.get());
        builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).add(Spawners.ITEM.get());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, SpawnerModifier modifier, IFocusGroup focuses) {
        builder.addRecipePlusSignWidget().setPosition(53, 3);
        builder.addRecipeArrowWidget().setPosition(96, 1);
        builder.addText(modifier.description(), WIDTH, 10).setPosition(0, 22).setTextAlignment(VerticalAlignment.CENTER).setColor(ForgingCategory.TEXT);
    }

    /** For bookmarks. The slash tells that there is no such recipe in the game. */
    @Override
    public Identifier getIdentifier(SpawnerModifier modifier) {
        return getRecipeType().getUid().withPath(path -> "/" + path + "/" + modifier.id());
    }
}
