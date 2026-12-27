// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * A drive belt between two belt endpoints (pulleys). Motion flows over belts only.
 * <p>
 * Belts are undirected: the endpoints are stored in canonical order, so {@code (a, b)} and {@code (b, a)} are equal.
 */
public record Belt(BlockPos first, BlockPos second) {

    /**
     * Longest belt between the centres of its endpoints, in blocks.
     */
    public static final double MAX_LENGTH = 16.0;

    public static final Codec<Belt> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("first").forGetter(Belt::first),
            BlockPos.CODEC.fieldOf("second").forGetter(Belt::second)
    ).apply(instance, Belt::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Belt> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            Belt::first,
            BlockPos.STREAM_CODEC,
            Belt::second,
            Belt::new
    );

    public Belt {
        if (first.compareTo(second) > 0) {
            BlockPos swap = first;
            first = second;
            second = swap;
        }
        first = first.immutable();
        second = second.immutable();
    }

    public boolean connects(BlockPos pos) {
        return this.first.equals(pos) || this.second.equals(pos);
    }

    /**
     * @return the endpoint at the other end of this belt, or {@code pos} if this belt does not touch it
     */
    public BlockPos other(BlockPos pos) {
        if (this.first.equals(pos)) {
            return this.second;
        }
        if (this.second.equals(pos)) {
            return this.first;
        }
        return pos;
    }

    /**
     * @return the distance between the centres of both endpoints
     */
    public double length() {
        return Math.sqrt(this.first.getCenter().distanceToSqr(this.second.getCenter()));
    }

    /**
     * @return all chunks the straight line between the endpoints passes through, used to decide which players get the
     * belt synced
     */
    public Set<ChunkPos> chunks() {
        Set<ChunkPos> result = new HashSet<>();
        Vec3 a = this.first.getCenter();
        Vec3 b = this.second.getCenter();
        int steps = Math.max(1, (int) Math.ceil(this.length() * 2));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.lerp(b, (double) i / steps);
            BlockPos pos = BlockPos.containing(p);
            result.add(new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4));
        }
        return result;
    }
}
