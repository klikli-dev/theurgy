// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * One active logistics transfer flow: the extractor connector that moves resources and the inserter connector that
 * received them, together with the resource type. Source and destination are connector positions, not machine
 * positions.
 */
public record LogisticsTransferFlow(BlockPos source, BlockPos destination, LogisticsResourceType resource) {

    public static final Codec<LogisticsTransferFlow> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("source").forGetter(LogisticsTransferFlow::source),
            BlockPos.CODEC.fieldOf("destination").forGetter(LogisticsTransferFlow::destination),
            LogisticsResourceType.CODEC.fieldOf("resource").forGetter(LogisticsTransferFlow::resource)
    ).apply(instance, LogisticsTransferFlow::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, LogisticsTransferFlow> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            LogisticsTransferFlow::source,
            BlockPos.STREAM_CODEC,
            LogisticsTransferFlow::destination,
            LogisticsResourceType.STREAM_CODEC,
            LogisticsTransferFlow::resource,
            LogisticsTransferFlow::new
    );

    public LogisticsTransferFlow {
        source = source.immutable();
        destination = destination.immutable();
    }
}
