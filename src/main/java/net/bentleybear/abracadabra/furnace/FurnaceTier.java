package net.bentleybear.abracadabra.furnace;

import java.util.Locale;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;

/** The furnaces from Iron Furnaces, with the numbers they have there. */
public enum FurnaceTier {
    COPPER(180, 40, 0, 1, MapColor.COLOR_ORANGE, BlockSoundSets.COPPER),
    IRON(160, 40, 0, 1, MapColor.METAL, BlockSoundSets.METAL),
    SILVER(140, 100, 1, 1, MapColor.METAL, BlockSoundSets.METAL),
    GOLD(120, 160, 1, 1, MapColor.GOLD, BlockSoundSets.METAL),
    DIAMOND(80, 240, 2, 1, MapColor.DIAMOND, BlockSoundSets.METAL),
    EMERALD(40, 320, 2, 1, MapColor.EMERALD, BlockSoundSets.METAL),
    CRYSTAL(40, 360, 2, 1, MapColor.NONE, BlockSoundSets.GLASS),
    OBSIDIAN(20, 500, 2, 1, MapColor.COLOR_BLACK, BlockSoundSets.STONE),
    NETHERITE(5, 1000, 2, 1, MapColor.COLOR_BLACK, BlockSoundSets.NETHERITE_BLOCK),
    ALLTHEMODIUM(5, 2000, 2, 16, MapColor.GOLD, BlockSoundSets.NETHERITE_BLOCK),
    VIBRANIUM(3, 3000, 2, 32, MapColor.COLOR_CYAN, BlockSoundSets.NETHERITE_BLOCK),
    UNOBTAINIUM(1, 5000, 2, 64, MapColor.COLOR_PURPLE, BlockSoundSets.NETHERITE_BLOCK),
    RAINBOW(20, 2000, 2, 64, MapColor.COLOR_MAGENTA, BlockSoundSets.METAL);

    /** Ticks for something a stone furnace takes 200 ticks for. */
    public final int cookTime;
    /** Power per tick as a generator. */
    public final int generation;
    /** 0 to 2: how many slots it has as a factory, and how much power it holds. */
    private final int size;
    /** How many items it smelts at once. */
    public final int batch;
    final MapColor color;
    final ResourceKey<BlockSoundSet> sound;

    FurnaceTier(int cookTime, int generation, int size, int batch, MapColor color, ResourceKey<BlockSoundSet> sound) {
        this.cookTime = cookTime;
        this.generation = generation;
        this.size = size;
        this.batch = batch;
        this.color = color;
        this.sound = sound;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT) + "_furnace";
    }

    public int energyCapacity() {
        return size == 0 ? 80_000 : size == 1 ? 200_000 : 1_000_000;
    }

    /** Whether a factory has the slot in this column, from 0 to 5. Small ones have the ones in the middle. */
    public boolean hasFactorySlot(int column) {
        return column >= 2 - size && column < 4 + size;
    }

    /** Obsidian and everything after it, except the rainbow furnace, survives explosions. */
    float explosionResistance() {
        return this == RAINBOW ? 0 : compareTo(OBSIDIAN) >= 0 ? 1200 : 6;
    }

    /** A Rainbow Furnace makes its special power while its owner has one of each of these making power. */
    boolean powersRainbow() {
        return compareTo(NETHERITE) <= 0;
    }
}
