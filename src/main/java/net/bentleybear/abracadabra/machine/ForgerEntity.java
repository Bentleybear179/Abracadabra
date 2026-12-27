package net.bentleybear.abracadabra.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import net.neoforged.neoforge.transfer.fluid.FluidResource;

import org.jspecify.annotations.Nullable;

/** Uses power to make {@link ForgingRecipe}s, such as budding crystals. */
class ForgerEntity extends ProcessingEntity {

    static final int OUTPUT = ForgingRecipe.MAX_INGREDIENTS;

    /** What it is making. */
    private @Nullable ResourceKey<Recipe<?>> recipe;

    ForgerEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Only ingredients go in, and each only into one slot, so a hopper can't fill all three with the same thing. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot >= OUTPUT) return super.canPlaceItem(slot, stack);
        if (!(level instanceof ServerLevel server)) return false;
        for (int i = 0; i < OUTPUT; i++) {
            if (i != slot && ItemStack.isSameItemSameComponents(getItem(i), stack)) return false;
        }
        return server.recipeAccess().recipeMap().byType(Machines.FORGING.get()).stream().anyMatch(holder -> holder.value().uses(stack));
    }

    /** Only what some recipe needs. The tank for molten metal takes any, see {@link #MOLTEN_FLUIDS}. */
    @Override
    protected boolean acceptsFluid(FluidResource resource) {
        return !(level instanceof ServerLevel server) || server.recipeAccess().recipeMap().byType(Machines.FORGING.get()).stream()
                .anyMatch(holder -> holder.value().uses(resource.toStack(1)));
    }

    @Override
    protected void process(ServerLevel level) {
        var input = new ForgingRecipe.Input(getItems().subList(0, OUTPUT), stored(tank), stored(moltenTank));
        RecipeHolder<ForgingRecipe> found = input.isEmpty() ? null
                : level.recipeAccess().getRecipeFor(Machines.FORGING.get(), input, level, recipe).orElse(null);
        if (found == null) {
            recipe = null;
            stop();
            return;
        }
        ForgingRecipe making = found.value();
        if (!found.id().equals(recipe) || progress >= making.time()) progress = 0;
        recipe = found.id();
        time = making.time();
        ItemStack made = making.assemble(input);
        if (!isActive() || !fits(made) || !advance(making.energy())) return;

        int[] slots = making.slots(input);
        for (int i = 0; i < slots.length; i++) getItem(slots[i]).shrink(making.ingredients().get(i).count());
        making.fluid().ifPresent(fluid -> use(tank, fluid.amount()));
        making.molten().ifPresent(molten -> use(moltenTank, molten.amount()));
        putOut(made);
        level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.4F, 1.4F);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("forging", Identifier.CODEC, recipe == null ? null : recipe.identifier());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        recipe = input.read("forging", Identifier.CODEC).map(id -> ResourceKey.create(Registries.RECIPE, id)).orElse(null);
    }
}
