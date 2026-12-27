package net.bentleybear.abracadabra.machine;

import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jspecify.annotations.Nullable;

/** Uses power to make {@link ForgingRecipe}s, such as budding crystals. */
class ForgerEntity extends MachineBlockEntity {

    static final int OUTPUT = ForgingRecipe.MAX_INGREDIENTS;

    /** What it is making. */
    private @Nullable ResourceKey<Recipe<?>> recipe;
    private int progress;
    private int time;
    /** Power used in the last tick; 0 if it stood still. */
    private int using;

    ForgerEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected int status() {
        return progress << 16 | time;
    }

    @Override
    protected int power() {
        return Math.min(using, 0xFFFF);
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
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= OUTPUT && super.canTakeItemThroughFace(slot, stack, side);
    }

    @Override
    protected void tick(ServerLevel level) {
        using = 0;
        forge(level);
        updateFront(level, using > 0);
    }

    /** The molten metal, or else what is in the other tank. */
    @Override
    protected Fluid windowFluid() {
        return (moltenTank.getAmountAsInt(0) > 0 ? moltenTank : tank).getResource(0).getFluid();
    }

    private void forge(ServerLevel level) {
        var input = new ForgingRecipe.Input(getItems().subList(0, OUTPUT), stored(tank), stored(moltenTank));
        RecipeHolder<ForgingRecipe> found = input.isEmpty() ? null
                : level.recipeAccess().getRecipeFor(Machines.FORGING.get(), input, level, recipe).orElse(null);
        if (found == null) {
            if (progress > 0) setChanged();
            recipe = null;
            progress = time = 0;
            finishRound();
            return;
        }
        ForgingRecipe making = found.value();
        if (!found.id().equals(recipe) || progress >= making.time()) progress = 0;
        recipe = found.id();
        time = making.time();
        ItemStack made = making.assemble(input);
        if (!isActive() || !fits(made)) return;

        // Spread the power evenly, down to the last FE.
        int cost = (int) ((long) making.energy() * (progress + 1) / time - (long) making.energy() * progress / time);
        if (energy.getAmountAsInt() < cost) return;
        energy.set(energy.getAmountAsInt() - cost);
        using = cost;
        progress++;
        setChanged();
        if (progress < time) return;

        progress = 0;
        int[] slots = making.slots(input);
        for (int i = 0; i < slots.length; i++) getItem(slots[i]).shrink(making.ingredients().get(i).count());
        making.fluid().ifPresent(fluid -> use(tank, fluid.amount()));
        making.molten().ifPresent(molten -> use(moltenTank, molten.amount()));
        ItemStack output = getItem(OUTPUT);
        if (output.isEmpty()) setItem(OUTPUT, made);
        else output.grow(made.getCount());
        finishRound();
        level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.4F, 1.4F);
    }

    private static FluidStack stored(FluidStacksResourceHandler tank) {
        return tank.getResource(0).toStack(tank.getAmountAsInt(0));
    }

    private static void use(FluidStacksResourceHandler tank, int amount) {
        int left = tank.getAmountAsInt(0) - amount;
        tank.set(0, left == 0 ? FluidResource.EMPTY : tank.getResource(0), left);
    }

    private boolean fits(ItemStack made) {
        ItemStack output = getItem(OUTPUT);
        return output.isEmpty() || ItemStack.isSameItemSameComponents(output, made) && output.getCount() + made.getCount() <= output.getMaxStackSize();
    }

    /** All its work is in {@link #tick}. A redstone pulse lasts until something is finished. */
    @Override
    protected int run(ServerLevel level) {
        return 0;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("progress", progress);
        output.storeNullable("forging", Identifier.CODEC, recipe == null ? null : recipe.identifier());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        progress = input.getIntOr("progress", 0);
        recipe = input.read("forging", Identifier.CODEC).map(id -> ResourceKey.create(Registries.RECIPE, id)).orElse(null);
    }
}
