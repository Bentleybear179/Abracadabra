package net.bentleybear.abracadabra.machine;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import com.mojang.serialization.Codec;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

import org.jspecify.annotations.Nullable;

/**
 * What the Foundry melts, and its Casting Table and Casting Basin cast. It has no recipe files: any mod's molten metal works if its name tells the metal,
 * by the tag {@code c:molten_osmium} or an id such as {@code some_mod:molten_osmium}, and there are items tagged as that
 * metal, such as {@code c:ingots/osmium}. For other names, see {@link #METAL}. The client works it out from the same tags.
 */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class Foundry {

    private Foundry() {
    }

    /**
     * The metal of a fluid whose name doesn't tell, or "" for one the Foundry should leave alone. In a data pack, in
     * {@code data/abracadabra/data_maps/fluid/foundry_metal.json}:
     *
     * <pre>
     * { "values": { "some_mod:hot_osmium": "osmium", "some_mod:molten_lead": "" } }
     * </pre>
     */
    public static final DataMapType<Fluid, String> METAL = DataMapType.builder(
            Identifier.fromNamespaceAndPath(Abracadabra.MODID, "foundry_metal"), Registries.FLUID, Codec.STRING).synced(Codec.STRING, true).build();

    /** How many times as fast as lava soul lava melts. */
    public static final int SOUL_LAVA_SPEED = 4;

    /** What only soul lava is hot enough for, with every alloy of them. */
    private static final List<String> NEEDS_SOUL_LAVA = List.of("allthemodium", "vibranium", "unobtainium");

    /** Ticks as seconds, for the screens. */
    public static String seconds(int ticks) {
        return new DecimalFormat("0.#").format(ticks / 20.0);
    }

    /**
     * What melts besides metals, with how many are in a block. The items are in the tags {@code abracadabra:foundry/diamond}
     * and {@code abracadabra:foundry/diamond_block}, and dust in {@code c:dusts/diamond}. The block of debris is ancient debris, which is worth one scrap.
     */
    private static final Map<String, Integer> GEMS = Map.ofEntries(Map.entry("diamond", 9), Map.entry("emerald", 9), Map.entry("lapis", 9), Map.entry("redstone", 9),
            Map.entry("coal", 9), Map.entry("ruby", 9), Map.entry("sapphire", 9), Map.entry("quartz", 4), Map.entry("glowstone", 4), Map.entry("certus_quartz", 4), Map.entry("debris", 1),
            Map.entry("amethyst", 4), Map.entry("echo", 9), Map.entry("topaz", 4), Map.entry("monazite", 4), Map.entry("uraninite", 4), Map.entry("tungsten", 4));
    /** GeOre only has shards of it, but with another mod's ingots it is a metal. */
    private static final String TUNGSTEN = "tungsten";
    /** In millibuckets. */
    private static final int GEM = 100;

    /** The tag for a shape of a gem, or null if that doesn't melt. */
    private static @Nullable Identifier gemTag(String name, Form form) {
        return switch (form) {
            case INGOT -> Identifier.fromNamespaceAndPath(Abracadabra.MODID, "foundry/" + name);
            case BLOCK -> Identifier.fromNamespaceAndPath(Abracadabra.MODID, "foundry/" + name + "_block");
            case DUST, PLATE, ROD, GEAR -> Identifier.fromNamespaceAndPath("c", form.tag + name);
            default -> null;
        };
    }

    /** The shapes a metal comes in, how much of it they are and how long they take. An ingot is 90 mB, so all come out even. */
    public enum Form {
        INGOT("ingots/", 90, 40),
        BLOCK("storage_blocks/", 810, 240),
        NUGGET("nuggets/", 10, 10),
        DUST("dusts/", 90, 40),
        RAW("raw_materials/", 90, 40),
        RAW_BLOCK("storage_blocks/raw_", 810, 240),
        // These don't melt: some are crafted from less metal than it takes to cast them.
        PLATE("plates/", 90, 40),
        ROD("rods/", 45, 20),
        GEAR("gears/", 360, 120);

        private final String tag;
        /** In millibuckets, of a metal. */
        private final int amount;
        /** In ticks, with lava. */
        public final int time;

        Form(String tag, int amount, int time) {
            this.tag = tag;
            this.amount = amount;
            this.time = time;
        }

        public boolean melts() {
            return this != PLATE && this != ROD && this != GEAR;
        }
    }

    /**
     * A metal or gem with its molten fluids and its items. The first of each is what gets made.
     *
     * @param inBlock how many of a gem are in a block, or 0 for a metal
     */
    public record Metal(String name, int inBlock, List<Fluid> fluids, Map<Form, List<Item>> items) {

        /** How much a shape of it is, in millibuckets. */
        public int amount(Form form) {
            if (!isGem()) return form.amount;
            return switch (form) {
                case BLOCK -> GEM * inBlock;
                case ROD -> GEM / 2;
                case GEAR -> GEM * 4;
                default -> GEM;
            };
        }

        /** Lava doesn't melt it. */
        public boolean needsSoulLava() {
            return NEEDS_SOUL_LAVA.stream().anyMatch(name::contains);
        }

        /** Or anything else that isn't metal. */
        public boolean isGem() {
            return inBlock > 0;
        }
    }

    public record Melting(Metal metal, Form form) {

        public int amount() {
            return metal.amount(form);
        }
    }

    private record Found(List<Metal> metals, Map<Fluid, Metal> byFluid, Map<Item, Melting> byItem) {
    }

    private static volatile @Nullable Found found;

    private static Found found() {
        Found found = Foundry.found;
        if (found == null) Foundry.found = found = find();
        return found;
    }

    /** Every metal that can be melted, by name. */
    public static List<Metal> metals() {
        return found().metals;
    }

    /** The metal a molten fluid is, or null. */
    public static @Nullable Metal metal(Fluid fluid) {
        return found().byFluid.get(fluid);
    }

    /** What an item melts into, or null. */
    public static @Nullable Melting melting(ItemStack stack) {
        return stack.isEmpty() ? null : found().byItem.get(stack.getItem());
    }

    private static Found find() {
        Map<String, List<Fluid>> fluids = new TreeMap<>();
        BuiltInRegistries.FLUID.listElements().forEach(fluid -> {
            String name = metalName(fluid);
            if (!name.isEmpty()) fluids.computeIfAbsent(name, key -> new ArrayList<>()).add(fluid.value());
        });
        List<Metal> metals = new ArrayList<>();
        Map<Fluid, Metal> byFluid = new HashMap<>();
        Map<Item, Melting> byItem = new HashMap<>();
        fluids.forEach((name, molten) -> {
            int inBlock = name.equals(TUNGSTEN) && !tagged(Identifier.fromNamespaceAndPath("c", Form.INGOT.tag + name)).isEmpty() ? 0 : GEMS.getOrDefault(name, 0);
            Map<Form, List<Item>> items = new EnumMap<>(Form.class);
            for (Form form : Form.values()) {
                Identifier tag = inBlock > 0 ? gemTag(name, form) : Identifier.tryBuild("c", form.tag + name);
                // Redstone is the gem and the dust.
                items.put(form, tag == null ? List.of() : tagged(tag).stream().filter(item -> items.values().stream().noneMatch(list -> list.contains(item)))
                        .sorted(Comparator.comparing(item -> order(BuiltInRegistries.ITEM.getKey(item)))).toList());
            }
            // Glass and the like have no ingots, and other amounts.
            if (items.get(Form.INGOT).isEmpty()) return;
            molten.sort(Comparator.comparing(fluid -> order(BuiltInRegistries.FLUID.getKey(fluid))));
            Metal metal = new Metal(name, inBlock, List.copyOf(molten), items);
            metals.add(metal);
            for (Fluid fluid : molten) byFluid.put(fluid, metal);
            items.forEach((form, list) -> {
                if (form.melts()) list.forEach(item -> byItem.putIfAbsent(item, new Melting(metal, form)));
            });
        });
        return new Found(List.copyOf(metals), byFluid, byItem);
    }

    private static List<Item> tagged(Identifier tag) {
        List<Item> items = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, tag)).forEach(item -> items.add(item.value()));
        return items;
    }

    /** If several mods have the same thing: the game's own first, then this mod's, then by id. */
    private static String order(Identifier id) {
        int first = id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) ? 0 : id.getNamespace().equals(Abracadabra.MODID) ? 1 : 2;
        return first + id.toString();
    }

    /** "" if it isn't a molten metal by the look of it. */
    private static String metalName(Holder.Reference<Fluid> fluid) {
        String set = fluid.getData(METAL);
        if (set != null) return set;
        Optional<String> tagged = fluid.tags().map(TagKey::location).filter(tag -> tag.getNamespace().equals("c"))
                .map(tag -> metalName(tag.getPath())).filter(name -> !name.isEmpty()).sorted().findFirst();
        return tagged.orElseGet(() -> metalName(fluid.key().identifier().getPath()));
    }

    private static String metalName(String path) {
        path = path.substring(path.lastIndexOf('/') + 1);
        for (String end : List.of("_still", "_source", "_fluid")) if (path.endsWith(end)) path = path.substring(0, path.length() - end.length());
        if (path.startsWith("molten_")) return path.substring("molten_".length());
        return path.endsWith("_molten") ? path.substring(0, path.length() - "_molten".length()) : "";
    }

    @SubscribeEvent
    static void onTagsUpdated(TagsUpdatedEvent event) {
        found = null;
    }

    @SubscribeEvent
    static void onDataMapsUpdated(DataMapsUpdatedEvent event) {
        found = null;
    }

    @SubscribeEvent
    static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(METAL);
    }
}
