// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

import java.util.function.IntFunction;

/**
 * The kind of resource moved by a logistics transfer. Used by the client transfer status signal so HUDs and wire
 * pulses can tell item, fluid and mercury flux flows apart.
 */
public enum LogisticsResourceType implements StringRepresentable {
    ITEM("item"),
    FLUID("fluid"),
    MERCURY_FLUX("mercury_flux");

    public static final Codec<LogisticsResourceType> CODEC = StringRepresentable.fromEnum(LogisticsResourceType::values);
    private static final IntFunction<LogisticsResourceType> BY_ID =
            ByIdMap.continuous(Enum::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
    public static final StreamCodec<ByteBuf, LogisticsResourceType> STREAM_CODEC =
            ByteBufCodecs.idMapper(BY_ID, Enum::ordinal);

    private final String name;

    LogisticsResourceType(String name) {
        this.name = name;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.name;
    }
}
