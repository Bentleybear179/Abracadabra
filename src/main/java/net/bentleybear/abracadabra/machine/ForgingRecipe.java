package net.bentleybear.abracadabra.machine;

import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import com.mojang.serialization.DataResult;
import java.util.Optional;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import net.neoforged.neoforge.common.crafting.SizedIngredient;

import org.jspecify.annotations.Nullable;

/**
 * A recipe of the Forger: one to three ingredients, in any slots, maybe a fluid and a molten metal, and what they become. {@code energy}
 * is the FE it takes in all, {@code time} the ticks and the fluid's {@code amount} the millibuckets. In a data pack:
 *
 * <pre>
 * {
 *   "type": "abracadabra:forging",
 *   "ingredients": [
 *     { "ingredient": "minecraft:amethyst_block", "count": 4 },
 *     { "ingredient": "#c:gems/diamond" }
 *   ],
 *   "fluid": { "ingredient": "#c:experience", "amount": 1000 },
 *   "molten": { "ingredient": "abracadabra:molten_vibranium", "amount": 500 },
 *   "result": { "id": "minecraft:budding_amethyst", "count": 1 },
 *   "energy": 100000,
 *   "time": 200
 * }
 * </pre>
 *
 * The two fluids have a tank each. What is in the fluid tag {@code abracadabra:molten} only goes with "molten", and
 * anything else only with "fluid".
 */
public record ForgingRecipe(List<SizedIngredient> ingredients, Optional<SizedFluidIngredient> fluid, Optional<SizedFluidIngredient> molten,
                            ItemStackTemplate result, int energy, int time) implements Recipe<ForgingRecipe.Input> {

    public static final int MAX_INGREDIENTS = 3;

    /** The items in the input slots, empty ones included, and what is in the tanks. */
    public record Input(List<ItemStack> items, FluidStack fluid, FluidStack molten) implements RecipeInput {

        @Override
        public ItemStack getItem(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    private static final Codec<SizedFluidIngredient> FLUID_CODEC = SizedFluidIngredient.CODEC.validate(fluid -> fluid.amount() <= MachineBlockEntity.TANK_CAPACITY
            ? DataResult.success(fluid) : DataResult.error(() -> "The Forger only holds " + MachineBlockEntity.TANK_CAPACITY + " mB"));

    public static final MapCodec<ForgingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.listOf(1, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(ForgingRecipe::ingredients),
            FLUID_CODEC.optionalFieldOf("fluid").forGetter(ForgingRecipe::fluid),
            FLUID_CODEC.optionalFieldOf("molten").forGetter(ForgingRecipe::molten),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(ForgingRecipe::result),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("energy", 100_000).forGetter(ForgingRecipe::energy),
            // The screen gets it as a short.
            Codec.intRange(1, Short.MAX_VALUE).optionalFieldOf("time", 200).forGetter(ForgingRecipe::time)
    ).apply(instance, ForgingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ForgingRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_INGREDIENTS)), ForgingRecipe::ingredients,
            ByteBufCodecs.optional(SizedFluidIngredient.STREAM_CODEC), ForgingRecipe::fluid,
            ByteBufCodecs.optional(SizedFluidIngredient.STREAM_CODEC), ForgingRecipe::molten,
            ItemStackTemplate.STREAM_CODEC, ForgingRecipe::result,
            ByteBufCodecs.VAR_INT, ForgingRecipe::energy,
            ByteBufCodecs.VAR_INT, ForgingRecipe::time,
            ForgingRecipe::new);

    /** Which slot each ingredient comes from, or null if they aren't all there or something else is too. */
    int @Nullable [] slots(Input input) {
        if (input.items().stream().filter(stack -> !stack.isEmpty()).count() != ingredients.size()) return null;
        if (fluid.isPresent() && !fluid.get().test(input.fluid())) return null;
        if (molten.isPresent() && !molten.get().test(input.molten())) return null;
        int[] slots = new int[ingredients.size()];
        return assign(input, slots, 0) ? slots : null;
    }

    private boolean assign(Input input, int[] slots, int next) {
        if (next == slots.length) return true;
        for (int slot = 0; slot < input.size(); slot++) {
            boolean used = false;
            for (int i = 0; i < next; i++) used |= slots[i] == slot;
            if (used || !ingredients.get(next).test(input.getItem(slot))) continue;
            slots[next] = slot;
            if (assign(input, slots, next + 1)) return true;
        }
        return false;
    }

    /** Whether an item, in any amount, is part of this. */
    boolean uses(ItemStack stack) {
        return ingredients.stream().anyMatch(ingredient -> ingredient.ingredient().test(stack));
    }

    /** Whether a fluid that isn't molten metal, in any amount, is part of this. */
    boolean uses(FluidStack stack) {
        return fluid.isPresent() && fluid.get().ingredient().test(stack);
    }

    @Override
    public boolean matches(Input input, Level level) {
        return slots(input) != null;
    }

    @Override
    public ItemStack assemble(Input input) {
        return result.create();
    }

    // It isn't in the recipe book: the Forger's screen shows its recipes.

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
    public RecipeSerializer<ForgingRecipe> getSerializer() {
        return Machines.FORGING_SERIALIZER.get();
    }

    @Override
    public RecipeType<ForgingRecipe> getType() {
        return Machines.FORGING.get();
    }
}
