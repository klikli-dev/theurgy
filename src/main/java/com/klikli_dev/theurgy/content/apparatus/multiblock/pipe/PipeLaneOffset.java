// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pipe;

import net.minecraft.util.StringRepresentable;

/**
 * Offset of a brass pipe lane along one axis, relative to the block centre.
 * The ordinal order (NEG, CENTER, POS) is relied upon by {@link PipeLane#index()}.
 */
public enum PipeLaneOffset implements StringRepresentable {
    NEG(-4, "neg"),
    CENTER(0, "center"),
    POS(4, "pos");

    /** Offset in block pixels from the block centre. */
    private final int offset;
    private final String serializedName;

    PipeLaneOffset(int offset, String serializedName) {
        this.offset = offset;
        this.serializedName = serializedName;
    }

    public int offset() {
        return this.offset;
    }

    /**
     * @return the centre of this lane along an axis, in block pixels (0..16)
     */
    public int centerPx() {
        return 8 + this.offset;
    }

    /**
     * @param pixels offset in block pixels from the block centre, one of -4, 0 or 4
     * @return the lane offset with the given pixel offset
     */
    public static PipeLaneOffset fromPixels(int pixels) {
        for (PipeLaneOffset value : values()) {
            if (value.offset == pixels) {
                return value;
            }
        }
        throw new IllegalArgumentException("Pipe lane offset must be -4, 0 or 4, got " + pixels);
    }

    public PipeLaneOffset negated() {
        return switch (this) {
            case NEG -> POS;
            case CENTER -> CENTER;
            case POS -> NEG;
        };
    }

    /**
     * Snaps a fraction (0..1) along a block axis to the 3x3 grid used by brass pipes.
     * The outer thirds map to NEG and POS, the middle third to CENTER.
     */
    public static PipeLaneOffset snap(double fraction) {
        if (fraction < 1.0 / 3.0) {
            return NEG;
        }
        if (fraction > 2.0 / 3.0) {
            return POS;
        }
        return CENTER;
    }

    @Override
    public String getSerializedName() {
        return this.serializedName;
    }
}
