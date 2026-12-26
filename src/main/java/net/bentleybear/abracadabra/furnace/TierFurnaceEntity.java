package net.bentleybear.abracadabra.furnace;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;

import com.mojang.serialization.Codec;

import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

import net.bentleybear.abracadabra.block.Wrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import org.jspecify.annotations.Nullable;

/** Any of the furnaces. Its augments decide whether it is a furnace, a factory or a generator, and which recipes it knows. */
public class TierFurnaceEntity extends BaseContainerBlockEntity implements WorldlyContainer, Wrenchable {

    public static final int INPUT = 0;
    public static final int FUEL = 1;
    public static final int OUTPUT = 2;
    public static final int AUGMENT_RECIPES = 3;
    public static final int AUGMENT_SPEED = 4;
    public static final int AUGMENT_MODE = 5;
    public static final int GENERATOR_FUEL = 6;
    public static final int FACTORY_INPUT = 7;
    public static final int FACTORY_OUTPUT = 13;
    public static final int FACTORY_COLUMNS = 6;
    public static final int SLOTS = 19;

    /** How long fuel burns in a generator, in power. */
    private static final int POWER_PER_BURN_TICK = 20;
    /** Fuel ticks a piece of food is worth in a smoking generator, for each half drumstick. */
    private static final int BURN_PER_NUTRITION = 800;
    /** Power a factory uses for each tick a stone furnace would take. */
    private static final int FACTORY_POWER_PER_TICK = 20;
    static final int RAINBOW_POWER = 50_000;
    /** How often to look for items to move while nothing gets done. */
    private static final int MOVE_TICKS = 20;
    /** As much experience as 100 levels take is kept, the rest is lost. */
    private static final int MAX_EXPERIENCE = 30_970;

    private static final Codec<Map<ResourceKey<Recipe<?>>, Integer>> RECIPES_USED_CODEC = Codec.unboundedMap(Recipe.KEY_CODEC, Codec.INT);

    // The menu gets the settings and then these. They travel as shorts, so big ones are split.
    static final int ENERGY_LOW = 0;
    static final int ENERGY_HIGH = 1;
    static final int POWER_LOW = 2;
    static final int POWER_HIGH = 3;
    static final int BURN = 4;
    static final int COOK_TIME = 5;
    static final int COOK = 6;
    static final int EXTRA_DATA = COOK + FACTORY_COLUMNS;
    /** Progress is out of this. */
    public static final int FULL = 1000;

    public enum Mode {
        FURNACE, FACTORY, GENERATOR
    }

    private final class Energy extends SimpleEnergyHandler {
        Energy() {
            super(tier().energyCapacity());
        }

        void setCapacity(int capacity) {
            this.capacity = maxInsert = maxExtract = capacity;
        }

        /** Only factories take power, and only generators give it. */
        @Override
        public int insert(int amount, TransactionContext transaction) {
            return mode() == Mode.FACTORY ? super.insert(amount, transaction) : 0;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            return mode() == Mode.GENERATOR ? super.extract(amount, transaction) : 0;
        }

        @Override
        protected void onEnergyChanged(int previous) {
            if (level != null) level.blockEntityChanged(worldPosition);
        }
    }

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final int[] settings = Arrays.stream(FurnaceSetting.values()).mapToInt(setting -> setting.defaultValue).toArray();
    final Energy energy = new Energy();
    private @Nullable UUID owner;

    private int burnTime;
    private int fullBurnTime;
    private float fuelSpeed = 1;
    /** Of the furnace, or of each column of the factory. */
    private final int[] progress = new int[FACTORY_COLUMNS];
    private final int[] cookTimes = new int[FACTORY_COLUMNS];
    /** What is left in the fuel a generator burns, in power. */
    private int generatorFuel;
    private int fullGeneratorFuel;
    /** Power made or used in the last tick. */
    private int power;
    private final Reference2IntOpenHashMap<ResourceKey<Recipe<?>>> recipesUsed = new Reference2IntOpenHashMap<>();

    private boolean started;
    private boolean signal;
    private @Nullable Augment lastMode;
    private @Nullable Augment lastRecipes;
    private RecipeManager.@Nullable CachedCheck<SingleRecipeInput, ? extends AbstractCookingRecipe>[] checks;

    public TierFurnaceEntity(BlockPos pos, BlockState state) {
        super(Furnaces.ENTITY.get(), pos, state);
    }

    public FurnaceTier tier() {
        return ((TierFurnaceBlock) getBlockState().getBlock()).tier;
    }

    @Override
    public void setBlockState(BlockState state) {
        super.setBlockState(state);
        energy.setCapacity(tier().energyCapacity());
    }

    void setOwner(Player player) {
        owner = player.getUUID();
        setChanged();
    }

    void setSignal(boolean on) {
        signal = on;
    }

    // --------------------------------------------------
    // AUGMENTS AND SETTINGS. The static ones are for the menu too, which only has the slots on the client.
    // --------------------------------------------------

    static @Nullable Augment augment(Container container, int slot) {
        return Augment.of(container.getItem(slot));
    }

    static Mode mode(Container container) {
        Augment augment = augment(container, AUGMENT_MODE);
        return augment == Augment.FACTORY ? Mode.FACTORY : augment == Augment.GENERATOR ? Mode.GENERATOR : Mode.FURNACE;
    }

    /** Whether a slot is there; besides the augments, that depends on what the furnace is. */
    static boolean hasSlot(FurnaceTier tier, Mode mode, int slot) {
        if (slot >= FACTORY_INPUT) return mode == Mode.FACTORY && tier.hasFactorySlot((slot - FACTORY_INPUT) % FACTORY_COLUMNS);
        if (slot == GENERATOR_FUEL) return mode == Mode.GENERATOR;
        return slot >= AUGMENT_RECIPES || mode == Mode.FURNACE;
    }

    static boolean isAugmentSlot(int slot) {
        return slot >= AUGMENT_RECIPES && slot <= AUGMENT_MODE;
    }

    static boolean isOutput(int slot) {
        return slot == OUTPUT || slot >= FACTORY_OUTPUT;
    }

    static boolean isFuelSlot(int slot) {
        return slot == FUEL || slot == GENERATOR_FUEL;
    }

    static boolean accepts(Level level, FurnaceTier tier, Container container, int slot, ItemStack stack) {
        if (!hasSlot(tier, mode(container), slot) || isOutput(slot)) return false;
        if (isAugmentSlot(slot)) {
            Augment augment = Augment.of(stack);
            return augment != null && augment.slot == slot;
        }
        Augment recipes = augment(container, AUGMENT_RECIPES);
        if (slot == GENERATOR_FUEL) {
            return recipes == Augment.BLASTING ? stack.typeHolder().getData(Furnaces.BLASTING_POWER) != null
                    : recipes == Augment.SMOKING ? nutrition(stack) > 0 : stack.has(DataComponents.COOKING_FUEL);
        }
        if (slot == FUEL) {
            // An empty bucket is for a wet sponge, as in any furnace.
            return stack.has(DataComponents.COOKING_FUEL)
                    || stack.is(Items.BUCKET) && !container.getItem(FUEL).is(Items.BUCKET);
        }
        return level.recipeAccess().propertySet(recipes == Augment.BLASTING ? RecipePropertySet.BLAST_FURNACE_INPUT
                : recipes == Augment.SMOKING ? RecipePropertySet.SMOKER_INPUT : RecipePropertySet.FURNACE_INPUT).test(stack);
    }

    /** What a generator with a smoking augment makes from a piece of food. */
    public static int foodPower(ItemStack stack) {
        return nutrition(stack) * BURN_PER_NUTRITION * POWER_PER_BURN_TICK;
    }

    private static int nutrition(ItemStack stack) {
        var food = stack.get(DataComponents.FOOD);
        return food == null ? 0 : food.nutrition();
    }

    public Mode mode() {
        return mode(this);
    }

    private @Nullable Augment augment(int slot) {
        return augment(this, slot);
    }

    public int get(FurnaceSetting setting) {
        return settings[setting.ordinal()];
    }

    public void set(FurnaceSetting setting, int value) {
        settings[setting.ordinal()] = Math.clamp(value, 0, setting.max);
        setChanged();
    }

    void clearSides() {
        for (FurnaceSetting setting : FurnaceSetting.values()) if (setting.isSide()) set(setting, FurnaceSetting.NONE);
    }

    private boolean isSet(FurnaceSetting setting) {
        return get(setting) != 0;
    }

    /** For the settings linker. */
    List<Integer> settings() {
        return Arrays.stream(settings).boxed().toList();
    }

    void setSettings(List<Integer> values) {
        for (int i = 0; i < Math.min(settings.length, values.size()); i++) set(FurnaceSetting.values()[i], values.get(i));
    }

    /** What a side is for. */
    private int use(Direction side) {
        return get(FurnaceSetting.side(side, getBlockState().getValue(TierFurnaceBlock.FACING)));
    }

    private boolean gives(Direction side) {
        return use(side) == FurnaceSetting.OUTPUT || use(side) == FurnaceSetting.BOTH;
    }

    private boolean isActive() {
        return switch (get(FurnaceSetting.REDSTONE)) {
            case 1 -> !signal;
            case 2 -> signal;
            default -> true;
        };
    }

    // --------------------------------------------------
    // WORKING
    // --------------------------------------------------

    void serverTick(ServerLevel level) {
        Augment newMode = augment(AUGMENT_MODE);
        Augment newRecipes = augment(AUGMENT_RECIPES);
        if (!started) {
            signal = level.hasNeighborSignal(worldPosition);
        } else if (newMode != lastMode || newRecipes != lastRecipes) {
            augmentsChanged(level, newMode != lastMode);
        }
        if (!started || newRecipes != lastRecipes) checks = null;
        started = true;
        lastMode = newMode;
        lastRecipes = newRecipes;

        power = 0;
        boolean active = isActive();
        boolean rainbow = false;
        boolean lit = switch (mode()) {
            case FURNACE -> active && smelt(level);
            case FACTORY -> active && manufacture(level);
            case GENERATOR -> {
                boolean burning = active && generate();
                rainbow = active && rainbow(level);
                pushPower(level, rainbow);
                yield burning;
            }
        };
        if ((level.getGameTime() + worldPosition.asLong()) % MOVE_TICKS == 0) moveItems(level);

        BlockState state = getBlockState();
        BlockState wanted = state.setValue(TierFurnaceBlock.LIT, lit).setValue(TierFurnaceBlock.KIND,
                newRecipes == Augment.BLASTING ? TierFurnaceBlock.Kind.BLASTING : newRecipes == Augment.SMOKING ? TierFurnaceBlock.Kind.SMOKING
                        : TierFurnaceBlock.Kind.NORMAL);
        if (tier() == FurnaceTier.RAINBOW) wanted = wanted.setValue(TierFurnaceBlock.Rainbow.RAINBOW_POWER, rainbow);
        if (wanted != state) level.setBlockAndUpdate(worldPosition, wanted);
    }

    /** Something else goes in it now, so give back what no longer fits. */
    private void augmentsChanged(ServerLevel level, boolean mode) {
        Arrays.fill(progress, 0);
        if (mode) {
            burnTime = 0;
            generatorFuel = 0;
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = getItem(slot);
            if (stack.isEmpty() || hasSlot(tier(), mode(), slot) && (slot != GENERATOR_FUEL || canPlaceItem(slot, stack))) continue;
            setItem(slot, ItemStack.EMPTY);
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), stack);
        }
    }

    /** With a recipe cache for each column, as they may all smelt something else. */
    @SuppressWarnings("unchecked")
    private @Nullable RecipeHolder<? extends AbstractCookingRecipe> recipe(ServerLevel level, int column, ItemStack input) {
        if (input.isEmpty()) return null;
        if (checks == null) {
            RecipeType<? extends AbstractCookingRecipe> type = lastRecipes == Augment.BLASTING ? RecipeType.BLASTING
                    : lastRecipes == Augment.SMOKING ? RecipeType.SMOKING : RecipeType.SMELTING;
            checks = new RecipeManager.CachedCheck[FACTORY_COLUMNS];
            for (int i = 0; i < checks.length; i++) checks[i] = RecipeManager.createCheck(type);
        }
        return checks[column].getRecipeFor(new SingleRecipeInput(input), level).orElse(null);
    }

    /** Ticks a recipe takes in the game's own furnace, smoker or blast furnace. The last two are twice as fast as their recipes say. */
    private int plainCookTime(AbstractCookingRecipe recipe) {
        return augment(AUGMENT_RECIPES) == null ? recipe.cookingTime() : Math.max(1, recipe.cookingTime() / 2);
    }

    /** Ticks a recipe takes in this furnace, without what the fuel does. */
    private int cookTime(AbstractCookingRecipe recipe) {
        int time = (int) Math.clamp((long) tier().cookTime * plainCookTime(recipe) / 200, 1, Short.MAX_VALUE / 2);
        Augment augment = augment(AUGMENT_SPEED);
        return augment == Augment.SPEED ? Math.max(1, time / 2) : augment == Augment.FUEL ? Mth.ceil(time * 1.25) : time;
    }

    /** How many times a recipe's result still fits in its slot, up to as many as get smelted at once. */
    private int fits(int input, int output, ItemStack result) {
        if (result.isEmpty()) return 0;
        ItemStack there = getItem(output);
        if (!there.isEmpty() && !ItemStack.isSameItemSameComponents(there, result)) return 0;
        int room = getMaxStackSize(result) - there.getCount();
        return Math.min(room / result.getCount(), Math.min(tier().batch, getItem(input).getCount()));
    }

    /** Take the ingredients, put the results in the output slot and move things in and out. */
    private void finish(ServerLevel level, RecipeHolder<?> recipe, int input, int output, ItemStack result, int times) {
        ItemStack ingredient = getItem(input);
        if (ingredient.is(Items.WET_SPONGE) && getItem(FUEL).is(Items.BUCKET)) items.set(FUEL, new ItemStack(Items.WATER_BUCKET));
        ingredient.shrink(times);
        if (getItem(output).isEmpty()) {
            items.set(output, result.copyWithCount(result.getCount() * times));
        } else {
            getItem(output).grow(result.getCount() * times);
        }
        int before = recipesUsed.getInt(recipe.id());
        recipesUsed.put(recipe.id(), before + Math.min(times, Integer.MAX_VALUE - before));
        setChanged();
        moveItems(level);
    }

    /** Returns whether it burns. Without redstone's permission the fire waits, so no fuel is wasted. */
    private boolean smelt(ServerLevel level) {
        if (burnTime > 0) burnTime--;
        ItemStack input = getItem(INPUT);
        var recipe = recipe(level, 0, input);
        ItemStack result = recipe == null ? ItemStack.EMPTY : recipe.value().assemble(new SingleRecipeInput(input));
        int times = fits(INPUT, OUTPUT, result);
        if (times == 0) {
            progress[0] = 0;
            return burnTime > 0;
        }
        int time = cookTime(recipe.value());
        if (burnTime == 0) burnTime = fullBurnTime = light(level, time);
        cookTimes[0] = Math.max(1, Mth.ceil(time / fuelSpeed));
        if (burnTime == 0) {
            progress[0] = Math.max(0, progress[0] - 2);
        } else if (++progress[0] >= cookTimes[0]) {
            progress[0] = 0;
            finish(level, recipe, INPUT, OUTPUT, result, times);
        }
        level.blockEntityChanged(worldPosition);
        return burnTime > 0;
    }

    /** Use up a piece of fuel. It lasts for as many things as in a stone furnace, however fast they get done. */
    private int light(ServerLevel level, int cookTime) {
        ItemStack fuel = getItem(FUEL);
        if (fuel.isEmpty()) return 0;
        var context = getLootContext(level, fuel);
        long burn = ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
        if (burn <= 0) return 0;
        float speed = ResolvableFloat.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::speedMultiplier, context, 1);
        fuelSpeed = speed > 0 ? speed : 1;
        consume(FUEL);
        Augment augment = augment(AUGMENT_SPEED);
        burn = burn * cookTime * (augment == Augment.FUEL ? 2 : 1) / (augment == Augment.SPEED ? 400 : 200);
        return (int) Math.clamp(burn, 1, Integer.MAX_VALUE);
    }

    private void consume(int slot) {
        ItemStack fuel = getItem(slot);
        ItemStackTemplate remainder = fuel.getCraftingRemainder();
        fuel.shrink(1);
        if (remainder != null) {
            if (fuel.isEmpty()) {
                items.set(slot, remainder.create());
            } else {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), remainder.create());
            }
        }
        setChanged();
    }

    /** All columns at once, each with its own power. Without enough power they stop where they are. */
    private boolean manufacture(ServerLevel level) {
        boolean busy = false;
        if (isSet(FurnaceSetting.AUTO_SPLIT) && tier().batch == 1) split();
        for (int column = 0; column < FACTORY_COLUMNS; column++) {
            if (!tier().hasFactorySlot(column)) continue;
            ItemStack input = getItem(FACTORY_INPUT + column);
            var recipe = recipe(level, column, input);
            ItemStack result = recipe == null ? ItemStack.EMPTY : recipe.value().assemble(new SingleRecipeInput(input));
            int times = fits(FACTORY_INPUT + column, FACTORY_OUTPUT + column, result);
            if (times == 0) {
                progress[column] = 0;
                continue;
            }
            int time = cookTimes[column] = cookTime(recipe.value());
            progress[column] = Math.min(progress[column], time - 1);
            Augment augment = augment(AUGMENT_SPEED);
            long cost = (long) plainCookTime(recipe.value()) * FACTORY_POWER_PER_TICK * (augment == Augment.SPEED ? 2 : 1) / (augment == Augment.FUEL ? 2 : 1);
            int now = (int) Math.min(cost * (progress[column] + 1) / time - cost * progress[column] / time, energy.getCapacityAsInt());
            if (energy.getAmountAsInt() < now) continue;
            energy.set(energy.getAmountAsInt() - now);
            power += now;
            busy = true;
            if (++progress[column] >= time) {
                progress[column] = 0;
                finish(level, recipe, FACTORY_INPUT + column, FACTORY_OUTPUT + column, result, times);
            }
        }
        return busy;
    }

    /** Spread the inputs over the columns: into empty ones first, then evenly over the ones with the same item. */
    private void split() {
        int[] slots = IntStream.range(0, FACTORY_COLUMNS).filter(tier()::hasFactorySlot).map(column -> FACTORY_INPUT + column).toArray();
        for (int slot : slots) {
            if (!getItem(slot).isEmpty()) continue;
            int biggest = Arrays.stream(slots).reduce((a, b) -> getItem(b).getCount() > getItem(a).getCount() ? b : a).orElseThrow();
            if (getItem(biggest).getCount() < 2) return;
            items.set(slot, getItem(biggest).split(getItem(biggest).getCount() / 2));
            setChanged();
        }
        for (int slot : slots) {
            ItemStack stack = getItem(slot);
            int[] same = Arrays.stream(slots).filter(other -> ItemStack.isSameItemSameComponents(getItem(other), stack)).toArray();
            var counts = Arrays.stream(same).map(other -> getItem(other).getCount()).summaryStatistics();
            if (counts.getMax() - counts.getMin() < 2) continue;
            int left = (int) counts.getSum();
            for (int i = 0; i < same.length; i++) {
                int part = Math.ceilDiv(left, same.length - i);
                getItem(same[i]).setCount(part);
                left -= part;
            }
            setChanged();
        }
    }

    /** What burning an item makes. */
    private int fuelPower(ServerLevel level, ItemStack fuel) {
        if (fuel.isEmpty()) return 0;
        Augment recipes = augment(AUGMENT_RECIPES);
        long made;
        if (recipes == Augment.BLASTING) {
            Integer power = fuel.typeHolder().getData(Furnaces.BLASTING_POWER);
            made = power == null ? 0 : power;
        } else if (recipes == Augment.SMOKING) {
            made = foodPower(fuel);
        } else {
            made = (long) ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, getLootContext(level, fuel), 0) * POWER_PER_BURN_TICK;
        }
        Augment augment = augment(AUGMENT_SPEED);
        return (int) Math.clamp(augment == Augment.SPEED ? made / 2 : augment == Augment.FUEL ? made * 2 : made, 0, Integer.MAX_VALUE);
    }

    /** Returns whether it made power. When it is full, the fire waits. */
    private boolean generate() {
        ServerLevel level = (ServerLevel) this.level;
        int room = energy.getCapacityAsInt() - energy.getAmountAsInt();
        if (room <= 0) return false;
        if (generatorFuel == 0) {
            int made = fuelPower(level, getItem(GENERATOR_FUEL));
            if (made == 0) return false;
            generatorFuel = fullGeneratorFuel = made;
            consume(GENERATOR_FUEL);
        }
        Augment augment = augment(AUGMENT_SPEED);
        int rate = tier().generation;
        rate = augment == Augment.SPEED ? rate * 2 : augment == Augment.FUEL ? rate * 3 / 4 : rate;
        power = Math.min(room, Math.min(rate, generatorFuel));
        generatorFuel -= power;
        energy.set(energy.getAmountAsInt() + power);
        if (owner != null) RainbowPower.generated(level.getServer(), owner, tier());
        return true;
    }

    /** Whether a Rainbow Furnace makes its special power. */
    private boolean rainbow(ServerLevel level) {
        return tier() == FurnaceTier.RAINBOW && owner != null && RainbowPower.isOn(level.getServer(), owner, GlobalPos.of(level.dimension(), worldPosition));
    }

    /** Give power to the blocks at the output sides. */
    private void pushPower(ServerLevel level, boolean rainbow) {
        if (energy.getAmountAsInt() == 0 && !rainbow) return;
        List<EnergyHandler> targets = Arrays.stream(Direction.values()).filter(this::gives)
                .filter(side -> level.isLoaded(worldPosition.relative(side)))
                .map(side -> level.getCapability(Capabilities.Energy.BLOCK, worldPosition.relative(side), side.getOpposite()))
                .filter(Objects::nonNull).toList();
        for (EnergyHandler target : targets) EnergyHandlerUtil.move(energy, target, energy.getAmountAsInt(), null);
        if (!rainbow) return;
        power += RAINBOW_POWER;
        // This power is never in the furnace: what nobody takes is lost.
        for (EnergyHandler target : targets) {
            int part = RAINBOW_POWER / targets.size();
            EnergyHandlerUtil.move(new SimpleEnergyHandler(part, 0, part, part), target, part, null);
        }
    }

    /** Auto input and output, with whatever is at the sides set for it. */
    private void moveItems(ServerLevel level) {
        boolean in = isSet(FurnaceSetting.AUTO_INPUT);
        boolean out = isSet(FurnaceSetting.AUTO_OUTPUT);
        if (!in && !out) return;
        for (Direction side : Direction.values()) {
            BlockPos next = worldPosition.relative(side);
            if (use(side) == FurnaceSetting.NONE || !level.isLoaded(next)) continue;
            ResourceHandler<ItemResource> other = level.getCapability(Capabilities.Item.BLOCK, next, side.getOpposite());
            if (other == null) continue;
            // This only takes and gives what the side is for.
            ResourceHandler<ItemResource> own = new WorldlyContainerWrapper(this, side);
            if (out) ResourceHandlerUtil.move(own, other, resource -> true, 64 * FACTORY_COLUMNS, null);
            if (in) ResourceHandlerUtil.move(other, own, resource -> true, 64 * FACTORY_COLUMNS, null);
        }
    }

    // --------------------------------------------------
    // EXPERIENCE
    // --------------------------------------------------

    /** For taking something out of an output slot. */
    void awardExperience(ServerPlayer player) {
        List<RecipeHolder<?>> recipes = dropExperience(player.level(), player.position());
        player.awardRecipes(recipes);
        for (RecipeHolder<?> recipe : recipes) player.triggerRecipeCrafted(recipe, items);
    }

    private List<RecipeHolder<?>> dropExperience(ServerLevel level, Vec3 at) {
        List<RecipeHolder<?>> recipes = new ArrayList<>();
        double experience = 0;
        for (var entry : recipesUsed.reference2IntEntrySet()) {
            RecipeHolder<?> recipe = level.recipeAccess().byKey(entry.getKey()).orElse(null);
            if (recipe == null) continue;
            recipes.add(recipe);
            if (recipe.value() instanceof AbstractCookingRecipe cooking) experience += (double) entry.getIntValue() * cooking.experience();
        }
        recipesUsed.clear();
        experience = Math.min(experience, MAX_EXPERIENCE);
        int points = Mth.floor(experience);
        if (level.getRandom().nextDouble() < experience - points) points++;
        if (points > 0) ExperienceOrb.award(level, at, points);
        return recipes;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server) dropExperience(server, Vec3.atCenterOf(pos));
    }

    // --------------------------------------------------
    // SLOTS
    // --------------------------------------------------

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return level != null && accepts(level, tier(), this, slot, stack);
    }

    /** The slots a hopper or pipe gets to see: all that are there but the augments. */
    @Override
    public int[] getSlotsForFace(Direction side) {
        return IntStream.range(0, SLOTS).filter(slot -> !isAugmentSlot(slot) && hasSlot(tier(), mode(), slot)).toArray();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if (isAugmentSlot(slot) || !canPlaceItem(slot, stack)) return false;
        if (side == null) return true;
        int use = use(side);
        return isFuelSlot(slot) ? use == FurnaceSetting.FUEL : use == FurnaceSetting.INPUT || use == FurnaceSetting.BOTH;
    }

    /** Results, and what is left of fuel, like a lava bucket's bucket. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (isFuelSlot(slot)) {
            return (gives(side) || use(side) == FurnaceSetting.FUEL)
                    && !stack.has(DataComponents.COOKING_FUEL) && (stack.is(Items.BUCKET) || !canPlaceItem(slot, stack));
        }
        return isOutput(slot) && gives(side);
    }

    /** The experience waiting in the output slots goes with the items. */
    @Override
    public void clearContent() {
        super.clearContent();
        recipesUsed.clear();
    }

    @Override
    public void wrenched(ItemStack stack, CompoundTag data) {
        // Whoever places it is the new owner.
        data.remove("owner");
        if (getBlockState().getValue(TierFurnaceBlock.SKIN) != TierFurnaceBlock.Skin.NONE) {
            stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(TierFurnaceBlock.SKIN, getBlockState()));
        }
    }

    int comparatorSignal() {
        int[] slots = getSlotsForFace(Direction.UP);
        float filled = 0;
        boolean any = false;
        for (int slot : slots) {
            ItemStack stack = getItem(slot);
            if (stack.isEmpty()) continue;
            filled += (float) stack.getCount() / getMaxStackSize(stack);
            any = true;
        }
        return any ? 1 + Mth.floor(filled / slots.length * 14) : 0;
    }

    // --------------------------------------------------
    // SCREEN
    // --------------------------------------------------

    private static int share(long amount, long full) {
        return full <= 0 ? 0 : (int) Math.min(FULL, (amount * FULL + full - 1) / full);
    }

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index < settings.length) return settings[index];
            index -= settings.length;
            if (index >= COOK) return share(progress[index - COOK], cookTimes[index - COOK]);
            return switch (index) {
                case ENERGY_LOW -> energy.getAmountAsInt() & 0xFFFF;
                case ENERGY_HIGH -> energy.getAmountAsInt() >>> 16;
                case POWER_LOW -> power & 0xFFFF;
                case POWER_HIGH -> power >>> 16;
                case BURN -> mode() == Mode.GENERATOR ? share(generatorFuel, fullGeneratorFuel) : share(burnTime, fullBurnTime);
                case COOK_TIME -> cookTimes[0];
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return settings.length + EXTRA_DATA;
        }
    };

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new FurnaceMenu(id, inventory, tier(), this, data);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(tier().ordinal());
    }

    // --------------------------------------------------
    // SAVING
    // --------------------------------------------------

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        ValueOutput saved = output.child("settings");
        for (FurnaceSetting setting : FurnaceSetting.values()) saved.putInt(setting.name().toLowerCase(Locale.ROOT), get(setting));
        energy.serialize(output.child("energy"));
        output.storeNullable("owner", UUIDUtil.CODEC, owner);
        output.putInt("burn_time", burnTime);
        output.putInt("full_burn_time", fullBurnTime);
        output.putFloat("fuel_speed", fuelSpeed);
        output.putIntArray("progress", progress);
        output.putInt("generator_fuel", generatorFuel);
        output.putInt("full_generator_fuel", fullGeneratorFuel);
        output.store("recipes_used", RECIPES_USED_CODEC, recipesUsed);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        input.child("settings").ifPresent(saved -> {
            for (FurnaceSetting setting : FurnaceSetting.values()) {
                settings[setting.ordinal()] = Math.clamp(saved.getIntOr(setting.name().toLowerCase(Locale.ROOT), setting.defaultValue), 0, setting.max);
            }
        });
        input.child("energy").ifPresent(energy::deserialize);
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        burnTime = input.getIntOr("burn_time", 0);
        fullBurnTime = input.getIntOr("full_burn_time", burnTime);
        fuelSpeed = Math.max(0.01F, input.getFloatOr("fuel_speed", 1));
        input.getIntArray("progress").ifPresent(saved -> System.arraycopy(saved, 0, progress, 0, Math.min(saved.length, progress.length)));
        generatorFuel = input.getIntOr("generator_fuel", 0);
        fullGeneratorFuel = input.getIntOr("full_generator_fuel", generatorFuel);
        recipesUsed.clear();
        recipesUsed.putAll(input.read("recipes_used", RECIPES_USED_CODEC).orElse(Map.of()));
        started = false;
    }
}
