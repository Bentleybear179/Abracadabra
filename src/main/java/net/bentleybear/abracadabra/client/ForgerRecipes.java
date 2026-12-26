package net.bentleybear.abracadabra.client;

import java.util.Comparator;
import java.util.List;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.machine.ForgingRecipe;
import net.bentleybear.abracadabra.machine.Machines;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeHolder;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

/** The Forger's recipes, as the server sent them. */
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
final class ForgerRecipes {

    private ForgerRecipes() {
    }

    /** This mod's own first, then by id. */
    static List<ForgingRecipe> all = List.of();

    @SubscribeEvent
    static void onRecipesReceived(RecipesReceivedEvent event) {
        if (!event.getRecipeTypes().contains(Machines.FORGING.get())) return;
        all = event.getRecipeMap().byType(Machines.FORGING.get()).stream()
                .sorted(Comparator.comparing((RecipeHolder<ForgingRecipe> holder) ->
                                !BuiltInRegistries.ITEM.getKey(holder.value().result().item().value()).getNamespace().equals(Abracadabra.MODID))
                        .thenComparing(holder -> holder.id().identifier().toString()))
                .map(RecipeHolder::value)
                .toList();
    }
}
