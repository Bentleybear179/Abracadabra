package net.bentleybear.abracadabra.compat.jei;

import java.util.List;
import java.util.Locale;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.machine.Foundry;
import net.bentleybear.abracadabra.machine.MachineType;
import net.bentleybear.abracadabra.machine.Machines;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import net.neoforged.neoforge.fluids.FluidStack;

/** What the Foundry melts. */
final class FoundryCategory extends AbstractRecipeCategory<FoundryCategory.Work> {

    /** One shape of a metal. */
    record Work(Foundry.Metal metal, Foundry.Form form) {
    }

    static List<Work> all() {
        return Foundry.metals().stream().flatMap(metal -> metal.items().keySet().stream().filter(form -> form.melts() && !metal.items().get(form).isEmpty())
                .map(form -> new Work(metal, form))).toList();
    }

    FoundryCategory(IRecipeType<Work> type, IGuiHelper gui) {
        super(type, Component.translatable("jei.abracadabra." + type.getUid().getPath()), gui.createDrawableItemLike(Machines.block(MachineType.FOUNDRY)), 140, 40);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Work work, IFocusGroup focuses) {
        var items = work.metal().items().get(work.form());
        int amount = work.metal().amount(work.form());
        builder.addInputSlot(30, 6).setStandardSlotBackground().addItemStacks(items.stream().map(ItemStack::new).toList());
        builder.addOutputSlot(92, 6).setOutputSlotBackground().setFluidRenderer(amount, false, 16, 16)
                .addIngredients(NeoForgeTypes.FLUID_STACK, List.of(new FluidStack(work.metal().fluids().getFirst(), amount)));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Work work, IFocusGroup focuses) {
        boolean soul = work.metal().needsSoulLava();
        int time = Math.ceilDiv(work.form().time, soul ? Foundry.SOUL_LAVA_SPEED : 1);
        builder.addAnimatedRecipeArrowWidget(time).setPosition(56, 6);
        builder.addText(Component.translatable("jei.abracadabra.foundry_melting." + (soul ? "soul_time" : "time"), Foundry.seconds(time)),
                getWidth(), 10).setPosition(0, 30).setTextAlignment(HorizontalAlignment.CENTER).setColor(ForgingCategory.TEXT);
    }

    /** For bookmarks. The slash tells that there is no such recipe in the game. */
    @Override
    public Identifier getIdentifier(Work work) {
        return getRecipeType().getUid().withPath(path -> "/" + path + "/" + work.metal().name() + "/" + work.form().name().toLowerCase(Locale.ROOT));
    }
}
