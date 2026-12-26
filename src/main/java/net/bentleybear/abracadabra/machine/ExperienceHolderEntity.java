package net.bentleybear.abracadabra.machine;

import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.common.Tags;
import net.bentleybear.abracadabra.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Stores experience: collects orbs, takes and gives levels, and can keep players nearby at a set level. */
class ExperienceHolderEntity extends MachineBlockEntity {

    private int stored;

    ExperienceHolderEntity(MachineType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected int status() {
        return stored;
    }

    @Override
    boolean mayConfigure(Player player) {
        return !isSet(MachineSetting.OWNER_ONLY) || isOwner(player);
    }

    /** Points it takes to go from nothing to {@code level}. */
    public static int pointsFor(int level) {
        // The sum of what Player.getXpNeededForNextLevel gives for each level.
        long points = level <= 15 ? (long) level * level + 6L * level
                : level <= 30 ? (5L * level * level - 81L * level) / 2 + 360
                : (9L * level * level - 325L * level) / 2 + 2220;
        return (int) Math.min(points, Integer.MAX_VALUE);
    }

    /** The level {@code points} are enough for. */
    public static int levelFor(int points) {
        int level = 0;
        while (level < 20_000 && pointsFor(level + 1) <= points) level++;
        return level;
    }

    private static int points(Player player) {
        return pointsFor(player.experienceLevel) + Math.round(player.experienceProgress * player.getXpNeededForNextLevel());
    }

    /** Bring a player up or down to a number of points, as far as the stored experience allows. */
    private void moveTo(ServerPlayer player, int wanted) {
        int before = points(player);
        int change = Math.min(Math.max(wanted, 0) - before, stored);
        change = Math.max(change, stored - Integer.MAX_VALUE);
        if (change == 0) return;
        // Set the level outright: adding points one level at a time can end a hair short of a full level.
        int now = before + change;
        int level = levelFor(now);
        player.setExperienceLevels(level);
        player.setExperiencePoints(now - pointsFor(level));
        player.totalExperience = Math.max(0, player.totalExperience + change);
        stored -= change;
        setChanged();
    }

    /** One level per click, ten with shift, or everything with a right-click. */
    @Override
    protected void action(ServerPlayer player, MachineSetting setting, boolean all, boolean fast) {
        int levels = fast ? 10 : 1;
        if (setting == MachineSetting.STORE_XP) {
            // A part of a level goes first.
            int down = player.experienceProgress > 0 && !fast ? player.experienceLevel : player.experienceLevel - levels;
            moveTo(player, all ? 0 : pointsFor(Math.max(0, down)));
        } else {
            moveTo(player, all ? Integer.MAX_VALUE : pointsFor(player.experienceLevel + levels));
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        if (level.getGameTime() % 5 != 0 || !isActive()) return;
        if (isSet(MachineSetting.COLLECT_ORBS)) {
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, area())) {
                long points = (long) orb.getValue() * orb.count;
                if (!orb.isAlive() || stored + points > Integer.MAX_VALUE) continue;
                stored += (int) points;
                orb.discard();
                setChanged();
            }
        }
        int target = get(MachineSetting.TARGET_LEVEL);
        if (target > 0) {
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area(), player -> !player.isSpectator() && mayConfigure(player))) {
                moveTo(player, pointsFor(target));
            }
        }
        // It works all the time, so a pulse is only good for one go.
        finishRound();
    }

    // --------------------------------------------------
    // AS A FLUID: pipes and buckets move the experience as Liquid Experience, whole points at a time
    // --------------------------------------------------

    /** What most mods use. */
    private static final int MILLIBUCKETS_PER_POINT = 20;

    private final ResourceHandler<FluidResource> fluids = new ResourceHandler<>() {

        private final SnapshotJournal<Integer> journal = new SnapshotJournal<>() {
            @Override
            protected Integer createSnapshot() {
                return stored;
            }

            @Override
            protected void revertToSnapshot(Integer snapshot) {
                stored = snapshot;
            }

            @Override
            protected void onRootCommit(Integer original) {
                setChanged();
            }
        };

        @Override
        public int size() {
            return 1;
        }

        @Override
        public FluidResource getResource(int index) {
            return stored == 0 ? FluidResource.EMPTY : FluidResource.of(ModFluids.LIQUID_EXPERIENCE.fluid().get());
        }

        @Override
        public long getAmountAsLong(int index) {
            return (long) stored * MILLIBUCKETS_PER_POINT;
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            return (long) Integer.MAX_VALUE * MILLIBUCKETS_PER_POINT;
        }

        /** Takes other mods' experience too, but gives its own. */
        @Override
        public boolean isValid(int index, FluidResource resource) {
            return resource.getFluid().defaultFluidState().is(Tags.Fluids.EXPERIENCE);
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return isValid(index, resource) ? move(Math.min(amount / MILLIBUCKETS_PER_POINT, Integer.MAX_VALUE - stored), 1, transaction) : 0;
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return resource.equals(getResource(index)) ? move(Math.min(amount / MILLIBUCKETS_PER_POINT, stored), -1, transaction) : 0;
        }

        private int move(int points, int sign, TransactionContext transaction) {
            if (points <= 0) return 0;
            journal.updateSnapshots(transaction);
            stored += sign * points;
            return points * MILLIBUCKETS_PER_POINT;
        }
    };

    @Override
    ResourceHandler<FluidResource> fluids() {
        return fluids;
    }

    @Override
    protected int run(ServerLevel level) {
        return 0;
    }

    // The experience stays in the item when the block is broken.

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (stored > 0) components.set(Machines.STORED_EXPERIENCE.get(), stored);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        stored = components.getOrDefault(Machines.STORED_EXPERIENCE.get(), 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("experience", stored);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        stored = input.getIntOr("experience", 0);
    }
}
