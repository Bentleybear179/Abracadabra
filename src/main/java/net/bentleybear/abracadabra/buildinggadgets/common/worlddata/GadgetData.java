package net.bentleybear.abracadabra.buildinggadgets.common.worlddata;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.util.VecHelpers;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.TagPos;
import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

public class GadgetData extends SavedData {
    private static final Codec<StatePos> STATEPOS_CODEC = CompoundTag.CODEC.xmap(StatePos::new, StatePos::getTag);
    private static final Codec<TagPos> TAGPOS_CODEC = CompoundTag.CODEC.xmap(TagPos::new, TagPos::getTag);
    private static final Codec<ArrayList<StatePos>> FLAT_STATEPOS_LIST_CODEC = STATEPOS_CODEC.listOf().xmap(ArrayList::new, l -> (List<StatePos>)l);
    private static final Codec<ArrayList<StatePos>> PACKED_STATEPOS_LIST_CODEC = CompoundTag.CODEC
        .xmap(GadgetData::statePosListFromNBTMapArray, GadgetData::statePosListToNBTMapArray);
    private static final Codec<ArrayList<TagPos>> TAGPOS_LIST_CODEC = TAGPOS_CODEC.listOf().xmap(ArrayList::new, l -> (List<TagPos>)l);
    private static final Codec<HashMap<UUID, ArrayList<StatePos>>> UNDO_MAP_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, FLAT_STATEPOS_LIST_CODEC)
        .xmap(HashMap::new, m -> (Map<UUID, ArrayList<StatePos>>)m);
    private static final Codec<HashMap<UUID, ArrayList<StatePos>>> COPY_MAP_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, PACKED_STATEPOS_LIST_CODEC)
        .xmap(HashMap::new, m -> (Map<UUID, ArrayList<StatePos>>)m);
    private static final Codec<HashMap<UUID, ArrayList<TagPos>>> TE_MAP_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, TAGPOS_LIST_CODEC)
        .xmap(HashMap::new, m -> (Map<UUID, ArrayList<TagPos>>)m);
    private static final Codec<BiMap<UUID, String>> REDPRINT_MAP_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.STRING).xmap(m -> {
        BiMap<UUID, String> bi = HashBiMap.create();
        bi.putAll((Map<? extends UUID, ? extends String>)m);
        return bi;
    }, bi -> (Map<UUID, String>)bi);
    public static final Codec<GadgetData> CODEC = RecordCodecBuilder.create(
        i -> i.group(
                UNDO_MAP_CODEC.optionalFieldOf("undolist", new HashMap<>()).forGetter(d -> d.undoList),
                COPY_MAP_CODEC.optionalFieldOf("copypaste", new HashMap<>()).forGetter(d -> d.copyPasteLookup),
                TE_MAP_CODEC.optionalFieldOf("temaptag", new HashMap<>()).forGetter(d -> d.teMap),
                REDPRINT_MAP_CODEC.optionalFieldOf("redprinttag", HashBiMap.create()).forGetter(d -> d.redprintLookup)
            )
            .apply(i, GadgetData::new)
    );
    public static final SavedDataType<GadgetData> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(Abracadabra.MODID, "building_gadgets"),
        () -> new GadgetData(new HashMap<>(), new HashMap<>(), new HashMap<>(), HashBiMap.create()),
        CODEC
    );
    private final HashMap<UUID, ArrayList<StatePos>> undoList;
    private final HashMap<UUID, ArrayList<StatePos>> copyPasteLookup;
    private final HashMap<UUID, ArrayList<TagPos>> teMap;
    private final BiMap<UUID, String> redprintLookup;

    public GadgetData(
        HashMap<UUID, ArrayList<StatePos>> undoList,
        HashMap<UUID, ArrayList<StatePos>> copyPasteLookup,
        HashMap<UUID, ArrayList<TagPos>> teMap,
        BiMap<UUID, String> redprintLookup
    ) {
        this.undoList = new HashMap<>(undoList);
        this.copyPasteLookup = new HashMap<>(copyPasteLookup);
        this.teMap = new HashMap<>(teMap);
        this.redprintLookup = HashBiMap.create(redprintLookup);
    }

    public boolean addToRedprints(UUID uuid, String name) {
        if (this.redprintLookup.containsKey(uuid)) {
            return false;
        }

        if (this.redprintLookup.containsValue(name)) {
            return false;
        }

        this.redprintLookup.put(uuid, name);
        return true;
    }

    public boolean removeFromRedprints(String name) {
        if (this.redprintLookup.containsValue(name)) {
            UUID uuid = this.redprintLookup.inverse().get(name);
            this.redprintLookup.remove(uuid);
            this.copyPasteLookup.remove(uuid);
            this.teMap.remove(uuid);
            return true;
        } else {
            return false;
        }
    }

    public UUID getRedprintUUIDfromName(String name) {
        return this.redprintLookup.containsValue(name) ? this.redprintLookup.inverse().get(name) : null;
    }

    public BiMap<UUID, String> getRedprintLookup() {
        return this.redprintLookup;
    }

    public boolean containsUndoList(UUID uuid) {
        return this.undoList.containsKey(uuid);
    }

    public void addToUndoList(UUID uuid, ArrayList<StatePos> list, Level level) {
        this.undoList.put(uuid, list);
        this.setDirty();
    }

    public void removeFromUndoList(UUID uuid) {
        this.undoList.remove(uuid);
        this.setDirty();
    }

    public void addToCopyPaste(UUID uuid, ArrayList<StatePos> list) {
        this.copyPasteLookup.put(uuid, list);
        this.setDirty();
    }

    public void addToTEMap(UUID uuid, ArrayList<TagPos> list) {
        this.teMap.put(uuid, list);
        this.setDirty();
    }

    public ArrayList<StatePos> getCopyPasteList(UUID uuid, boolean remove) {
        ArrayList<StatePos> returnList = this.copyPasteLookup.get(uuid);
        if (remove) {
            returnList = this.copyPasteLookup.remove(uuid);
            this.setDirty();
        }

        return returnList;
    }

    public CompoundTag getCopyPasteListAsNBTMap(UUID uuid, boolean remove) {
        return statePosListToNBTMapArray(this.getCopyPasteList(uuid, remove));
    }

    public ArrayList<StatePos> peekUndoList(UUID uuid) {
        ArrayList<StatePos> posList = this.undoList.getOrDefault(uuid, new ArrayList<>());
        this.setDirty();
        return posList;
    }

    public ArrayList<StatePos> popUndoList(UUID uuid) {
        ArrayList<StatePos> posList = this.undoList.remove(uuid);
        this.setDirty();
        return posList == null ? new ArrayList<>() : posList;
    }

    public ArrayList<TagPos> peekTEMap(UUID uuid) {
        return this.teMap.get(uuid);
    }

    public ArrayList<TagPos> getTEMap(UUID uuid) {
        ArrayList<TagPos> tagList = this.teMap.remove(uuid);
        this.setDirty();
        return tagList;
    }

    public static CompoundTag statePosListToNBTMapArray(ArrayList<StatePos> list) {
        CompoundTag tag = new CompoundTag();
        if (list != null && !list.isEmpty()) {
            ArrayList<BlockState> blockStateMap = StatePos.getBlockStateMap(list);
            ListTag blockStateMapList = StatePos.getBlockStateNBT(blockStateMap);
            int[] blocklist = new int[list.size()];
            int[] counter = new int[]{0};
            BlockPos start = list.get(0).pos;
            BlockPos end = list.get(list.size() - 1).pos;
            AABB aabb = VecHelpers.aabbFromBlockPos(start, end);
            Map<BlockPos, BlockState> blockStateByPos = list.stream().collect(Collectors.toMap(e -> e.pos, e -> e.state));
            BlockPos.betweenClosedStream(aabb).map(BlockPos::immutable).forEach(pos -> {
                BlockState blockState = blockStateByPos.get(pos);
                blocklist[counter[0]++] = blockStateMap.indexOf(blockState);
            });
            tag.put("startpos", writeBlockPos(start));
            tag.put("endpos", writeBlockPos(end));
            tag.put("blockstatemap", blockStateMapList);
            tag.putIntArray("statelist", blocklist);
            return tag;
        } else {
            return tag;
        }
    }

    public static BlockPos readBlockPos(CompoundTag compoundTag, String pKey) {
        if (!compoundTag.contains(pKey)) {
            return BlockPos.ZERO;
        }

        CompoundTag tag = compoundTag.getCompoundOrEmpty(pKey);
        return new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", 0), tag.getIntOr("Z", 0));
    }

    public static CompoundTag writeBlockPos(BlockPos pPos) {
        CompoundTag compoundtag = new CompoundTag();
        compoundtag.putInt("X", pPos.getX());
        compoundtag.putInt("Y", pPos.getY());
        compoundtag.putInt("Z", pPos.getZ());
        return compoundtag;
    }

    public static ArrayList<StatePos> statePosListFromNBTMapArray(CompoundTag tag) {
        ArrayList<StatePos> statePosList = new ArrayList<>();
        if (tag.contains("blockstatemap") && tag.contains("statelist")) {
            ArrayList<BlockState> blockStateMap = StatePos.getBlockStateMapFromNBT(tag.getListOrEmpty("blockstatemap"));
            BlockPos start = readBlockPos(tag, "startpos");
            BlockPos end = readBlockPos(tag, "endpos");
            AABB aabb = VecHelpers.aabbFromBlockPos(start, end);
            int[] blocklist = tag.getIntArray("statelist").orElse(new int[0]);
            int[] counter = new int[]{0};
            BlockPos.betweenClosedStream(aabb).map(BlockPos::immutable).forEach(pos -> {
                int blockStateLookup = blocklist[counter[0]++];
                BlockState blockState = blockStateMap.get(blockStateLookup);
                statePosList.add(new StatePos(blockState, pos));
            });
            return statePosList;
        } else {
            return statePosList;
        }
    }

    public static GadgetData get(ServerLevel world) {
        GadgetData bg2Data = world.getDataStorage().computeIfAbsent(TYPE);
        bg2Data.setDirty();
        return bg2Data;
    }
}
