// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Result of aiming a wire link from a chosen start point. Shared by wire item interaction, the HUD and the preview
 * renderer so client and server agree on what a click would do.
 */
public enum WireLinkState {
    CONNECT,
    REMOVE,
    OUT_OF_RANGE,
    WRONG_DIMENSION,
    SAME_BLOCK;

    public static WireLinkState forEndpoint(ResourceKey<Level> startDimension, ResourceKey<Level> currentDimension,
                                            BlockPos start, BlockPos target, @Nullable Wire existingWire,
                                            int maxRange) {
        if (!startDimension.equals(currentDimension)) {
            return WRONG_DIMENSION;
        }
        if (start.equals(target)) {
            return SAME_BLOCK;
        }
        if (existingWire != null) {
            return REMOVE;
        }
        if (start.distManhattan(target) > maxRange) {
            return OUT_OF_RANGE;
        }
        return CONNECT;
    }

    public static WireLinkState forCursor(ResourceKey<Level> startDimension, ResourceKey<Level> currentDimension,
                                          BlockPos start, BlockPos cursorBlock, int maxRange) {
        if (!startDimension.equals(currentDimension)) {
            return WRONG_DIMENSION;
        }
        if (start.distManhattan(cursorBlock) > maxRange) {
            return OUT_OF_RANGE;
        }
        return CONNECT;
    }
}
