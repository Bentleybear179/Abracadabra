package net.bentleybear.abracadabra.compat.jei;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.casting.CastShape;
import net.bentleybear.abracadabra.casting.CastingBlock;
import net.bentleybear.abracadabra.client.ForgerRecipes;
import net.bentleybear.abracadabra.machine.Foundry;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.neoforge.fluids.FluidStack;

import org.jspecify.annotations.Nullable;

/** What the Casting Table makes, or the Casting Basin. */
final class CastingCategory extends AbstractRecipeCategory<CastingCategory.Cast> {

    private static final int SHAPE_X = 8;

    /** {@code poured} over an item, if {@code over} has any, in a basin or, with a {@code shape}, on a table. */
    record Cast(String id, @Nullable CastShape shape, List<ItemStack> over, List<Fluid> poured, int amount, ItemStack result, int time) {
    }

    /** For the table or the basin. The metals first, then the recipes that a mod has molten metal for. */
    static List<Cast> all(boolean basin) {
        List<Cast> all = new ArrayList<>();
        for (Foundry.Metal metal : Foundry.metals()) {
            if (basin) {
                add(all, metal, Foundry.Form.BLOCK, null);
            } else {
                for (CastShape shape : CastShape.values()) if (shape != CastShape.BLANK) add(all, metal, shape.form(metal), shape);
            }
        }
        if (!basin) return all;
        for (var holder : ForgerRecipes.casting) {
            var recipe = holder.value();
            Identifier id = holder.id().identifier();
            if (!recipe.fluids().isEmpty()) {
                all.add(new Cast(id.getNamespace() + "/" + id.getPath(), null, recipe.ingredient().items().map(ItemStack::new).toList(), recipe.fluids(),
                        recipe.amount(), recipe.result().create(), recipe.time()));
            }
        }
        return all;
    }

    private static void add(List<Cast> all, Foundry.Metal metal, Foundry.@Nullable Form form, @Nullable CastShape shape) {
        if (form == null || metal.items().get(form).isEmpty()) return;
        all.add(new Cast(metal.name() + "/" + form.name().toLowerCase(Locale.ROOT), shape, List.of(), metal.fluids(),
                metal.amount(form), new ItemStack(metal.items().get(form).getFirst()), form.time));
    }

    private final Map<CastShape, IDrawable> shapes = new EnumMap<>(CastShape.class);

    CastingCategory(IRecipeType<Cast> type, CastingBlock block, IGuiHelper gui) {
        super(type, block.getName(), gui.createDrawableItemLike(block), 140, 40);
        for (CastShape shape : CastShape.values()) {
            shapes.put(shape, gui.drawableBuilder(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/block/cast_" + shape.getSerializedName() + ".png"), 0, 0, 16, 16)
                    .setTextureSize(16, 16).build());
        }
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Cast cast, IFocusGroup focuses) {
        builder.addInputSlot(cast.over().isEmpty() ? 30 : 12, 6).setStandardSlotBackground().setFluidRenderer(cast.amount(), false, 16, 16)
                .addIngredients(NeoForgeTypes.FLUID_STACK, cast.poured().stream().map(fluid -> new FluidStack(fluid, cast.amount())).toList());
        if (!cast.over().isEmpty()) builder.addInputSlot(30, 6).setStandardSlotBackground().addItemStacks(cast.over());
        builder.addOutputSlot(92, 6).setOutputSlotBackground().add(cast.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Cast cast, IFocusGroup focuses) {
        // Which cast the table needs.
        if (cast.shape() != null) builder.addDrawableWidget(shapes.get(cast.shape())).setPosition(SHAPE_X, 6);
        builder.addAnimatedRecipeArrowWidget(cast.time()).setPosition(56, 6);
        builder.addText(Component.translatable("jei.abracadabra.casting.cools", Foundry.seconds(cast.time())), getWidth(), 10).setPosition(0, 30)
                .setTextAlignment(HorizontalAlignment.CENTER).setColor(ForgingCategory.TEXT);
    }

    /** The name of the cast. */
    @Override
    public void getTooltip(ITooltipBuilder tooltip, Cast cast, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (cast.shape() != null && mouseX >= SHAPE_X && mouseX < SHAPE_X + 16 && mouseY >= 6 && mouseY < 22) tooltip.add(cast.shape().description());
    }

    /** For bookmarks. The slash tells that there is no such recipe in the game. */
    @Override
    public Identifier getIdentifier(Cast cast) {
        return getRecipeType().getUid().withPath(path -> "/" + path + "/" + cast.id());
    }
}
