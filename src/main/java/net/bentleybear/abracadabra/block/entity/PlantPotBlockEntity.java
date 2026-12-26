package net.bentleybear.abracadabra.block.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import net.bentleybear.abracadabra.block.PlantPotMenu;
import net.bentleybear.abracadabra.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import org.jspecify.annotations.Nullable;

/**
 * A Botany Pots style pot: soil, a plant and growth upgrades go in, and each harvest goes
 * into nine output slots. A grown plant waits while the output is full. Hoppers can feed
 * soil and plants in from the top or sides and take the harvest out of the bottom, and the
 * pot also empties its output into a container directly below.
 */
public class PlantPotBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, net.bentleybear.abracadabra.block.Wrenchable {

    public static final int SOIL = 0;
    public static final int PLANT = 1;
    public static final int UPGRADES = 2;
    public static final int OUTPUT = 3;
    public static final int OUTPUT_SLOTS = 9;
    public static final int SLOTS = OUTPUT + OUTPUT_SLOTS;
    public static final int MAX_UPGRADES = 4;

    /** Ticks to grow: one minute for crops, two for saplings, sped up by growth upgrades. */
    private static final int CROP_TIME = 1200;
    private static final int TREE_TIME = 2400;

    private static final int[] INPUT_SLOTS = {SOIL, PLANT};
    private static final int[] OUTPUT_SLOT_IDS = IntStream.range(OUTPUT, SLOTS).toArray();

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private int growth;

    /** Growth and grow time, for the menu's progress bar. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? growth : growTime();
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) growth = value;
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public PlantPotBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PLANT_POT_ENTITY.get(), pos, state);
    }

    public ItemStack soil() {
        return getItem(SOIL);
    }

    public ItemStack plant() {
        return getItem(PLANT);
    }

    /** How grown the plant is, from 0 to 1. */
    public float progress() {
        return plant().isEmpty() ? 0 : Math.min(1.0F, (float) growth / growTime());
    }

    private boolean growing() {
        return !soil().isEmpty() && canGrow(plant(), soil());
    }

    private int growTime() {
        return isTree(blockOf(plant())) ? TREE_TIME : CROP_TIME;
    }

    // --------------------------------------------------
    // WHAT CAN GO IN
    // --------------------------------------------------

    public static Block blockOf(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item ? item.getBlock() : Blocks.AIR;
    }

    public static boolean isSoil(ItemStack stack) {
        BlockState soil = blockOf(stack).defaultBlockState();
        return soil.is(BlockTags.DIRT) || soil.is(BlockTags.SAND) || soil.is(BlockTags.NYLIUM)
                || soil.is(Blocks.FARMLAND) || soil.is(Blocks.SOUL_SAND) || soil.is(Blocks.SOUL_SOIL);
    }

    /** Anything that grows in some soil. */
    public static boolean isPlant(ItemStack stack) {
        BlockState p = blockOf(stack).defaultBlockState();
        return p.is(Blocks.CACTUS) || p.is(Blocks.NETHER_WART) || p.is(Blocks.SUGAR_CANE) || p.is(Blocks.BAMBOO_SAPLING)
                || p.is(Blocks.CRIMSON_FUNGUS) || p.is(Blocks.WARPED_FUNGUS) || p.is(Blocks.RED_MUSHROOM)
                || p.is(Blocks.BROWN_MUSHROOM) || p.is(BlockTags.CROPS) || p.getBlock() instanceof StemBlock
                || isTree(p.getBlock()) || p.is(BlockTags.FLOWERS) || p.is(Blocks.SWEET_BERRY_BUSH);
    }

    /** Whether {@code plant} can grow in {@code soil}, roughly as it would in the world. */
    public static boolean canGrow(ItemStack plant, ItemStack soil) {
        if (!isPlant(plant)) return false;
        BlockState p = blockOf(plant).defaultBlockState();
        BlockState s = blockOf(soil).defaultBlockState();
        boolean dirt = s.is(BlockTags.DIRT) || s.is(Blocks.FARMLAND);
        if (p.is(Blocks.CACTUS)) return s.is(BlockTags.SAND);
        if (p.is(Blocks.NETHER_WART)) return s.is(Blocks.SOUL_SAND);
        if (p.is(Blocks.SUGAR_CANE) || p.is(Blocks.BAMBOO_SAPLING)) return dirt || s.is(BlockTags.SAND);
        if (p.is(Blocks.CRIMSON_FUNGUS) || p.is(Blocks.WARPED_FUNGUS)) return s.is(BlockTags.NYLIUM) || s.is(Blocks.SOUL_SOIL);
        if (p.is(Blocks.RED_MUSHROOM) || p.is(Blocks.BROWN_MUSHROOM)) return isSoil(soil);
        return dirt;
    }

    /**
     * How many more times the normal speed one growth upgrade adds: 1 for the basic one, then
     * 2, 4 and 8 for Allthemodium, Vibranium and Unobtainium. Four Unobtainium ones make 33x.
     */
    public static int growthBonus(ItemStack stack) {
        if (stack.is(ModBlocks.GROWTH_UPGRADE.get())) return 1;
        if (stack.is(ModBlocks.ALLTHEMODIUM_GROWTH_UPGRADE.get())) return 2;
        if (stack.is(ModBlocks.VIBRANIUM_GROWTH_UPGRADE.get())) return 4;
        if (stack.is(ModBlocks.UNOBTAINIUM_GROWTH_UPGRADE.get())) return 8;
        return 0;
    }

    public static boolean isUpgrade(ItemStack stack) {
        return growthBonus(stack) > 0;
    }

    private static boolean isTree(Block block) {
        return block.defaultBlockState().is(BlockTags.SAPLINGS) || block == Blocks.MANGROVE_PROPAGULE;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case SOIL -> isSoil(stack);
            case PLANT -> isPlant(stack);
            case UPGRADES -> isUpgrade(stack);
            default -> false;
        };
    }

    // Hoppers: one soil and one plant in from the top and sides, the harvest out of the bottom.

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? OUTPUT_SLOT_IDS : INPUT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return getItem(slot).isEmpty() && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= OUTPUT;
    }

    /** Bone meal used on the pot skips a quarter of the growing time. */
    public boolean boneMeal(ItemStack stack, Player player) {
        if (!stack.is(Items.BONE_MEAL) || !growing() || growth >= growTime()) return false;
        stack.consume(1, player);
        growth = Math.min(growTime(), growth + growTime() / 4);
        setChanged();
        return true;
    }

    // --------------------------------------------------
    // GROWING
    // --------------------------------------------------

    public static void tick(Level level, BlockPos pos, BlockState state, PlantPotBlockEntity pot) {
        if (!pot.growing()) {
            pot.growth = 0;
            return;
        }
        if (pot.growth < pot.growTime()) {
            pot.growth = Math.min(pot.growTime(), pot.growth + speed(pot.getItem(UPGRADES)));
        } else if (level instanceof ServerLevel server) {
            pot.harvest(server);
        }
        if (level instanceof ServerLevel server && level.getGameTime() % 20 == 0) pot.exportBelow(server);
    }

    /** Growth per tick: 1, plus each upgrade's bonus. */
    public static int speed(ItemStack upgrades) {
        return 1 + growthBonus(upgrades) * upgrades.getCount();
    }

    /** Put a grown plant's harvest in the output slots, if it all fits. */
    private void harvest(ServerLevel level) {
        List<ItemStack> output = new ArrayList<>();
        for (int i = OUTPUT; i < SLOTS; i++) output.add(getItem(i).copy());
        for (ItemStack drop : drops(level)) {
            for (int i = 0; i < OUTPUT_SLOTS && !drop.isEmpty(); i++) {
                ItemStack slot = output.get(i);
                if (slot.isEmpty()) {
                    output.set(i, drop.split(drop.getCount()));
                } else if (ItemStack.isSameItemSameComponents(slot, drop)) {
                    int moved = Math.min(drop.getCount(), slot.getMaxStackSize() - slot.getCount());
                    slot.grow(moved);
                    drop.shrink(moved);
                }
            }
            if (!drop.isEmpty()) return; // full: wait until there is room
        }
        for (int i = 0; i < OUTPUT_SLOTS; i++) items.set(OUTPUT + i, output.get(i));
        growth = 0;
        setChanged();
    }

    /** Empty the output slots into the container below, if there is one. */
    private void exportBelow(ServerLevel level) {
        var below = level.getCapability(Capabilities.Item.BLOCK, worldPosition.below(), Direction.UP);
        if (below == null) return;
        boolean moved = false;
        for (int i = OUTPUT; i < SLOTS; i++) {
            ItemStack stack = getItem(i);
            if (stack.isEmpty()) continue;
            try (Transaction transaction = Transaction.openRoot()) {
                int inserted = below.insert(ItemResource.of(stack), stack.getCount(), transaction);
                transaction.commit();
                stack.shrink(inserted);
                moved |= inserted > 0;
            }
        }
        if (moved) setChanged();
    }

    /** What a grown plant gives. */
    private List<ItemStack> drops(ServerLevel level) {
        ItemStack plant = plant();
        Block block = blockOf(plant);
        RandomSource random = level.getRandom();
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        List<ItemStack> drops = new ArrayList<>();

        if (isTree(block)) {
            drops.add(new ItemStack(logFor(id), 2 + random.nextInt(3)));
            if (random.nextFloat() < 0.1F) drops.add(plant.copyWithCount(1));
            if (random.nextFloat() < 0.25F) drops.add(new ItemStack(Items.STICK, 1 + random.nextInt(2)));
            if ((block == Blocks.OAK_SAPLING || block == Blocks.DARK_OAK_SAPLING) && random.nextFloat() < 0.05F) {
                drops.add(new ItemStack(Items.APPLE));
            }
            return drops;
        }
        if (block instanceof StemBlock) {
            drops.add(new ItemStack(BuiltInRegistries.BLOCK.getValue(id.withPath(id.getPath().replace("_stem", "")))));
            return drops;
        }
        // Everything else drops what it would when fully grown in the world.
        drops.addAll(Block.getDrops(withAge(block.defaultBlockState(), 1), level, worldPosition, null, null, ItemStack.EMPTY));
        drops.removeIf(ItemStack::isEmpty);
        return drops;
    }

    /** The log a sapling grows: oak_sapling to oak_log, or ancient_sapling to ancient_log_0. */
    private static Block logFor(Identifier sapling) {
        String base = sapling.getPath().replace("_sapling", "").replace("_propagule", "");
        for (String name : List.of(base + "_log", base + "_log_0", base + "_stem")) {
            var log = BuiltInRegistries.BLOCK.getOptional(sapling.withPath(name));
            if (log.isPresent()) return log.get();
        }
        return Blocks.OAK_LOG; // azaleas and anything unknown
    }

    /** {@code state} with its age set to {@code progress} of the way to fully grown, if it has an age. */
    public static BlockState withAge(BlockState state, float progress) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty age && property.getName().equals("age")) {
                List<Integer> values = age.getPossibleValues();
                return state.setValue(age, values.get(Math.round(progress * (values.size() - 1))));
            }
        }
        return state;
    }

    // --------------------------------------------------
    // CONTAINER, SAVING AND SYNCING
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
    protected Component getDefaultName() {
        return Component.translatable("block.abracadabra.plant_pot");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new PlantPotMenu(id, inventory, this, data);
    }

    /** The soil and plant are drawn on the pot, so send changes to nearby players. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("growth", growth);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        growth = input.getIntOr("growth", 0);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
