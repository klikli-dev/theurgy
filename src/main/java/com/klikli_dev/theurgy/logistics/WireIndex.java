// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimaps;
import com.google.common.collect.SetMultimap;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Client-side lookup of wires by block position, so renderers and HUD code can ask "has a wire" in O(1) instead of
 * scanning the full wire set every frame. Also kept client-free so it can be unit-tested.
 */
public final class WireIndex {

    private final SetMultimap<BlockPos, Wire> wiresByBlockPos = Multimaps.synchronizedSetMultimap(HashMultimap.create());

    public void add(Wire wire) {
        this.wiresByBlockPos.put(wire.from(), wire);
        this.wiresByBlockPos.put(wire.to(), wire);
    }

    public void remove(Wire wire) {
        this.wiresByBlockPos.remove(wire.from(), wire);
        this.wiresByBlockPos.remove(wire.to(), wire);
    }

    public void clear() {
        this.wiresByBlockPos.clear();
    }

    public boolean hasWireAt(BlockPos pos) {
        return !this.wiresByBlockPos.get(pos).isEmpty();
    }

    public Set<Wire> wiresAt(BlockPos pos) {
        return Set.copyOf(this.wiresByBlockPos.get(pos));
    }

    public @Nullable Wire findWire(BlockPos a, BlockPos b) {
        for (Wire wire : this.wiresByBlockPos.get(a)) {
            if ((wire.from().equals(a) && wire.to().equals(b)) || (wire.from().equals(b) && wire.to().equals(a))) {
                return wire;
            }
        }
        return null;
    }
}
