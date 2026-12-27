package net.bentleybear.abracadabra.ability;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.item.GemGearItem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.transfer.item.ItemUtil;

/**
 * The mining abilities. Extra blocks are broken through the player's own game mode, so
 * protection mods, drops and the other abilities (Smelter, Drops Teleport) all apply.
 */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class MiningAbilities {

    private MiningAbilities() {
    }

    private static final int VEIN_LIMIT = 64;
    private static final int TREE_LIMIT = 256;
    private static final int LAWN_RADIUS = 5;
    private static final int SKY_LIMIT = 64;

    /** Set while breaking the extra blocks, so they don't set off abilities themselves. */
    private static boolean breakingExtra;

    @SubscribeEvent
    static void onBreak(BreakBlockEvent event) {
        if (breakingExtra || !(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        ItemStack tool = player.getMainHandItem();
        Abilities abilities = ModAbilities.working(tool);
        if (abilities.settings().isEmpty()) return;

        BlockPos origin = event.getPos();
        BlockState state = event.getState();
        Set<BlockPos> extra = new LinkedHashSet<>();

        int hammer = abilities.setting(Ability.HAMMER);
        if (hammer > 0 && !player.isShiftKeyDown()) {
            HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
            if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
                extra.addAll(hammerArea(level, origin, blockHit.getDirection(), hammer, tool));
            }
        }
        if (abilities.isOn(Ability.ORE_MINER) && state.is(Tags.BlockItems.ORES.block())) {
            extra.addAll(connected(level, origin, s -> s.is(state.getBlock()), VEIN_LIMIT));
        }
        if (abilities.isOn(Ability.TREE_FELLER) && state.is(BlockTags.LOGS)) {
            extra.addAll(connected(level, origin, s -> s.is(BlockTags.LOGS), TREE_LIMIT));
        }
        if (abilities.isOn(Ability.LEAF_BREAKER) && state.is(BlockTags.LEAVES)) {
            extra.addAll(connected(level, origin, s -> s.is(BlockTags.LEAVES), TREE_LIMIT));
        }
        if (abilities.isOn(Ability.LAWNMOWER) && isPlant(state)) {
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-LAWN_RADIUS, -1, -LAWN_RADIUS),
                    origin.offset(LAWN_RADIUS, 1, LAWN_RADIUS))) {
                if (isPlant(level.getBlockState(pos))) extra.add(pos.immutable());
            }
        }
        if (abilities.isOn(Ability.SKY_SWEEPER) && state.getBlock() instanceof FallingBlock) {
            BlockPos above = origin.above();
            for (int i = 0; i < SKY_LIMIT && level.getBlockState(above).getBlock() instanceof FallingBlock; i++) {
                extra.add(above);
                above = above.above();
            }
        }
        extra.remove(origin);
        if (extra.isEmpty()) return;

        breakingExtra = true;
        try {
            for (BlockPos pos : extra) {
                // Keep some power for the block that was hit, which breaks last and may drop nothing without.
                if (player.getMainHandItem() != tool || tool.isEmpty() || !player.hasInfiniteMaterials() && GemGearItem.onLastBlock(tool)) break;
                player.gameMode.destroyBlock(pos);
            }
        } finally {
            breakingExtra = false;
        }
    }

    /** A square of side 3, 5 or 7 facing the side of the block that was hit. Also used for the outline overlay. */
    public static Set<BlockPos> hammerArea(Level level, BlockPos origin, Direction face, int setting, ItemStack tool) {
        Set<BlockPos> area = new LinkedHashSet<>();
        Direction.Axis axis = face.getAxis();
        int r = setting; // 1, 2, 3 -> 3x3, 5x5, 7x7
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                BlockPos pos = switch (axis) {
                    case X -> origin.offset(0, a, b);
                    case Y -> origin.offset(a, 0, b);
                    case Z -> origin.offset(a, b, 0);
                };
                BlockState state = level.getBlockState(pos);
                if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0 && tool.isCorrectToolForDrops(state)) {
                    area.add(pos);
                }
            }
        }
        return area;
    }

    /** Blocks touching {@code origin} (corners included) that match, up to {@code limit}. */
    private static Set<BlockPos> connected(Level level, BlockPos origin, Predicate<BlockState> matches, int limit) {
        Set<BlockPos> found = new LinkedHashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin);
        found.add(origin);
        while (!queue.isEmpty() && found.size() < limit) {
            BlockPos pos = queue.poll();
            for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (found.size() >= limit) break;
                if (!found.contains(next) && matches.test(level.getBlockState(next))) {
                    BlockPos copy = next.immutable();
                    found.add(copy);
                    queue.add(copy);
                }
            }
        }
        return found;
    }

    /** Grass, flowers and other plants you can walk through. */
    private static boolean isPlant(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty()
                && (state.canBeReplaced() || state.is(BlockTags.FLOWERS) || state.is(BlockTags.SAPLINGS));
    }

    @SubscribeEvent
    static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack tool = event.getEntity().getMainHandItem();
        if (ModAbilities.isOn(tool, Ability.INSTANT_BREAK) && tool.isCorrectToolForDrops(event.getState())) {
            event.setNewSpeed(Float.MAX_VALUE);
        }
    }

    @SubscribeEvent
    static void onBlockDrops(BlockDropsEvent event) {
        ItemStack tool = event.getTool();
        ServerLevel level = event.getLevel();
        if (ModAbilities.isOn(tool, Ability.SMELTER)) {
            for (ItemEntity drop : event.getDrops()) cook(level, drop, RecipeType.SMELTING);
        }
        if (ModAbilities.isOn(tool, Ability.DROP_TELEPORT)) {
            teleport(level, tool, event.getDrops());
        }
    }

    /** Smelts or smokes a drop, if it has a recipe for that. */
    private static void cook(ServerLevel level, ItemEntity drop, RecipeType<? extends AbstractCookingRecipe> type) {
        ItemStack stack = drop.getItem();
        level.recipeAccess().getRecipeFor(type, new SingleRecipeInput(stack), level).ifPresent(recipe -> {
            ItemStack cooked = recipe.value().assemble(new SingleRecipeInput(stack));
            cooked.setCount(cooked.getCount() * stack.getCount());
            drop.setItem(cooked);
        });
    }

    @SubscribeEvent
    static void onMobDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        ItemStack weapon = player.getMainHandItem();
        if (ModAbilities.isOn(weapon, Ability.SMOKER)) {
            for (ItemEntity drop : event.getDrops()) cook(level, drop, RecipeType.SMOKING);
        }
        if (ModAbilities.isOn(weapon, Ability.DROP_TELEPORT)) teleport(level, weapon, event.getDrops());
    }

    /** Moves drops into the tool's bound inventory; whatever doesn't fit stays on the ground. */
    private static void teleport(ServerLevel level, ItemStack tool, Iterable<ItemEntity> drops) {
        GlobalPos target = tool.get(ModAbilities.DROP_TARGET.get());
        if (target == null) return;
        ServerLevel targetLevel = level.getServer().getLevel(target.dimension());
        if (targetLevel == null) return;
        var inventory = targetLevel.getCapability(Capabilities.Item.BLOCK, target.pos(), null);
        if (inventory == null) return;
        var iterator = drops.iterator();
        while (iterator.hasNext()) {
            ItemEntity drop = iterator.next();
            ItemStack left = ItemUtil.insertItemReturnRemaining(inventory, drop.getItem(), false, null);
            if (left.isEmpty()) iterator.remove();
            else drop.setItem(left);
        }
    }

    /** Sneak-right-clicking an inventory with a Drops Teleport tool binds the tool to it. */
    @SubscribeEvent
    static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack tool = event.getItemStack();
        if (opensSettings(player, tool, event.getLevel(), event.getPos())) {
            openSettings(event.getLevel(), event.getHand());
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        if (!player.isShiftKeyDown() || !ModAbilities.get(tool).has(Ability.DROP_TELEPORT)) return;
        if (event.getLevel().getBlockEntity(event.getPos()) == null) return;
        if (!(event.getLevel() instanceof ServerLevel level)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        BlockPos pos = event.getPos();
        if (level.getCapability(Capabilities.Item.BLOCK, pos, null) == null) return;
        tool.set(ModAbilities.DROP_TARGET.get(), GlobalPos.of(level.dimension(), pos));
        player.sendSystemMessage(Component.translatable("message.abracadabra.drop_target_set",
                level.getBlockState(pos).getBlock().getName(), pos.getX(), pos.getY(), pos.getZ()));
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
    }

    /**
     * Sneak-right-clicking upgraded gear in the air opens the settings screen (instead of equipping armor), and
     * right-clicking a tool uses its abilities. A block that does something when clicked goes first.
     */
    @SubscribeEvent
    static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (opensSettings(event.getEntity(), event.getItemStack(), event.getLevel(), null)) {
            openSettings(event.getLevel(), event.getHand());
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        } else if (event.getHand() == InteractionHand.MAIN_HAND && !event.getEntity().isShiftKeyDown() && !event.getEntity().isSpectator()
                && ActiveAbilities.rightClick(event.getEntity(), event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /**
     * Whether a sneak-right-click opens the settings screen. Not when a Drops Teleport tool
     * is clicked on a block entity, which binds the tool to it instead.
     */
    private static boolean opensSettings(Player player, ItemStack stack, Level level, BlockPos pos) {
        Abilities abilities = ModAbilities.get(stack);
        if (!player.isShiftKeyDown() || !ModAbilities.hasSettings(stack)) return false;
        return pos == null || !abilities.has(Ability.DROP_TELEPORT) || level.getBlockEntity(pos) == null;
    }

    private static void openSettings(Level level, InteractionHand hand) {
        if (level.isClientSide()) ModAbilities.openSettings.accept(hand);
    }

    /** Fortune, Efficiency and Silk Touch upgrades act as the enchantments while switched on. */
    @SubscribeEvent
    static void onEnchantmentLevel(GetEnchantmentLevelEvent event) {
        if (event.getStack() instanceof ItemStack stack && GemGearItem.isDead(stack)) return;
        Abilities abilities = event.getStack().getOrDefault(ModAbilities.ABILITIES.get(), Abilities.NONE);
        int fortune = abilities.setting(Ability.FORTUNE);
        if (fortune > 0 && event.isTargetting(Enchantments.FORTUNE)) {
            event.getHolder(Enchantments.FORTUNE).ifPresent(holder -> event.getEnchantments().upgrade(holder, fortune));
        }
        int efficiency = abilities.setting(Ability.EFFICIENCY);
        if (efficiency > 0 && event.isTargetting(Enchantments.EFFICIENCY)) {
            event.getHolder(Enchantments.EFFICIENCY).ifPresent(holder -> event.getEnchantments().upgrade(holder, efficiency));
        }
        if (abilities.isOn(Ability.SILK_TOUCH) && event.isTargetting(Enchantments.SILK_TOUCH)) {
            event.getHolder(Enchantments.SILK_TOUCH).ifPresent(holder -> event.getEnchantments().upgrade(holder, 1));
        }
    }
}
