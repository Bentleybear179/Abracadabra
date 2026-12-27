package net.bentleybear.abracadabra.client;

import java.util.Comparator;
import java.util.List;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.casting.Casting;
import net.bentleybear.abracadabra.casting.CastingRecipe;
import net.bentleybear.abracadabra.machine.ForgingRecipe;
import net.bentleybear.abracadabra.machine.Machines;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeHolder;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

/** The Forger's recipes, and the Casting Basin's, as the server sent them. */
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public final class ForgerRecipes {

    private ForgerRecipes() {
    }

    /** This mod's own first, then by id. */
    public static List<RecipeHolder<ForgingRecipe>> all = List.of();

    public static List<RecipeHolder<CastingRecipe>> casting = List.of();

    @SubscribeEvent
    static void onRecipesReceived(RecipesReceivedEvent event) {
        if (event.getRecipeTypes().contains(Casting.RECIPE.get())) {
            casting = event.getRecipeMap().byType(Casting.RECIPE.get()).stream().sorted(Comparator.comparing(holder -> holder.id().identifier().toString())).toList();
        }
        if (!event.getRecipeTypes().contains(Machines.FORGING.get())) return;
        all = event.getRecipeMap().byType(Machines.FORGING.get()).stream()
                .sorted(Comparator.comparing((RecipeHolder<ForgingRecipe> holder) ->
                                !BuiltInRegistries.ITEM.getKey(holder.value().result().item().value()).getNamespace().equals(Abracadabra.MODID))
                        .thenComparing(holder -> holder.id().identifier().toString()))
                .toList();
    }
}
