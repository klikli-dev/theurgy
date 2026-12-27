// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;

/**
 * Renders a fluid box (top surface plus sides, optionally the bottom) with 16 texels per block on
 * every face, see {@link TiledFluidUv}. Shared by the Sal Ammoniac accumulator ampoules and the
 * condenser tray pool; the tank keeps its own, deliberately different, stretched look.
 */
public final class TiledFluidBox {

    private TiledFluidBox() {
    }

    public static void renderTopAndSides(VertexConsumer builder, PoseStack.Pose pose,
                                         float minX, float bottom, float minZ, float maxX, float top, float maxZ,
                                         TextureAtlasSprite sprite, int color, int light) {
        render(builder, pose, minX, bottom, minZ, maxX, top, maxZ, sprite, color, light, 0.0F, 0.0F, false);
    }

    public static void render(VertexConsumer builder, PoseStack.Pose pose,
                              float minX, float bottom, float minZ, float maxX, float top, float maxZ,
                              TextureAtlasSprite sprite, int color, int light,
                              float shiftU, float shiftV, boolean renderBottom) {
        if (top <= bottom) {
            return;
        }
        var xs = TiledFluidUv.split(minX, maxX);
        var zs = TiledFluidUv.split(minZ, maxZ);
        var ys = TiledFluidUv.split(bottom, top);

        for (int i = 0; i + 1 < xs.size(); i++) {
            for (int j = 0; j + 1 < zs.size(); j++) {
                float x1 = xs.get(i), x2 = xs.get(i + 1);
                float z1 = zs.get(j), z2 = zs.get(j + 1);
                vertex(builder, pose, x1, top, z1, sprite, color, light, shiftU, shiftV, Direction.UP, TiledFluidUv.positive(x1), TiledFluidUv.positive(z1));
                vertex(builder, pose, x1, top, z2, sprite, color, light, shiftU, shiftV, Direction.UP, TiledFluidUv.positive(x1), TiledFluidUv.positive(z2));
                vertex(builder, pose, x2, top, z2, sprite, color, light, shiftU, shiftV, Direction.UP, TiledFluidUv.positive(x2), TiledFluidUv.positive(z2));
                vertex(builder, pose, x2, top, z1, sprite, color, light, shiftU, shiftV, Direction.UP, TiledFluidUv.positive(x2), TiledFluidUv.positive(z1));
                if (renderBottom) {
                    vertex(builder, pose, x1, bottom, z2, sprite, color, light, shiftU, shiftV, Direction.DOWN, TiledFluidUv.positive(x1), TiledFluidUv.positive(z2));
                    vertex(builder, pose, x2, bottom, z2, sprite, color, light, shiftU, shiftV, Direction.DOWN, TiledFluidUv.positive(x2), TiledFluidUv.positive(z2));
                    vertex(builder, pose, x2, bottom, z1, sprite, color, light, shiftU, shiftV, Direction.DOWN, TiledFluidUv.positive(x2), TiledFluidUv.positive(z1));
                    vertex(builder, pose, x1, bottom, z1, sprite, color, light, shiftU, shiftV, Direction.DOWN, TiledFluidUv.positive(x1), TiledFluidUv.positive(z1));
                }
            }
        }

        for (int i = 0; i + 1 < xs.size(); i++) {
            for (int j = 0; j + 1 < ys.size(); j++) {
                float x1 = xs.get(i), x2 = xs.get(i + 1);
                float y1 = ys.get(j), y2 = ys.get(j + 1);
                // north (z = minZ)
                vertex(builder, pose, x1, y1, minZ, sprite, color, light, shiftU, shiftV, Direction.NORTH, TiledFluidUv.positive(x1), TiledFluidUv.fromHeight(y1));
                vertex(builder, pose, x1, y2, minZ, sprite, color, light, shiftU, shiftV, Direction.NORTH, TiledFluidUv.positive(x1), TiledFluidUv.fromHeight(y2));
                vertex(builder, pose, x2, y2, minZ, sprite, color, light, shiftU, shiftV, Direction.NORTH, TiledFluidUv.positive(x2), TiledFluidUv.fromHeight(y2));
                vertex(builder, pose, x2, y1, minZ, sprite, color, light, shiftU, shiftV, Direction.NORTH, TiledFluidUv.positive(x2), TiledFluidUv.fromHeight(y1));
                // south (z = maxZ)
                vertex(builder, pose, x2, y1, maxZ, sprite, color, light, shiftU, shiftV, Direction.SOUTH, TiledFluidUv.negative(x2), TiledFluidUv.fromHeight(y1));
                vertex(builder, pose, x2, y2, maxZ, sprite, color, light, shiftU, shiftV, Direction.SOUTH, TiledFluidUv.negative(x2), TiledFluidUv.fromHeight(y2));
                vertex(builder, pose, x1, y2, maxZ, sprite, color, light, shiftU, shiftV, Direction.SOUTH, TiledFluidUv.negative(x1), TiledFluidUv.fromHeight(y2));
                vertex(builder, pose, x1, y1, maxZ, sprite, color, light, shiftU, shiftV, Direction.SOUTH, TiledFluidUv.negative(x1), TiledFluidUv.fromHeight(y1));
            }
        }

        for (int i = 0; i + 1 < zs.size(); i++) {
            for (int j = 0; j + 1 < ys.size(); j++) {
                float z1 = zs.get(i), z2 = zs.get(i + 1);
                float y1 = ys.get(j), y2 = ys.get(j + 1);
                // west (x = minX)
                vertex(builder, pose, minX, y1, z2, sprite, color, light, shiftU, shiftV, Direction.WEST, TiledFluidUv.negative(z2), TiledFluidUv.fromHeight(y1));
                vertex(builder, pose, minX, y2, z2, sprite, color, light, shiftU, shiftV, Direction.WEST, TiledFluidUv.negative(z2), TiledFluidUv.fromHeight(y2));
                vertex(builder, pose, minX, y2, z1, sprite, color, light, shiftU, shiftV, Direction.WEST, TiledFluidUv.negative(z1), TiledFluidUv.fromHeight(y2));
                vertex(builder, pose, minX, y1, z1, sprite, color, light, shiftU, shiftV, Direction.WEST, TiledFluidUv.negative(z1), TiledFluidUv.fromHeight(y1));
                // east (x = maxX)
                vertex(builder, pose, maxX, y1, z1, sprite, color, light, shiftU, shiftV, Direction.EAST, TiledFluidUv.positive(z1), TiledFluidUv.fromHeight(y1));
                vertex(builder, pose, maxX, y2, z1, sprite, color, light, shiftU, shiftV, Direction.EAST, TiledFluidUv.positive(z1), TiledFluidUv.fromHeight(y2));
                vertex(builder, pose, maxX, y2, z2, sprite, color, light, shiftU, shiftV, Direction.EAST, TiledFluidUv.positive(z2), TiledFluidUv.fromHeight(y2));
                vertex(builder, pose, maxX, y1, z2, sprite, color, light, shiftU, shiftV, Direction.EAST, TiledFluidUv.positive(z2), TiledFluidUv.fromHeight(y1));
            }
        }
    }

    /**
     * A single horizontal panel (gas top), split at integer block boundaries. The caller picks
     * the panel extents, so panels can leave out model geometry (e.g. the condenser corner rods).
     */
    public static void renderTopPanel(VertexConsumer builder, PoseStack.Pose pose,
                                      float minX, float y, float minZ, float maxX, float maxZ,
                                      TextureAtlasSprite sprite, int color, int light, float shiftU, float shiftV) {
        for (int i = 0; i + 1 < TiledFluidUv.split(minX, maxX).size(); i++) {
            float x1 = TiledFluidUv.split(minX, maxX).get(i), x2 = TiledFluidUv.split(minX, maxX).get(i + 1);
            for (int j = 0; j + 1 < TiledFluidUv.split(minZ, maxZ).size(); j++) {
                float z1 = TiledFluidUv.split(minZ, maxZ).get(j), z2 = TiledFluidUv.split(minZ, maxZ).get(j + 1);
                vertex(builder, pose, x1, y, z1, sprite, color, light, shiftU, shiftV, Direction.UP, TiledFluidUv.positive(x1), TiledFluidUv.positive(z1));
                vertex(builder, pose, x1, y, z2, sprite, color, light, shiftU, shiftV, Direction.UP, TiledFluidUv.positive(x1), TiledFluidUv.positive(z2));
                vertex(builder, pose, x2, y, z2, sprite, color, light, shiftU, shiftV, Direction.UP, TiledFluidUv.positive(x2), TiledFluidUv.positive(z2));
                vertex(builder, pose, x2, y, z1, sprite, color, light, shiftU, shiftV, Direction.UP, TiledFluidUv.positive(x2), TiledFluidUv.positive(z1));
            }
        }
    }

    /**
     * A single vertical panel on a cardinal face, split at integer block boundaries. {@code alongMin}/{@code alongMax}
     * run along the face, {@code bottom}/{@code top} are heights, {@code plane} is the constant
     * coordinate on the face's axis.
     */
    public static void renderFacePanel(VertexConsumer builder, PoseStack.Pose pose, Direction face,
                                       float alongMin, float bottom, float alongMax, float top, float plane,
                                       TextureAtlasSprite sprite, int color, int light, float shiftU, float shiftV) {
        for (int i = 0; i + 1 < TiledFluidUv.split(alongMin, alongMax).size(); i++) {
            float a1 = TiledFluidUv.split(alongMin, alongMax).get(i), a2 = TiledFluidUv.split(alongMin, alongMax).get(i + 1);
            for (int j = 0; j + 1 < TiledFluidUv.split(bottom, top).size(); j++) {
                float y1 = TiledFluidUv.split(bottom, top).get(j), y2 = TiledFluidUv.split(bottom, top).get(j + 1);
                float u1 = TiledFluidUv.positive(a1);
                float u2 = TiledFluidUv.positive(a2);
                if (face == Direction.SOUTH || face == Direction.WEST) {
                    u1 = TiledFluidUv.negative(a1);
                    u2 = TiledFluidUv.negative(a2);
                }
                // Winding per face matches render(); only the panel extents differ.
                if (face == Direction.NORTH) {
                    vertex(builder, pose, a1, y1, plane, sprite, color, light, shiftU, shiftV, face, u1, TiledFluidUv.fromHeight(y1));
                    vertex(builder, pose, a1, y2, plane, sprite, color, light, shiftU, shiftV, face, u1, TiledFluidUv.fromHeight(y2));
                    vertex(builder, pose, a2, y2, plane, sprite, color, light, shiftU, shiftV, face, u2, TiledFluidUv.fromHeight(y2));
                    vertex(builder, pose, a2, y1, plane, sprite, color, light, shiftU, shiftV, face, u2, TiledFluidUv.fromHeight(y1));
                } else if (face == Direction.SOUTH) {
                    vertex(builder, pose, a2, y1, plane, sprite, color, light, shiftU, shiftV, face, u2, TiledFluidUv.fromHeight(y1));
                    vertex(builder, pose, a2, y2, plane, sprite, color, light, shiftU, shiftV, face, u2, TiledFluidUv.fromHeight(y2));
                    vertex(builder, pose, a1, y2, plane, sprite, color, light, shiftU, shiftV, face, u1, TiledFluidUv.fromHeight(y2));
                    vertex(builder, pose, a1, y1, plane, sprite, color, light, shiftU, shiftV, face, u1, TiledFluidUv.fromHeight(y1));
                } else if (face == Direction.WEST) {
                    vertex(builder, pose, plane, y1, a2, sprite, color, light, shiftU, shiftV, face, u2, TiledFluidUv.fromHeight(y1));
                    vertex(builder, pose, plane, y2, a2, sprite, color, light, shiftU, shiftV, face, u2, TiledFluidUv.fromHeight(y2));
                    vertex(builder, pose, plane, y2, a1, sprite, color, light, shiftU, shiftV, face, u1, TiledFluidUv.fromHeight(y2));
                    vertex(builder, pose, plane, y1, a1, sprite, color, light, shiftU, shiftV, face, u1, TiledFluidUv.fromHeight(y1));
                } else {
                    vertex(builder, pose, plane, y1, a1, sprite, color, light, shiftU, shiftV, face, u1, TiledFluidUv.fromHeight(y1));
                    vertex(builder, pose, plane, y2, a1, sprite, color, light, shiftU, shiftV, face, u1, TiledFluidUv.fromHeight(y2));
                    vertex(builder, pose, plane, y2, a2, sprite, color, light, shiftU, shiftV, face, u2, TiledFluidUv.fromHeight(y2));
                    vertex(builder, pose, plane, y1, a2, sprite, color, light, shiftU, shiftV, face, u2, TiledFluidUv.fromHeight(y1));
                }
            }
        }
    }

    private static void vertex(VertexConsumer builder, PoseStack.Pose pose, float x, float y, float z,
                               TextureAtlasSprite sprite, int color, int light, float shiftU, float shiftV,
                               Direction face, float uOffset, float vOffset) {
        Vec3i normal = face.getUnitVec3i();
        builder.addVertex(pose.pose(), x, y, z)
                .setColor(color >> 16 & 0xff, color >> 8 & 0xff, color & 0xff, color >> 24 & 0xff)
                .setUv(sprite.getU(TiledFluidUv.shifted(uOffset, shiftU)), sprite.getV(TiledFluidUv.shifted(vOffset, shiftV)))
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, normal.getX(), normal.getY(), normal.getZ());
    }
}
