package net.bentleybear.abracadabra.compat.jei;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.recipe.types.IRecipeType;

import net.bentleybear.abracadabra.machine.ForgingRecipe;
import net.bentleybear.abracadabra.machine.MachineMenu;
import net.bentleybear.abracadabra.machine.MachineType;
import net.bentleybear.abracadabra.machine.Machines;

import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.RecipeHolder;

/** JEI's button that puts a recipe's ingredients in the Forger. */
record ForgerTransfer(IRecipeTransferHandlerHelper helper) implements IRecipeTransferInfo<MachineMenu, RecipeHolder<ForgingRecipe>> {

    @Override
    public Class<? extends MachineMenu> getContainerClass() {
        return MachineMenu.class;
    }

    @Override
    public Optional<MenuType<MachineMenu>> getMenuType() {
        return Optional.of(Machines.MENU.get());
    }

    @Override
    public IRecipeType<RecipeHolder<ForgingRecipe>> getRecipeType() {
        return AbracadabraJeiPlugin.FORGING.get();
    }

    /** All machines share a menu. */
    @Override
    public boolean canHandle(MachineMenu menu, RecipeHolder<ForgingRecipe> recipe) {
        return menu.type == MachineType.FORGER;
    }

    @Override
    public IRecipeTransferError getHandlingError(MachineMenu menu, RecipeHolder<ForgingRecipe> recipe) {
        return helper.createUserErrorWithTooltip(Component.translatable("jei.abracadabra.not_a_forger"));
    }

    /** A slot for each ingredient. The Forger wants each item in one slot only, so what is there already stays in its slot. */
    @Override
    public List<Slot> getRecipeSlots(MachineMenu menu, RecipeHolder<ForgingRecipe> recipe) {
        List<Slot> free = new ArrayList<>(menu.slots.subList(0, ForgingRecipe.MAX_INGREDIENTS));
        Slot[] slots = new Slot[ForgingRecipe.MAX_INGREDIENTS];
        var ingredients = recipe.value().ingredients();
        for (int i = 0; i < ingredients.size(); i++) {
            var ingredient = ingredients.get(i).ingredient();
            slots[i] = free.stream().filter(slot -> ingredient.test(slot.getItem())).findFirst().orElse(null);
            free.remove(slots[i]);
        }
        for (int i = 0; i < slots.length; i++) if (slots[i] == null) slots[i] = free.removeFirst();
        return Arrays.asList(slots);
    }

    @Override
    public List<Slot> getInventorySlots(MachineMenu menu, RecipeHolder<ForgingRecipe> recipe) {
        return menu.slots.subList(menu.slots.size() - 36, menu.slots.size());
    }
}
