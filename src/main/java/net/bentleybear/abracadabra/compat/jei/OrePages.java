package net.bentleybear.abracadabra.compat.jei;

import java.util.List;

import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.advanced.ISimpleRecipeManagerPlugin;

import net.bentleybear.abracadabra.client.OreGenerations;
import net.bentleybear.abracadabra.worldgen.OreGeneration;
import net.bentleybear.abracadabra.worldgen.OreType;

/** Any ore has the pages of all ores of its kind as uses, and its own come first. */
final class OrePages implements ISimpleRecipeManagerPlugin<OreGeneration> {

    @Override
    public boolean isHandledInput(ITypedIngredient<?> input) {
        return !getRecipesForInput(input).isEmpty();
    }

    @Override
    public boolean isHandledOutput(ITypedIngredient<?> output) {
        return false;
    }

    @Override
    public List<OreGeneration> getRecipesForInput(ITypedIngredient<?> input) {
        return input.getItemStack().map(stack -> OreType.placesFor(OreGenerations.all, stack.getItem())).orElse(List.of());
    }

    @Override
    public List<OreGeneration> getRecipesForOutput(ITypedIngredient<?> output) {
        return List.of();
    }

    @Override
    public List<OreGeneration> getAllRecipes() {
        return OreGenerations.all.stream().flatMap(type -> type.places().stream()).toList();
    }
}
