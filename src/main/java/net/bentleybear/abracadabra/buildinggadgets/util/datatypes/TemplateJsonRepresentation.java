package net.bentleybear.abracadabra.buildinggadgets.util.datatypes;

import net.bentleybear.abracadabra.buildinggadgets.util.BGTags;
import net.bentleybear.abracadabra.buildinggadgets.util.VecHelpers;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class TemplateJsonRepresentation {
    public static final int B1_BYTE_MASK = 255;
    public static final int B2_BYTE_MASK = 65535;
    public static final int B3_BYTE_MASK = 16777215;
    public final JsonObject header;
    public final String body;

    private TemplateJsonRepresentation(JsonObject header, String body) {
        this.header = header;
        this.body = body;
    }

    public static ArrayList<StatePos> deserialize(CompoundTag nbt, BlockPos startPos, BlockPos endPos) {
        ArrayList<StatePos> statePosList = new ArrayList<>();
        ListTag posList = nbt.getListOrEmpty("pos");
        ListTag stateList = nbt.getListOrEmpty("data");
        HashMap<BlockPos, BlockState> tempMap = new HashMap<>();

        for (Tag inbt : posList) {
            LongTag longNBT = (LongTag)inbt;
            BlockPos pos = posFromLong(longNBT.longValue());
            int stateID = readStateId(longNBT.longValue());
            BlockState blockState = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, stateList.getCompoundOrEmpty(stateID).getCompoundOrEmpty("state"));
            tempMap.put(pos, blockState);
        }

        AABB area = VecHelpers.aabbFromBlockPos(startPos, endPos);
        BlockPos.betweenClosedStream(area).map(BlockPos::immutable).forEach(posx -> {
            BlockState blockStatex = tempMap.getOrDefault(posx, Blocks.AIR.defaultBlockState());
            if (blockStatex.isAir()) {
                statePosList.add(new StatePos(blockStatex, posx));
            } else if (blockStatex.is(BGTags.BGDENY)) {
                statePosList.add(new StatePos(Blocks.AIR.defaultBlockState(), posx));
            } else if (blockStatex.getBlock().defaultDestroyTime() < 0.0F) {
                statePosList.add(new StatePos(Blocks.AIR.defaultBlockState(), posx));
            } else if (!blockStatex.getFluidState().isEmpty() && !blockStatex.getFluidState().isSource()) {
                statePosList.add(new StatePos(Blocks.AIR.defaultBlockState(), posx));
            } else {
                statePosList.add(new StatePos(blockStatex, posx));
            }
        });
        return statePosList;
    }

    public static BlockPos posFromLong(long serialized) {
        int x = (int)(serialized >> 24 & 65535L);
        int y = (int)(serialized >> 16 & 255L);
        int z = (int)(serialized & 65535L);
        return new BlockPos(x, y, z);
    }

    public static int readStateId(long serialized) {
        return (int)(serialized >> 40 & 16777215L);
    }
}
