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
 * The six salt domains describing the material body of matter.
 * Ordered from lowest tier (1) to highest tier (4).
 */
public enum SaltDomain implements StringRepresentable {
    VEGETAL("vegetal", 1, 0x93BD58),
    ANIMUS("animus", 1, 0xD98A86),
    STRATA("strata", 2, 0xB08A5C),
    METALLIC("metallic", 3, 0x94A4B6),
    CRYSTALLINE("crystalline", 3, 0x6FD0D8),
    AETHERIC("aetheric", 4, 0xA583E0);

    public static final Codec<SaltDomain> CODEC = StringRepresentable.fromEnum(SaltDomain::values);
    private static final IntFunction<SaltDomain> BY_ID = ByIdMap.continuous(
            SaltDomain::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO
    );
    public static final StreamCodec<ByteBuf, SaltDomain> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, SaltDomain::ordinal);

    private final String serializedName;
    private final int tier;
    private final int color;
    private final String translationKey;

    SaltDomain(String serializedName, int tier, int color) {
        this.serializedName = serializedName;
        this.tier = tier;
        this.color = color;
        this.translationKey = "principle." + Theurgy.MODID + ".salt." + serializedName;
    }

    @Override
    public String getSerializedName() {
        return this.serializedName;
    }

    /**
     * Progression tier of this domain (1..4).
     */
    public int tier() {
        return this.tier;
    }

    /**
     * RGB display/tint colour for this domain (no alpha channel).
     */
    public int color() {
        return this.color;
    }

    /**
     * Translation key for the domain name.
     */
    public String translationKey() {
        return this.translationKey;
    }
}
