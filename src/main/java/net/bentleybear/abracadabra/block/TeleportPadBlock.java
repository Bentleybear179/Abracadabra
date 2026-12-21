package net.bentleybear.abracadabra.block;

import java.util.Set;

import com.mojang.serialization.MapCodec;
import net.bentleybear.abracadabra.Abracadabra;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.extensions.IEntityExtension;

/**
 * A manually crafted departure pad and a generated, non-dropping return pad.
 * Travel is performed only by the logical server.
 */
public final class TeleportPadBlock extends Block {
    public static final MapCodec<TeleportPadBlock> CODEC = simpleCodec(TeleportPadBlock::new);
    public static final BooleanProperty RETURN_PAD = BooleanProperty.create("return_pad");
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 4, 16);
    private static final double PAD_HEIGHT = 0.25;

    private static final ResourceKey<Level> MINING = dimension("mining");
    private static final ResourceKey<Level> OTHER = dimension("other");
    private static final String MINING_ORIGIN = "abracadabra:mining_pad_origin";
    private static final String OTHER_ORIGIN = "abracadabra:other_pad_origin";
    private static final int[] SURFACE_OFFSETS = {0, 4, -4, 8, -8, 16, -16};

    public TeleportPadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(RETURN_PAD, false));
    }

    private static ResourceKey<Level> dimension(String name) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(Abracadabra.MODID, name));
    }

    /** Where a pad in this dimension takes you (shown by Jade), or null if pads don't work here. */
    public static ResourceKey<Level> destination(ResourceKey<Level> from) {
        if (from.equals(Level.OVERWORLD)) return MINING;
        if (from.equals(Level.NETHER)) return OTHER;
        if (from.equals(MINING)) return Level.OVERWORLD;
        if (from.equals(OTHER)) return Level.NETHER;
        return null;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RETURN_PAD);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel source)) {
            return InteractionResult.PASS;
        }

        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()
                || !player.getOffhandItem().isEmpty()) {
            message(serverPlayer, "instructions");
            return InteractionResult.SUCCESS_SERVER;
        }
        if (player.isPassenger() || player.isVehicle() || player.isSpectator()) {
            message(serverPlayer, "unsafe_player");
            return InteractionResult.SUCCESS_SERVER;
        }
        if (player.isOnPortalCooldown()) {
            message(serverPlayer, "cooldown");
            return InteractionResult.SUCCESS_SERVER;
        }

        ResourceKey<Level> current = source.dimension();
        if (current.equals(Level.OVERWORLD)) {
            depart(serverPlayer, source, pos, MINING, MINING_ORIGIN);
        } else if (current.equals(Level.NETHER)) {
            depart(serverPlayer, source, pos, OTHER, OTHER_ORIGIN);
        } else if (current.equals(MINING)) {
            returnHome(serverPlayer, source, Level.OVERWORLD, MINING_ORIGIN);
        } else if (current.equals(OTHER)) {
            returnHome(serverPlayer, source, Level.NETHER, OTHER_ORIGIN);
        } else {
            message(serverPlayer, "unsupported_dimension");
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    private void depart(ServerPlayer player, ServerLevel source, BlockPos origin,
                        ResourceKey<Level> destinationKey, String originKey) {
        ServerLevel destination = source.getServer().getLevel(destinationKey);
        if (destination == null) {
            message(player, "missing_dimension");
            return;
        }

        BlockPos pad = findSurface(destination, origin);
        if (pad == null) {
            message(player, "no_safe_landing");
            return;
        }

        // Never overwrite terrain or a player's build. Existing pads can be reused.
        if (!destination.getBlockState(pad).is(this)) {
            if (!destination.setBlock(pad, defaultBlockState().setValue(RETURN_PAD, true), Block.UPDATE_ALL)) {
                message(player, "no_safe_landing");
                return;
            }
        }

        if (!safePad(destination, pad)) {
            message(player, "no_safe_landing");
            return;
        }

        if (teleport(player, destination, Vec3.atBottomCenterOf(pad).add(0, PAD_HEIGHT, 0))) {
            persistentData(player).putLong(originKey, origin.asLong());
            message(player, destinationKey.equals(MINING) ? "arrived_mining" : "arrived_other");
        }
    }

    private void returnHome(ServerPlayer player, ServerLevel source, ResourceKey<Level> originDimension,
                            String originKey) {
        ServerLevel destination = source.getServer().getLevel(originDimension);
        CompoundTag data = persistentData(player);
        var storedOrigin = data.getLong(originKey);
        Vec3 landing = null;

        if (destination != null && storedOrigin.isPresent()) {
            BlockPos origin = BlockPos.of(storedOrigin.get());
            landing = findReturnLanding(destination, origin);
        }

        // Players entering by command, or whose departure pad was obstructed,
        // can still escape safely. Never send an untracked player to the Nether roof.
        boolean fallback = landing == null;
        if (fallback) {
            destination = source.getServer().overworld();
            BlockPos surface = findSurface(destination, destination.getRespawnData().pos());
            if (surface != null) {
                landing = Vec3.atBottomCenterOf(surface);
                if (destination.getBlockState(surface).is(this)) {
                    landing = landing.add(0, PAD_HEIGHT, 0);
                }
            }
        }

        if (landing == null || destination == null) {
            message(player, "no_safe_landing");
            return;
        }
        if (teleport(player, destination, landing)) {
            data.remove(originKey);
            message(player, fallback ? "returned_spawn" : "returned");
        }
    }

    private Vec3 findReturnLanding(ServerLevel destination, BlockPos origin) {
        if (!destination.isInWorldBounds(origin) || !destination.getWorldBorder().isWithinBounds(origin)) {
            return null;
        }
        destination.getChunk(origin.getX() >> 4, origin.getZ() >> 4);
        if (safePad(destination, origin)) {
            return Vec3.atBottomCenterOf(origin).add(0, PAD_HEIGHT, 0);
        }
        // The departure pad may have been removed. Search a bounded area at its
        // original elevation, not the heightmap (which could select the Nether roof).
        for (int dy : new int[] {0, 1, -1, 2, -2}) {
            for (int dx : new int[] {0, 1, -1, 2, -2}) {
                for (int dz : new int[] {0, 1, -1, 2, -2}) {
                    BlockPos feet = origin.offset(dx, dy, dz);
                    if (safeStanding(destination, feet)) {
                        return Vec3.atBottomCenterOf(feet);
                    }
                }
            }
        }
        return null;
    }

    /** Finds an empty surface or an existing usable pad, within a bounded radius. */
    private BlockPos findSurface(ServerLevel level, BlockPos near) {
        for (int dx : SURFACE_OFFSETS) {
            for (int dz : SURFACE_OFFSETS) {
                int x = near.getX() + dx;
                int z = near.getZ() + dz;
                if (!level.getWorldBorder().isWithinBounds(x + 0.5, z + 0.5)) {
                    continue;
                }
                level.getChunk(x >> 4, z >> 4);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos feet = new BlockPos(x, y, z);

                if (safePad(level, feet.below())) {
                    return feet.below();
                }
                if (safeStanding(level, feet) && clear(level, feet.above(2))) {
                    return feet;
                }
            }
        }
        return null;
    }

    private boolean safePad(ServerLevel level, BlockPos pad) {
        return inBounds(level, pad) && level.getBlockState(pad).is(this)
                && clear(level, pad.above()) && clear(level, pad.above(2));
    }

    private static boolean safeStanding(ServerLevel level, BlockPos feet) {
        if (!clear(level, feet) || !clear(level, feet.above()) || !inBounds(level, feet.below())) {
            return false;
        }
        BlockPos floorPos = feet.below();
        BlockState floor = level.getBlockState(floorPos);
        return floor.getFluidState().isEmpty()
                && floor.isFaceSturdy(level, floorPos, Direction.UP)
                && !floor.is(Blocks.MAGMA_BLOCK) && !floor.is(Blocks.CACTUS)
                && !floor.is(Blocks.CAMPFIRE) && !floor.is(Blocks.SOUL_CAMPFIRE)
                && !floor.is(Blocks.POWDER_SNOW);
    }

    private static boolean clear(ServerLevel level, BlockPos pos) {
        return inBounds(level, pos) && level.getBlockState(pos).isAir();
    }

    private static boolean inBounds(ServerLevel level, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos);
    }

    private static CompoundTag persistentData(ServerPlayer player) {
        return ((IEntityExtension) player).getPersistentData();
    }

    private static boolean teleport(ServerPlayer player, ServerLevel destination, Vec3 pos) {
        if (!player.teleportTo(destination, pos.x, pos.y, pos.z, Set.of(),
                player.getYRot(), player.getXRot(), true)) {
            message(player, "travel_cancelled");
            return false;
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        player.setPortalCooldown(20);
        return true;
    }

    private static void message(ServerPlayer player, String key) {
        player.sendSystemMessage(Component.translatable("message.abracadabra.teleport_pad." + key), true);
    }
}
