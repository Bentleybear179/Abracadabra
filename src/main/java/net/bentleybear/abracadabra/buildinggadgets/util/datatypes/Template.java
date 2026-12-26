package net.bentleybear.abracadabra.buildinggadgets.util.datatypes;

import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.util.ItemStackKey;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

public class Template {
    public String name;
    public String statePosArrayList;
    public Map<String, Integer> requiredItems = new Object2IntOpenHashMap<>();

    public Template(String name, ArrayList<StatePos> statePosArrayList) {
        this.name = name;
        this.statePosArrayList = GadgetData.statePosListToNBTMapArray(statePosArrayList).toString();
        Map<ItemStackKey, Integer> requiredItemsTemp = StatePos.getItemList(statePosArrayList, Minecraft.getInstance().level, Minecraft.getInstance().player);

        for (Entry<ItemStackKey, Integer> entry : requiredItemsTemp.entrySet()) {
            if (!entry.getKey().getStack().isEmpty()) {
                this.requiredItems
                    .put(entry.getKey().item.value().getCreatorModId(entry.getKey().getStack()) + ":" + entry.getKey().item.toString(), entry.getValue());
            }
        }
    }

    public void replaceBlocks(BlockState sourceState, BlockState targetState) {
        if (this.statePosArrayList != null && !this.statePosArrayList.equals("")) {
            ArrayList<StatePos> statePosList;
            try {
                CompoundTag deserializedNBT = TagParser.parseCompoundFully(this.statePosArrayList);
                statePosList = GadgetData.statePosListFromNBTMapArray(deserializedNBT);
            } catch (Exception e) {
                return;
            }

            if (!statePosList.isEmpty()) {
                for (StatePos statePos : statePosList) {
                    if (statePos.state.equals(sourceState)) {
                        statePos.state = targetState;
                    }
                }

                this.statePosArrayList = GadgetData.statePosListToNBTMapArray(statePosList).toString();
            }
        }
    }

    public Template(String json) {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();

        try {
            String compactJSON = gson.toJson(JsonParser.parseString(json));
            Template temp = gson.fromJson(compactJSON, Template.class);
            if (temp.statePosArrayList == null) {
                TemplateJsonRepresentation temp2 = gson.fromJson(compactJSON, TemplateJsonRepresentation.class);
                byte[] bytes = Base64.getDecoder().decode(temp2.body);
                CompoundTag nbt = NbtIo.readCompressed(new ByteArrayInputStream(bytes), NbtAccounter.unlimitedHeap());
                BlockPos startPos = new BlockPos(
                    temp2.header.get("bounding_box").getAsJsonObject().get("min_x").getAsInt(),
                    temp2.header.get("bounding_box").getAsJsonObject().get("min_y").getAsInt(),
                    temp2.header.get("bounding_box").getAsJsonObject().get("min_z").getAsInt()
                );
                BlockPos endPos = new BlockPos(
                    temp2.header.get("bounding_box").getAsJsonObject().get("max_x").getAsInt(),
                    temp2.header.get("bounding_box").getAsJsonObject().get("max_y").getAsInt(),
                    temp2.header.get("bounding_box").getAsJsonObject().get("max_z").getAsInt()
                );
                this.name = "";
                this.statePosArrayList = GadgetData.statePosListToNBTMapArray(TemplateJsonRepresentation.deserialize(nbt, startPos, endPos)).toString();
            } else {
                this.name = temp.name;
                this.statePosArrayList = temp.statePosArrayList;
            }
        } catch (Exception e) {
            this.name = "";
            this.statePosArrayList = "";
            Minecraft.getInstance().player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.screen.invalidjson"));
        }
    }

    public String toJson() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        return gson.toJson(this);
    }
}
