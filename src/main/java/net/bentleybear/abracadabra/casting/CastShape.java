package net.bentleybear.abracadabra.casting;

import java.util.Locale;

import net.bentleybear.abracadabra.machine.Foundry;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

import org.jspecify.annotations.Nullable;

/** The cast on a Casting Table, in the order a sneaking right-click goes through them. */
public enum CastShape implements StringRepresentable {
    /** Makes nothing. */
    BLANK(null),
    INGOT(Foundry.Form.INGOT),
    PLATE(Foundry.Form.PLATE),
    NUGGET(Foundry.Form.NUGGET),
    ROD(Foundry.Form.ROD),
    GEAR(Foundry.Form.GEAR),
    /** For what isn't metal, which has gems, or dust or scrap, as its {@link Foundry.Form#INGOT}. */
    GEM(Foundry.Form.INGOT);

    private final Foundry.@Nullable Form form;

    CastShape(Foundry.@Nullable Form form) {
        this.form = form;
    }

    /** What shape of a metal it makes, or null if none. */
    public Foundry.@Nullable Form form(Foundry.Metal metal) {
        return form == Foundry.Form.INGOT && metal.isGem() != (this == GEM) ? null : form;
    }

    public Component description() {
        return Component.translatable("cast.abracadabra." + getSerializedName());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
