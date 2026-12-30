// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import net.minecraft.core.BlockPos;

/**
 * Shared inclusive range check for flux transmitters and relays. A target at exactly
 * {@link MercuryFluxTransporterBlockEntity#RANGE} blocks is still in range.
 */
public final class MercuryFluxTransporterRange {
    private MercuryFluxTransporterRange() {
    }

    public static boolean isInRange(BlockPos source, BlockPos target) {
        double range = MercuryFluxTransporterBlockEntity.RANGE;
        return source.distSqr(target) <= range * range;
    }
}
