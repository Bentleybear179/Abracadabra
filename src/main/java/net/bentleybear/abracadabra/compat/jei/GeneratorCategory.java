package net.bentleybear.abracadabra.compat.jei;

import java.text.NumberFormat;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.VerticalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.furnace.Augment;
import net.bentleybear.abracadabra.furnace.Furnaces;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** What a furnace with a generator and another augment burns, and the power it makes from it. */
final class GeneratorCategory extends AbstractRecipeCategory<GeneratorCategory.Fuel> {

    record Fuel(ItemStack item, int power) {}

    GeneratorCategory(IRecipeType<Fuel> type, Augment augment, IGuiHelper gui) {
        super(type, Component.translatable("jei.abracadabra." + type.getUid().getPath()), gui.createDrawableItemLike(Furnaces.augment(augment)), 100, 34);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Fuel fuel, IFocusGroup focuses) {
        builder.addInputSlot(1, 17).setStandardSlotBackground().add(fuel.item());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Fuel fuel, IFocusGroup focuses) {
        builder.addAnimatedRecipeFlameWidget(200).setPosition(1, 0);
        builder.addText(Component.translatable("jei.abracadabra.power", NumberFormat.getInstance().format(fuel.power())), getWidth() - 24, getHeight())
                .setPosition(24, 0).setTextAlignment(VerticalAlignment.CENTER).setColor(ForgingCategory.TEXT);
    }

    /** For bookmarks. */
    @Override
    public Identifier getIdentifier(Fuel fuel) {
        Identifier item = BuiltInRegistries.ITEM.getKey(fuel.item().getItem());
        // The slash tells that there is no such recipe in the game.
        return getRecipeType().getUid().withPath(path -> "/" + path + "/" + item.getNamespace() + "/" + item.getPath());
    }
}
