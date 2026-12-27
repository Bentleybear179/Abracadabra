package net.bentleybear.abracadabra.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * The gold in a Casting Table: a texture lying flat with a hole in it, and walls around the hole. The hole is where the
 * texture of a cast is transparent, or has the outline of an item.
 */
final class CastCut {

    private static final int SIZE = 16;
    /** In pixels of the table, which has a rim. */
    private static final float RIM = 1;
    private static final float BOTTOM = 15;
    private static final float TOP = 16;
    /** An item fits in a cast that hides at most this much of it. */
    private static final float HIDDEN = 0.1F;

    /** By row and column, true for the hole. */
    private final boolean[][] hole;
    private final TextureAtlasSprite metal;
    private final TextureAtlasSprite wall = sprite("casting_wall");
    private final List<Quad> quads = new ArrayList<>();

    /** Part of an edge or a row of the texture, from one pixel to before another. */
    private record Quad(Direction side, int line, int from, int to) {
    }

    /** The cast with that texture. */
    static CastCut of(String cast) {
        TextureAtlasSprite sprite = sprite("cast_" + cast);
        return new CastCut(sprite, mask(sprite.contents(), true));
    }

    /** This one if the item fits, or else a blank one cut to the outline of the item. */
    CastCut fitting(SpriteContents item) {
        boolean[][] outline = mask(item, false);
        int size = 0;
        int hidden = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (!outline[y][x]) continue;
                size++;
                if (!hole[y][x]) hidden++;
            }
        }
        // Something that fills its texture is a block, and has no outline to go by.
        return hidden <= size * HIDDEN || size == SIZE * SIZE ? this : new CastCut(sprite("cast_blank"), outline);
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "block/" + name));
    }

    private static boolean[][] mask(SpriteContents sprite, boolean transparent) {
        boolean[][] mask = new boolean[SIZE][SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                // The middle of the pixel, for textures of other sizes.
                mask[y][x] = sprite.isTransparent(0, (2 * x + 1) * sprite.width() / (2 * SIZE), (2 * y + 1) * sprite.height() / (2 * SIZE)) == transparent;
            }
        }
        return mask;
    }

    private CastCut(TextureAtlasSprite metal, boolean[][] hole) {
        this.metal = metal;
        this.hole = hole;
        for (int line = 0; line < SIZE; line++) {
            int row = line;
            add(Direction.UP, line, i -> !hole[row][i]);
            // A wall is where the hole ends, and faces into it.
            add(Direction.SOUTH, line, i -> hole[row][i] && !isHole(i, row - 1));
            add(Direction.NORTH, line, i -> hole[row][i] && !isHole(i, row + 1));
            add(Direction.EAST, line, i -> hole[i][row] && !isHole(row - 1, i));
            add(Direction.WEST, line, i -> hole[i][row] && !isHole(row + 1, i));
        }
    }

    private boolean isHole(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE && hole[y][x];
    }

    private void add(Direction side, int line, java.util.function.IntPredicate there) {
        int from = -1;
        for (int i = 0; i <= SIZE; i++) {
            boolean now = i < SIZE && there.test(i);
            if (now && from < 0) from = i;
            if (now || from < 0) continue;
            quads.add(new Quad(side, line, from, i));
            from = -1;
        }
    }

    /** With the shades a block has, so it looks like part of the table. */
    void draw(PoseStack.Pose pose, VertexConsumer buffer, int light) {
        for (Quad quad : quads) {
            float from = at(quad.from);
            float to = at(quad.to);
            float near = at(quad.line);
            float far = at(quad.line + 1);
            switch (quad.side) {
                case UP -> {
                    float u0 = metal.getU((float) quad.from / SIZE);
                    float u1 = metal.getU((float) quad.to / SIZE);
                    float v0 = metal.getV((float) quad.line / SIZE);
                    float v1 = metal.getV((float) (quad.line + 1) / SIZE);
                    vertex(pose, buffer, from, TOP, near, u0, v0, 1, light);
                    vertex(pose, buffer, from, TOP, far, u0, v1, 1, light);
                    vertex(pose, buffer, to, TOP, far, u1, v1, 1, light);
                    vertex(pose, buffer, to, TOP, near, u1, v0, 1, light);
                }
                case SOUTH -> wall(pose, buffer, from, near, to, near, 0.8F, light);
                case NORTH -> wall(pose, buffer, to, far, from, far, 0.8F, light);
                case EAST -> wall(pose, buffer, near, to, near, from, 0.6F, light);
                case WEST -> wall(pose, buffer, far, from, far, to, 0.6F, light);
                default -> {
                }
            }
        }
    }

    private static float at(int pixel) {
        return RIM + pixel * (16 - 2 * RIM) / SIZE;
    }

    /** From left to right, as seen from the hole. */
    private void wall(PoseStack.Pose pose, VertexConsumer buffer, float x0, float z0, float x1, float z1, float shade, int light) {
        float u0 = wall.getU(0);
        float u1 = wall.getU(1);
        float v0 = wall.getV(0);
        float v1 = wall.getV(1);
        vertex(pose, buffer, x0, TOP, z0, u0, v0, shade, light);
        vertex(pose, buffer, x0, BOTTOM, z0, u0, v1, shade, light);
        vertex(pose, buffer, x1, BOTTOM, z1, u1, v1, shade, light);
        vertex(pose, buffer, x1, TOP, z1, u1, v0, shade, light);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v, float shade, int light) {
        buffer.addVertex(pose, x / 16, y / 16, z / 16).setColor(ARGB.scaleRGB(-1, shade)).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }
}
