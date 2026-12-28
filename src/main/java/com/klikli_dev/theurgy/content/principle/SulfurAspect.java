// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.principle;

import com.klikli_dev.theurgy.Theurgy;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

import java.util.function.IntFunction;

/**
 * The six sulfur aspects arranged in wheel order.
 */
public enum SulfurAspect implements StringRepresentable {
    FERMENTATIVE("fermentative", 0x8BB035),
    CALORIC("caloric", 0xE0521E),
    SOLAR("solar", 0xFBD433),
    FIXATIVE("fixative", 0x2F58BC),
    VITREOUS("vitreous", 0xD4F1F0),
    UMBRAL("umbral", 0x3A2456);

    public static final Codec<SulfurAspect> CODEC = StringRepresentable.fromEnum(SulfurAspect::values);
    private static final IntFunction<SulfurAspect> BY_ID = ByIdMap.continuous(
            SulfurAspect::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO
    );
    public static final StreamCodec<ByteBuf, SulfurAspect> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, SulfurAspect::ordinal);

    private final String serializedName;
    private final int color;
    private final String translationKey;

    SulfurAspect(String serializedName, int color) {
        this.serializedName = serializedName;
        this.color = color;
        this.translationKey = "principle." + Theurgy.MODID + ".sulfur." + serializedName;
    }

    @Override
    public String getSerializedName() {
        return this.serializedName;
    }

    /**
     * RGB display/tint colour for this aspect (no alpha channel).
     */
    public int color() {
        return this.color;
    }

    /**
     * Translation key for the aspect name.
     */
    public String translationKey() {
        return this.translationKey;
    }

    /**
     * Zero-based position around the six-aspect wheel.
     */
    public int wheelIndex() {
        return this.ordinal();
    }
}
