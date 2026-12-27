package net.bentleybear.abracadabra.casting;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.bentleybear.abracadabra.machine.Foundry;

import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;

/**
 * Something poured over an item in the Casting Basin. In a data pack:
 *
 * <pre>
 * {
 *   "type": "abracadabra:casting",
 *   "ingredient": "abracadabra:sand_1x",
 *   "metal": "iron",
 *   "amount": 810,
 *   "result": { "id": "geore:budding_iron" },
 *   "time": 240
 * }
 * </pre>
 *
 * {@code metal} is one the {@link Foundry} knows, from whatever mod; without it the recipe does nothing. {@code fluid}
 * in its place takes a fluid ingredient. {@code time} is how many ticks it cools.
 */
public record CastingRecipe(Ingredient ingredient, Optional<String> metal, Optional<FluidIngredient> fluid, int amount, ItemStackTemplate result,
                            int time) implements Recipe<CastingRecipe.Input> {

    public static final int MAX_AMOUNT = 8000;

    /** The fluid counts in any amount. */
    public record Input(ItemStack item, Fluid fluid) implements RecipeInput {

        @Override
        public ItemStack getItem(int index) {
            return item;
        }

        @Override
        public int size() {
            return 1;
        }
    }

    public static final MapCodec<CastingRecipe> CODEC = RecordCodecBuilder.<CastingRecipe>mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(CastingRecipe::ingredient),
            Codec.STRING.optionalFieldOf("metal").forGetter(CastingRecipe::metal),
            FluidIngredient.CODEC.optionalFieldOf("fluid").forGetter(CastingRecipe::fluid),
            Codec.intRange(1, MAX_AMOUNT).optionalFieldOf("amount", 810).forGetter(CastingRecipe::amount),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CastingRecipe::result),
            Codec.intRange(1, Short.MAX_VALUE).optionalFieldOf("time", 240).forGetter(CastingRecipe::time)
    ).apply(instance, CastingRecipe::new)).validate(recipe -> recipe.metal.isPresent() != recipe.fluid.isPresent() ? DataResult.success(recipe)
            : DataResult.error(() -> "A casting recipe needs either a metal or a fluid"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CastingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, CastingRecipe::ingredient,
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8), CastingRecipe::metal,
            FluidIngredient.OPTIONAL_STREAM_CODEC, CastingRecipe::fluid,
            ByteBufCodecs.VAR_INT, CastingRecipe::amount,
            ItemStackTemplate.STREAM_CODEC, CastingRecipe::result,
            ByteBufCodecs.VAR_INT, CastingRecipe::time,
            CastingRecipe::new);

    /** Everything that can be poured, or nothing if no mod has the metal molten. */
    public List<Fluid> fluids() {
        return fluid.map(ingredient -> ingredient.fluids().stream().map(Holder::value).toList())
                .orElseGet(() -> Foundry.metals().stream().filter(found -> found.name().equals(metal.orElseThrow())).findFirst().map(Foundry.Metal::fluids).orElse(List.of()));
    }

    boolean takes(Fluid poured) {
        return fluid.map(ingredient -> ingredient.test(new FluidStack(poured, amount))).orElseGet(() -> fluids().contains(poured));
    }

    @Override
    public boolean matches(Input input, Level level) {
        return ingredient.test(input.item()) && takes(input.fluid());
    }

    @Override
    public ItemStack assemble(Input input) {
        return result.create();
    }

    // It isn't in the recipe book.

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    @Override
    public RecipeSerializer<CastingRecipe> getSerializer() {
        return Casting.SERIALIZER.get();
    }

    @Override
    public RecipeType<CastingRecipe> getType() {
        return Casting.RECIPE.get();
    }
}
