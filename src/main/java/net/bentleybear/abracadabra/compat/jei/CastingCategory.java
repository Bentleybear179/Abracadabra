package net.bentleybear.abracadabra.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.casting.Casting;
import net.bentleybear.abracadabra.client.ForgerRecipes;
import net.bentleybear.abracadabra.machine.Foundry;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.neoforge.fluids.FluidStack;

/** What the Casting Table and the Casting Basin make. */
final class CastingCategory extends AbstractRecipeCategory<CastingCategory.Cast> {

    /** {@code poured} over an item, if {@code over} has any, in a table or a basin. */
    record Cast(String id, boolean basin, List<ItemStack> over, List<Fluid> poured, int amount, ItemStack result, int time) {
    }

    /** The metals first, then the recipes that a mod has molten metal for. */
    static List<Cast> all() {
        List<Cast> all = new ArrayList<>();
        for (Foundry.Metal metal : Foundry.metals()) {
            for (Foundry.Form form : List.of(Foundry.Form.INGOT, Foundry.Form.NUGGET, Foundry.Form.BLOCK)) {
                var items = metal.items().get(form);
                if (items.isEmpty()) continue;
                all.add(new Cast(metal.name() + "/" + form.name().toLowerCase(Locale.ROOT), form == Foundry.Form.BLOCK, List.of(), metal.fluids(),
                        metal.amount(form), new ItemStack(items.getFirst()), form.time));
            }
        }
        for (var holder : ForgerRecipes.casting) {
            var recipe = holder.value();
            Identifier id = holder.id().identifier();
            if (!recipe.fluids().isEmpty()) {
                all.add(new Cast(id.getNamespace() + "/" + id.getPath(), true, recipe.ingredient().items().map(ItemStack::new).toList(), recipe.fluids(),
                        recipe.amount(), recipe.result().create(), recipe.time()));
            }
        }
        return all;
    }

    CastingCategory(IRecipeType<Cast> type, IGuiHelper gui) {
        super(type, Component.translatable("jei.abracadabra.casting"), gui.createDrawableItemLike(Casting.TABLE.get()), 140, 40);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Cast cast, IFocusGroup focuses) {
        builder.addInputSlot(cast.over().isEmpty() ? 30 : 12, 6).setStandardSlotBackground().setFluidRenderer(cast.amount(), false, 16, 16)
                .addIngredients(NeoForgeTypes.FLUID_STACK, cast.poured().stream().map(fluid -> new FluidStack(fluid, cast.amount())).toList());
        if (!cast.over().isEmpty()) builder.addInputSlot(30, 6).setStandardSlotBackground().addItemStacks(cast.over());
        builder.addOutputSlot(92, 6).setOutputSlotBackground().add(cast.result());
        // Which of the two it is made in.
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 123, 23).add(new ItemStack(cast.basin() ? Casting.BASIN.get() : Casting.TABLE.get()));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Cast cast, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrowWidget(cast.time()).setPosition(56, 6);
        builder.addText(Component.translatable("jei.abracadabra.casting.cools", Foundry.seconds(cast.time())), 120, 10).setPosition(0, 30)
                .setTextAlignment(HorizontalAlignment.CENTER).setColor(ForgingCategory.TEXT);
    }

    /** For bookmarks. The slash tells that there is no such recipe in the game. */
    @Override
    public Identifier getIdentifier(Cast cast) {
        return getRecipeType().getUid().withPath(path -> "/" + path + "/" + cast.id());
    }
}
