package net.bentleybear.abracadabra.buildinggadgets.util.datatypes;

import net.bentleybear.abracadabra.buildinggadgets.util.GadgetUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.ItemStackKey;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

public class StatePos {
    public BlockState state;
    public BlockPos pos;

    public StatePos(BlockState state, BlockPos pos) {
        this.state = state;
        this.pos = pos;
    }

    public StatePos(CompoundTag compoundTag) {
        if (!compoundTag.contains("blockstate") || !compoundTag.contains("blockpos")) {
            this.state = null;
            this.pos = null;
        }

        this.state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, compoundTag.getCompoundOrEmpty("blockstate"));
        this.pos = BlockPos.of(compoundTag.getLongOr("blockpos", 0L));
    }

    public StatePos(CompoundTag compoundTag, ArrayList<BlockState> blockStates) {
        if (!compoundTag.contains("blockstateshort") || !compoundTag.contains("blockpos")) {
            this.state = null;
            this.pos = null;
        }

        this.state = blockStates.get(compoundTag.getShortOr("blockstateshort", (short)0));
        this.pos = BlockPos.of(compoundTag.getLongOr("blockpos", 0L));
    }

    public CompoundTag getTag() {
        CompoundTag compoundTag = new CompoundTag();
        compoundTag.put("blockstate", NbtUtils.writeBlockState(this.state));
        compoundTag.putLong("blockpos", this.pos.asLong());
        return compoundTag;
    }

    public CompoundTag getTag(ArrayList<BlockState> blockStates) {
        CompoundTag compoundTag = new CompoundTag();
        compoundTag.putShort("blockstateshort", (short)blockStates.indexOf(this.state));
        compoundTag.putLong("blockpos", this.pos.asLong());
        return compoundTag;
    }

    public static ArrayList<BlockState> getBlockStateMap(ArrayList<StatePos> list) {
        ArrayList<BlockState> blockStateMap = new ArrayList<>();

        for (StatePos statePos : list) {
            if (!blockStateMap.contains(statePos.state)) {
                blockStateMap.add(statePos.state);
            }
        }

        return blockStateMap;
    }

    public static ArrayList<StatePos> rotate90Degrees(ArrayList<StatePos> list, ArrayList<TagPos> tagListMutable) {
        ArrayList<StatePos> rotatedList = new ArrayList<>();
        if (list != null && !list.isEmpty()) {
            boolean tags = tagListMutable != null && !tagListMutable.isEmpty();
            Map<BlockPos, CompoundTag> tagMap = new HashMap<>();
            if (tags) {
                tagMap = tagListMutable.stream().collect(Collectors.toMap(e -> e.pos, e -> e.tag));
            }

            for (StatePos statePos : list) {
                BlockPos oldPos = statePos.pos;
                BlockState oldState = statePos.state;
                BlockState newState = oldState.rotate(Rotation.CLOCKWISE_90);
                BlockPos newPos = new BlockPos(-oldPos.getZ(), oldPos.getY(), oldPos.getX());
                if (tags && tagMap.get(statePos.pos) != null) {
                    CompoundTag tempTag = tagMap.get(statePos.pos);
                    tagMap.remove(statePos.pos);
                    tagMap.put(newPos, tempTag);
                }

                rotatedList.add(new StatePos(newState, newPos));
            }

            if (tags) {
                tagListMutable.clear();

                for (Entry<BlockPos, CompoundTag> entry : tagMap.entrySet()) {
                    tagListMutable.add(new TagPos(entry.getValue(), entry.getKey()));
                }
            }

            return rotatedList;
        } else {
            return rotatedList;
        }
    }

    public static Map<ItemStackKey, Integer> getItemList(ArrayList<StatePos> list, Level level, Player player) {
        Map<ItemStackKey, Integer> itemList = new Object2IntOpenHashMap<>();
        if (list != null && !list.isEmpty()) {
            for (StatePos statePos : list) {
                ItemStackKey itemStackKey = new ItemStackKey(GadgetUtils.getItemForBlock(statePos.state, level, BlockPos.ZERO, player), true);
                if (!itemList.containsKey(itemStackKey)) {
                    itemList.put(itemStackKey, 1);
                } else {
                    itemList.put(itemStackKey, itemList.get(itemStackKey) + 1);
                }
            }

            return itemList;
        } else {
            return itemList;
        }
    }

    public static ListTag getBlockStateNBT(ArrayList<BlockState> blockStateMap) {
        ListTag listTag = new ListTag();

        for (BlockState blockState : blockStateMap) {
            listTag.add(NbtUtils.writeBlockState(blockState));
        }

        return listTag;
    }

    public static ArrayList<BlockState> getBlockStateMapFromNBT(ListTag listTag) {
        ArrayList<BlockState> blockStateMap = new ArrayList<>();

        for (int i = 0; i < listTag.size(); i++) {
            BlockState blockState = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, listTag.getCompoundOrEmpty(i));
            blockStateMap.add(blockState);
        }

        return blockStateMap;
    }

    @Override
    public boolean equals(Object obj) {
        return !(obj instanceof StatePos) ? false : ((StatePos)obj).state.equals(this.state) && ((StatePos)obj).pos.equals(this.pos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.state, this.pos);
    }
}
