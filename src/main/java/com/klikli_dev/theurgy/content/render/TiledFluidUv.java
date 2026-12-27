// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure UV maths for fluid boxes that must show 16 texels per block, with the same texel at the same
 * world position on the top surface and on the sides.
 * <p>
 * A sprite repeat covers exactly one block (16 texels per block and a 16-texel-wide sprite), so the
 * offset within the sprite is simply the fractional part of the block coordinate. The bottom of a
 * fluid box therefore always maps to the same offset, no matter how high the surface rises: the
 * texture neither stretches nor slides as the level changes. Faces are split at integer block
 * boundaries, so no quad ever samples outside the sprite (or repeats mid-quad).
 */
public final class TiledFluidUv {

    private TiledFluidUv() {
    }

    /** Fractional part of a block coordinate, in {@code [0, 1)}. */
    public static float fraction(float coord) {
        return coord - (float) Math.floor(coord);
    }

    /** U offset for a coordinate running in the positive direction (top X, east Z, north X). */
    public static float positive(float coord) {
        return fraction(coord);
    }

    /** U offset for a coordinate running in the negative direction (south X, west Z). */
    public static float negative(float coord) {
        return 1.0F - fraction(coord);
    }

    /**
     * V offset for a height: V grows downwards in a texture, so the offset shrinks as the height
     * grows. At an integer height the offset is 1, i.e. the bottom edge of the sprite.
     */
    public static float fromHeight(float y) {
        return 1.0F - fraction(y);
    }

    /** Applies a drift shift (in sprite repeats) to an offset, wrapping back into {@code [0, 1)}. */
    public static float shifted(float offset, float shift) {
        return fraction(offset + shift);
    }

    /**
     * Segment boundaries from {@code min} to {@code max}, split at every integer block boundary in
     * between, so each returned segment lies inside a single block.
     */
    public static List<Float> split(float min, float max) {
        List<Float> boundaries = new ArrayList<>();
        boundaries.add(min);
        float next = (float) Math.floor(min) + 1.0F;
        while (next < max) {
            boundaries.add(next);
            next += 1.0F;
        }
        boundaries.add(max);
        return boundaries;
    }
}
