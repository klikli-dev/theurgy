// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;

/**
 * Loop detection for transmitter and relay chains. A transmitter or relay may target another transmitter or relay, forming a
 * functional graph; a target is rejected when following the chain of targets would lead back to the source, which
 * covers both two-block ping-pong and longer loops. Chunks are never loaded.
 */
public final class MercuryFluxTransporterLinkCheck {

    private static final int MAX_CHAIN_LENGTH = 64;

    private MercuryFluxTransporterLinkCheck() {
    }

    public static boolean wouldCreateLoop(Level level, BlockPos sourcePos, BlockPos targetPos) {
        if (targetPos.equals(sourcePos)) {
            return true;
        }
        Set<BlockPos> visited = new HashSet<>();
        BlockPos current = targetPos;
        for (int i = 0; i < MAX_CHAIN_LENGTH; i++) {
            if (!visited.add(current)) {
                //A loop that does not include the source does not concern this link.
                return false;
            }
            if (!level.hasChunkAt(current)) {
                return false;
            }
            if (!(level.getBlockEntity(current) instanceof MercuryFluxTransporterBlockEntity transporter)) {
                return false;
            }
            if (transporter.getSelectedPoints().isEmpty()) {
                return false;
            }
            BlockPos next = transporter.getSelectedPoints().getFirst().getBlockPos();
            if (next.equals(sourcePos)) {
                return true;
            }
            if (next.equals(current)) {
                return false;
            }
            current = next;
        }
        return false;
    }
}
