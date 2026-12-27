package net.bentleybear.abracadabra.worldgen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModBlocks;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;

/** What brushing a suspicious block uncovers, for JEI. The table tells where the block is as well. */
public record ArchaeologyLoot(Block block, Identifier table, List<Find> finds) {

    /** @param chance out of 1 */
    public record Find(Item item, float chance) {
    }

    /** What the loot tables hold right now, so data packs count. */
    public static List<ArchaeologyLoot> of(MinecraftServer server) {
        List<ArchaeologyLoot> all = new ArrayList<>();
        add(all, server, ModBlocks.SUSPICIOUS_CLAY.get(), Abracadabra.MODID, "suspicious_clay");
        add(all, server, ModBlocks.SUSPICIOUS_SOUL_SAND.get(), Abracadabra.MODID, "suspicious_soul_sand");
        for (String table : List.of("desert_pyramid", "desert_well", "ocean_ruin_warm")) add(all, server, Blocks.SUSPICIOUS_SAND, "minecraft", table);
        for (String table : List.of("ocean_ruin_cold", "trail_ruins_common", "trail_ruins_rare")) add(all, server, Blocks.SUSPICIOUS_GRAVEL, "minecraft", table);
        return all;
    }

    private static void add(List<ArchaeologyLoot> all, MinecraftServer server, Block block, String namespace, String name) {
        Identifier id = Identifier.fromNamespaceAndPath(namespace, "archaeology/" + name);
        var registries = server.reloadableRegistries();
        LootTable table = registries.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
        // Its fields are private, but it can be written out.
        JsonElement json = LootTable.DIRECT_CODEC.encodeStart(registries.lookup().createSerializationContext(JsonOps.INSTANCE), table)
                .resultOrPartial(error -> Abracadabra.LOGGER.warn("Couldn't read the loot table {}: {}", id, error)).orElseGet(JsonObject::new);
        List<Find> finds = finds(json.getAsJsonObject());
        if (!finds.isEmpty()) all.add(new ArchaeologyLoot(block, id, finds));
    }

    /** A block holds only one item, which comes from the first pool. */
    private static List<Find> finds(JsonObject table) {
        var pools = GsonHelper.getAsJsonArray(table, "pools", new JsonArray());
        if (pools.isEmpty()) return List.of();
        var entries = GsonHelper.getAsJsonArray(pools.get(0).getAsJsonObject(), "entries", new JsonArray());
        float total = 0;
        for (JsonElement entry : entries) total += GsonHelper.getAsInt(entry.getAsJsonObject(), "weight", 1);
        List<Find> finds = new ArrayList<>();
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            if (!GsonHelper.getAsString(entry, "type", "").equals("minecraft:item")) continue;
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(GsonHelper.getAsString(entry, "name")));
            finds.add(new Find(item, GsonHelper.getAsInt(entry, "weight", 1) / total));
        }
        finds.sort(Comparator.comparing(Find::chance).reversed());
        return finds;
    }
}
