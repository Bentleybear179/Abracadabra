
package net.bentleybear.abracadabra.data.tags;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModItemTags {

    private ModItemTags() {}

    // All nine ore hammers.
    public static final TagKey<Item> ORE_HAMMERS =
            TagKey.create(
                    Registries.ITEM,
                    Identifier.fromNamespaceAndPath(
                            Abracadabra.MODID,
                            "ore_hammers"
                    )
            );

    // The six standard ore hammers.
    public static final TagKey<Item> STANDARD_ORE_HAMMERS =
            TagKey.create(
                    Registries.ITEM,
                    Identifier.fromNamespaceAndPath(
                            Abracadabra.MODID,
                            "standard_ore_hammers"
                    )
            );
}
