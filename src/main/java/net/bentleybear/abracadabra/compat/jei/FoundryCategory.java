package net.bentleybear.abracadabra.compat.jei;

import java.text.NumberFormat;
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
import net.minecraft.world.level.material.Fluid;

import net.neoforged.neoforge.fluids.FluidStack;

/** What the Foundry melts, or what it casts. */
final class FoundryCategory extends AbstractRecipeCategory<FoundryCategory.Work> {

    /** One shape of a metal, melted or cast. */
    record Work(Foundry.Metal metal, Foundry.Form form) {
    }

    /** Everything it melts, or can cast. */
    static List<Work> all(boolean casting) {
        return Foundry.metals().stream().flatMap(metal -> metal.items().keySet().stream().filter(form -> !metal.items().get(form).isEmpty())
                .filter(form -> !casting || form.ordinal() <= Foundry.Form.NUGGET.ordinal()).map(form -> new Work(metal, form))).toList();
    }

    private final boolean casting;

    FoundryCategory(IRecipeType<Work> type, boolean casting, IGuiHelper gui) {
        super(type, Component.translatable("jei.abracadabra." + type.getUid().getPath()), gui.createDrawableItemLike(Machines.block(MachineType.FOUNDRY)), 120, 40);
        this.casting = casting;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Work work, IFocusGroup focuses) {
        var items = work.metal().items().get(work.form());
        var fluids = work.metal().fluids();
        int amount = work.form().amount;
        if (casting) {
            builder.addInputSlot(20, 6).setStandardSlotBackground().setFluidRenderer(amount, false, 16, 16)
                    .addIngredients(NeoForgeTypes.FLUID_STACK, stacks(fluids, amount));
            builder.addOutputSlot(82, 6).setOutputSlotBackground().add(new ItemStack(items.getFirst()));
        } else {
            builder.addInputSlot(20, 6).setStandardSlotBackground().addItemStacks(items.stream().map(ItemStack::new).toList());
            builder.addOutputSlot(82, 6).setOutputSlotBackground().setFluidRenderer(amount, false, 16, 16)
                    .addIngredients(NeoForgeTypes.FLUID_STACK, stacks(fluids.subList(0, 1), amount));
        }
    }

    private static List<FluidStack> stacks(List<Fluid> fluids, int amount) {
        return fluids.stream().map(fluid -> new FluidStack(fluid, amount)).toList();
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Work work, IFocusGroup focuses) {
        var form = work.form();
        builder.addAnimatedRecipeArrowWidget(form.time).setPosition(46, 6);
        builder.addText(Component.translatable("screen.abracadabra.forger.cost", NumberFormat.getInstance().format(form.energy()), form.seconds()),
                getWidth(), 10).setPosition(0, 30).setTextAlignment(HorizontalAlignment.CENTER).setColor(ForgingCategory.TEXT);
    }

    /** For bookmarks. The slash tells that there is no such recipe in the game. */
    @Override
    public Identifier getIdentifier(Work work) {
        return getRecipeType().getUid().withPath(path -> "/" + path + "/" + work.metal().name() + "/" + work.form().name().toLowerCase(Locale.ROOT));
    }
}
