package net.bentleybear.abracadabra.compat.jei;

import java.util.ArrayList;
import java.util.List;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.fluid.Immersion;
import net.bentleybear.abracadabra.fluid.ModFluids;
import net.bentleybear.abracadabra.gadget.Gadgets;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import net.neoforged.neoforge.fluids.FluidStack;

/** What happens without a machine: items that change in a fluid, and fluids that meet. */
final class InWorldCategory extends AbstractRecipeCategory<InWorldCategory.Change> {

    private static final int BUCKET = 1000;

    /** An ItemStack or, for a fluid, everything it can be. */
    record Part(ItemStack item, List<Fluid> fluids) {

        static Part of(ItemStack item) {
            return new Part(item, List.of());
        }

        static Part of(ItemLike item) {
            return of(new ItemStack(item));
        }

        static Part of(Fluid fluid) {
            return new Part(ItemStack.EMPTY, List.of(fluid));
        }

        void addTo(IRecipeSlotBuilder slot) {
            if (fluids.isEmpty()) {
                slot.add(item);
            } else {
                slot.setFluidRenderer(BUCKET, false, 16, 16)
                        .addIngredients(NeoForgeTypes.FLUID_STACK, fluids.stream().map(fluid -> new FluidStack(fluid, BUCKET)).toList());
            }
        }
    }

    /** {@code how} is the end of the key of the text. */
    record Change(String id, String how, Part first, Part second, List<Part> results) {
    }

    static List<Change> all() {
        List<Change> all = new ArrayList<>();
        for (Immersion immersion : Immersion.all()) {
            List<Fluid> fluids = BuiltInRegistries.FLUID.stream()
                    .filter(fluid -> fluid.defaultFluidState().is(immersion.fluid()) && fluid.defaultFluidState().isSource()).toList();
            if (fluids.isEmpty()) continue;
            List<Part> results = new ArrayList<>();
            if (immersion.result() != null) results.add(Part.of(immersion.result()));
            if (immersion.left() != null) results.add(Part.of(immersion.left().fluid().get()));
            all.add(new Change("immersion/" + BuiltInRegistries.ITEM.getKey(immersion.item()).getPath(), "drop", Part.of(immersion.item()),
                    new Part(ItemStack.EMPTY, fluids), results));
        }
        ItemStack worn = new ItemStack(Gadgets.BLAZEJET_WAND.get());
        worn.setDamageValue(worn.getMaxDamage() * 3 / 4);
        all.add(new Change("blazejet_wand", "repair", Part.of(worn), Part.of(Fluids.LAVA), List.of(Part.of(Gadgets.BLAZEJET_WAND.get()), Part.of(Items.OBSIDIAN))));
        Part soulLava = Part.of(ModFluids.SOUL_LAVA.fluid().get());
        all.add(new Change("gilded_blackstone", "source", soulLava, Part.of(Fluids.LAVA), List.of(Part.of(Items.GILDED_BLACKSTONE))));
        all.add(new Change("blackstone", "flowing", soulLava, Part.of(Fluids.LAVA), List.of(Part.of(Items.BLACKSTONE))));
        all.add(new Change("crying_obsidian", "source", soulLava, Part.of(Fluids.WATER), List.of(Part.of(Items.CRYING_OBSIDIAN))));
        all.add(new Change("obsidian", "flowing", soulLava, Part.of(Fluids.WATER), List.of(Part.of(Items.OBSIDIAN))));
        return all;
    }

    InWorldCategory(IRecipeType<Change> type, IGuiHelper gui) {
        super(type, Component.translatable("jei.abracadabra.in_world"), gui.createDrawableItemLike(Items.GRASS_BLOCK), 162, 40);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Change change, IFocusGroup focuses) {
        change.first().addTo(builder.addInputSlot(18, 6).setStandardSlotBackground());
        change.second().addTo(builder.addInputSlot(55, 6).setStandardSlotBackground());
        int x = 108;
        for (Part result : change.results()) {
            result.addTo(builder.addOutputSlot(x, 6).setStandardSlotBackground());
            x += 20;
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Change change, IFocusGroup focuses) {
        builder.addRecipePlusSignWidget().setPosition(38, 8);
        builder.addRecipeArrowWidget().setPosition(78, 6);
        // Which of the two fluids it depends on.
        Component fluid = new FluidStack(change.second().fluids().getFirst(), BUCKET).getHoverName();
        builder.addText(Component.translatable("jei.abracadabra.in_world." + change.how(), fluid), getWidth(), 10).setPosition(0, 30)
                .setTextAlignment(HorizontalAlignment.CENTER).setColor(ForgingCategory.TEXT);
    }

    /** For bookmarks. The slash tells that there is no such recipe in the game. */
    @Override
    public Identifier getIdentifier(Change change) {
        return getRecipeType().getUid().withPath(path -> "/" + path + "/" + change.id());
    }
}
