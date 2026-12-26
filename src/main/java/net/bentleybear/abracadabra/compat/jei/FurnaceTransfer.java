package net.bentleybear.abracadabra.compat.jei;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.furnace.Augment;
import net.bentleybear.abracadabra.furnace.FurnaceMenu;
import net.bentleybear.abracadabra.furnace.Furnaces;
import net.bentleybear.abracadabra.furnace.TierFurnaceEntity;
import net.bentleybear.abracadabra.furnace.TierFurnaceEntity.Mode;

import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import org.jspecify.annotations.Nullable;

/** JEI's button that puts something in a furnace. It tells which augment the recipe needs if it's the wrong one. */
record FurnaceTransfer<R>(IRecipeTransferHandlerHelper helper, IRecipeType<R> type, Use use, @Nullable Augment recipes) implements IRecipeTransferInfo<FurnaceMenu, R> {

    enum Use {
        SMELT, FUEL, GENERATOR
    }

    @Override
    public Class<? extends FurnaceMenu> getContainerClass() {
        return FurnaceMenu.class;
    }

    @Override
    public Optional<MenuType<FurnaceMenu>> getMenuType() {
        return Optional.of(Furnaces.MENU.get());
    }

    @Override
    public IRecipeType<R> getRecipeType() {
        return type;
    }

    private @Nullable String problem(FurnaceMenu menu) {
        Mode mode = menu.mode();
        // Generators without another augment burn what furnaces do.
        if (use == Use.SMELT && mode == Mode.GENERATOR || use == Use.FUEL && mode == Mode.GENERATOR && recipes != null) return "furnace";
        if (use == Use.FUEL && mode == Mode.FACTORY) return "fuel";
        if (use == Use.GENERATOR && mode != Mode.GENERATOR) return "generator";
        if (menu.recipes() == recipes) return null;
        return recipes == null ? "none" : recipes.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean canHandle(FurnaceMenu menu, R recipe) {
        return problem(menu) == null;
    }

    @Override
    public IRecipeTransferError getHandlingError(FurnaceMenu menu, R recipe) {
        return helper.createUserErrorWithTooltip(Component.translatable("jei.abracadabra.wrong_furnace." + problem(menu)));
    }

    @Override
    public List<Slot> getRecipeSlots(FurnaceMenu menu, R recipe) {
        if (menu.mode() == Mode.GENERATOR) return List.of(menu.slots.get(TierFurnaceEntity.GENERATOR_FUEL));
        if (use == Use.FUEL) return List.of(menu.slots.get(TierFurnaceEntity.FUEL));
        if (menu.mode() == Mode.FURNACE) {
            Slot input = menu.slots.get(TierFurnaceEntity.INPUT);
            // JEI shows a bucket in the fuel slot for a wet sponge.
            return wetSponge(recipe) ? List.of(input, menu.slots.get(TierFurnaceEntity.FUEL)) : List.of(input);
        }
        // An empty slot of the factory, or else the first.
        List<Slot> inputs = menu.slots.subList(TierFurnaceEntity.FACTORY_INPUT, TierFurnaceEntity.FACTORY_OUTPUT).stream().filter(slot -> menu.hasSlot(slot.index)).toList();
        Slot input = inputs.stream().filter(slot -> !slot.hasItem()).findFirst().orElse(inputs.getFirst());
        return wetSponge(recipe) ? inputs : List.of(input);
    }

    private static boolean wetSponge(Object recipe) {
        return recipe instanceof RecipeHolder<?> holder && holder.value() instanceof AbstractCookingRecipe cooking
                && cooking.input().test(new ItemStack(Items.WET_SPONGE));
    }

    @Override
    public List<Slot> getInventorySlots(FurnaceMenu menu, R recipe) {
        return menu.slots.subList(TierFurnaceEntity.SLOTS, menu.slots.size());
    }
}
