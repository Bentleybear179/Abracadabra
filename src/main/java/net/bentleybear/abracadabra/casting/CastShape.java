package net.bentleybear.abracadabra.casting;

import java.util.Locale;

import net.bentleybear.abracadabra.machine.Foundry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

import org.jspecify.annotations.Nullable;

/** The cast on a Casting Table, in the order a sneaking right-click goes through them. */
public enum CastShape implements StringRepresentable {
    /** Becomes the one for ingots or gems that suits what is poured in. */
    BLANK(Foundry.Form.INGOT),
    INGOT(Foundry.Form.INGOT),
    PLATE(Foundry.Form.PLATE),
    NUGGET(Foundry.Form.NUGGET),
    ROD(Foundry.Form.ROD),
    GEAR(Foundry.Form.GEAR),
    /** For what isn't metal, which has gems or dust as its {@link Foundry.Form#INGOT}, unless it has a cast of its own. */
    GEM(Foundry.Form.INGOT),
    /** Amethyst shards, and GeOre's, which look the same. */
    AMETHYST(Foundry.Form.INGOT),
    ECHO(Foundry.Form.INGOT),
    /** Netherite scrap. */
    SCRAP(Foundry.Form.INGOT);

    private final Foundry.Form form;

    CastShape(Foundry.Form form) {
        this.form = form;
    }

    /** What shape of a metal it makes, or null if none. */
    public Foundry.@Nullable Form form(Foundry.Metal metal) {
        return this != BLANK && form == Foundry.Form.INGOT && this != forWhole(metal) ? null : form;
    }

    /** The one for ingots or whatever it has in their place. */
    public static CastShape forWhole(Foundry.Metal metal) {
        return switch (metal.name()) {
            case "amethyst" -> AMETHYST;
            case "echo" -> ECHO;
            case "debris" -> SCRAP;
            default -> !metal.isGem() ? INGOT : isShard(metal) ? AMETHYST : GEM;
        };
    }

    private static boolean isShard(Foundry.Metal metal) {
        return BuiltInRegistries.ITEM.getKey(metal.items().get(Foundry.Form.INGOT).getFirst()).getPath().endsWith("_shard");
    }

    public Component description() {
        return Component.translatable("cast.abracadabra." + getSerializedName());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
