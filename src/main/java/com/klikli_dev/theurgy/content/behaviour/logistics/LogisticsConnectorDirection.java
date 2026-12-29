// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.logistics;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jetbrains.annotations.NotNull;

import java.util.function.IntFunction;

/**
 * Direction of a mercurial item/fluid connector: whether it pushes resources from the network into the
 * attached block ("puts in", the default) or pulls them from the attached block into the network ("takes out").
 */
public enum LogisticsConnectorDirection implements StringRepresentable {
    PUTS_IN("puts_in"),
    TAKES_OUT("takes_out");

    public static final EnumProperty<LogisticsConnectorDirection> PROPERTY =
            EnumProperty.create("direction", LogisticsConnectorDirection.class);
    public static final Codec<LogisticsConnectorDirection> CODEC = StringRepresentable.fromEnum(LogisticsConnectorDirection::values);
    private static final IntFunction<LogisticsConnectorDirection> BY_ID =
            ByIdMap.continuous(Enum::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
    public static final StreamCodec<ByteBuf, LogisticsConnectorDirection> STREAM_CODEC =
            ByteBufCodecs.idMapper(BY_ID, Enum::ordinal);

    private final String name;

    LogisticsConnectorDirection(String name) {
        this.name = name;
    }

    public static LogisticsConnectorDirection fromLeafNodeMode(LeafNodeMode mode) {
        return mode == LeafNodeMode.EXTRACT ? TAKES_OUT : PUTS_IN;
    }

    public LeafNodeMode toLeafNodeMode() {
        return this == TAKES_OUT ? LeafNodeMode.EXTRACT : LeafNodeMode.INSERT;
    }

    public LogisticsConnectorDirection opposite() {
        return this == PUTS_IN ? TAKES_OUT : PUTS_IN;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.name;
    }
}
