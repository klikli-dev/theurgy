// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/**
 * A compact server-to-client description of an active logistics flow along wires: the ordered logistics node positions
 * from source to destination, the resource type and the tick at which the current pulse started. Each consecutive
 * node pair is one wire edge.
 */
public record WirePulsePath(List<BlockPos> nodes, LogisticsResourceType resource, long startTick) {

    public static final StreamCodec<RegistryFriendlyByteBuf, WirePulsePath> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()),
            WirePulsePath::nodes,
            LogisticsResourceType.STREAM_CODEC,
            WirePulsePath::resource,
            ByteBufCodecs.VAR_LONG,
            WirePulsePath::startTick,
            WirePulsePath::new
    );

    public WirePulsePath {
        nodes = List.copyOf(nodes);
        resource = resource == null ? LogisticsResourceType.MERCURY_FLUX : resource;
    }

    public WirePulsePath(List<BlockPos> nodes, LogisticsResourceType resource) {
        this(nodes, resource, 0L);
    }

    public WirePulsePath(List<BlockPos> nodes) {
        this(nodes, LogisticsResourceType.MERCURY_FLUX, 0L);
    }
}
