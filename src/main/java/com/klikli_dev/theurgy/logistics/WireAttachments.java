// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Resolves the world position where wires attach to a block. Blocks implementing {@link HasWireEndPoint} can move the
 * attachment away from the block centre (for example the crystal emitter's terminal knob).
 */
public final class WireAttachments {

    private WireAttachments() {
    }

    public static Vec3 resolve(Level level, BlockPos pos) {
        if (level != null && level.hasChunkAt(pos)) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof HasWireEndPoint endpoint) {
                return Vec3.atLowerCornerOf(pos).add(endpoint.getWireAttachment(state));
            }
        }
        return Vec3.atCenterOf(pos);
    }

    public static Vec3 resolve(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof HasWireEndPoint endpoint) {
            return Vec3.atLowerCornerOf(pos).add(endpoint.getWireAttachment(state));
        }
        return Vec3.atCenterOf(pos);
    }
}
