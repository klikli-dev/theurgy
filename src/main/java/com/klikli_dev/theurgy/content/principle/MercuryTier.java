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
 * The three ordered mercury purity tiers.
 */
public enum MercuryTier implements StringRepresentable {
    CRUDE("crude", 1, 0x7D848E),
    REFINED("refined", 2, 0xB4BFD2),
    SUBLIMATED("sublimated", 3, 0xC8E0F5);

    public static final Codec<MercuryTier> CODEC = StringRepresentable.fromEnum(MercuryTier::values);
    private static final IntFunction<MercuryTier> BY_ID = ByIdMap.continuous(
            MercuryTier::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO
    );
    public static final StreamCodec<ByteBuf, MercuryTier> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, MercuryTier::ordinal);

    private final String serializedName;
    private final int tier;
    private final int color;
    private final String translationKey;

    MercuryTier(String serializedName, int tier, int color) {
        this.serializedName = serializedName;
        this.tier = tier;
        this.color = color;
        this.translationKey = "principle." + Theurgy.MODID + ".mercury." + serializedName;
    }

    @Override
    public String getSerializedName() {
        return this.serializedName;
    }

    /**
     * Ordered purity tier (1..3).
     */
    public int tier() {
        return this.tier;
    }

    /**
     * RGB display/tint colour for this tier (no alpha channel).
     */
    public int color() {
        return this.color;
    }

    /**
     * Translation key for the tier name.
     */
    public String translationKey() {
        return this.translationKey;
    }

    /**
     * Returns true if this mercury tier is at least as pure as the required tier.
     */
    public boolean meets(MercuryTier required) {
        return this.ordinal() >= required.ordinal();
    }
}
