package net.bentleybear.abracadabra.compat.jei;

import java.text.NumberFormat;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

import net.bentleybear.abracadabra.machine.ForgingRecipe;
import net.bentleybear.abracadabra.machine.MachineType;
import net.bentleybear.abracadabra.machine.Machines;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** The Forger's recipes: a fluid, a molten metal, up to three ingredients, and the power and time they take. */
final class ForgingCategory extends AbstractRecipeCategory<RecipeHolder<ForgingRecipe>> {

    private static final int INGREDIENTS_X = 41;
    static final int TEXT = 0xFF404040;

    ForgingCategory(IGuiHelper gui) {
        super(AbracadabraJeiPlugin.FORGING.get(), Component.translatable("jei.abracadabra.forging"),
                gui.createDrawableItemLike(Machines.block(MachineType.FORGER)), 156, 40);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<ForgingRecipe> holder, IFocusGroup focuses) {
        ForgingRecipe recipe = holder.value();
        // Next to the ingredients.
        recipe.fluid().ifPresent(fluid -> addFluid(builder, fluid, recipe.molten().isPresent() ? 1 : 19));
        recipe.molten().ifPresent(molten -> addFluid(builder, molten, 19));
        for (int i = 0; i < ForgingRecipe.MAX_INGREDIENTS; i++) {
            var slot = builder.addInputSlot(INGREDIENTS_X + 18 * i, 6).setStandardSlotBackground();
            if (i >= recipe.ingredients().size()) continue;
            var ingredient = recipe.ingredients().get(i);
            slot.addItemStacks(ingredient.ingredient().items().map(item -> new ItemStack(item, ingredient.count())).toList());
        }
        builder.addOutputSlot(135, 6).setOutputSlotBackground().add(recipe.result().create());
    }

    private static void addFluid(IRecipeLayoutBuilder builder, SizedFluidIngredient fluid, int x) {
        var fluids = fluid.ingredient().fluids().stream().map(type -> new FluidStack(type, fluid.amount())).toList();
        // Only drawn, so the button that moves the ingredients doesn't look for it in the inventory. The invisible one is for looking up uses.
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, x, 6).setStandardSlotBackground().setFluidRenderer(fluid.amount(), false, 16, 16)
                .addIngredients(NeoForgeTypes.FLUID_STACK, fluids);
        builder.addInvisibleIngredients(RecipeIngredientRole.INPUT).addIngredients(NeoForgeTypes.FLUID_STACK, fluids);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<ForgingRecipe> holder, IFocusGroup focuses) {
        ForgingRecipe recipe = holder.value();
        builder.addAnimatedRecipeArrowWidget(recipe.time()).setPosition(101, 6);
        builder.addText(Component.translatable("screen.abracadabra.forger.cost", NumberFormat.getInstance().format(recipe.energy()), (recipe.time() + 19) / 20),
                getWidth(), 10).setPosition(0, 30).setTextAlignment(HorizontalAlignment.CENTER).setColor(TEXT);
    }
}
