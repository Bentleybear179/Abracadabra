package net.bentleybear.abracadabra.buildinggadgets.util;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class BGTags {
    public static final TagKey<Block> BGDENY = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Abracadabra.MODID, "building_gadgets_deny"));

    private BGTags() {
    }
}
