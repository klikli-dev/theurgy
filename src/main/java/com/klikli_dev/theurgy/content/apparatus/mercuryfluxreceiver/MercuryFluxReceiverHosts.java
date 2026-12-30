// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver;

import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideMode;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideModeSetter;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeAnchorProvider;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared rules for which machine faces accept a flux receiver. Machines with declared ports implement
 * {@link MercuryFluxReceiverHost}; all others use the default of any side whose flux capability accepts flux.
 */
public final class MercuryFluxReceiverHosts {

    private MercuryFluxReceiverHosts() {
    }

    /**
     * @return true if a receiver attached to {@code side} of the machine at {@code pos} may push flux into it.
     */
    public static boolean accepts(Level level, BlockPos pos, BlockState state, Direction side) {
        if (!level.hasChunkAt(pos)) {
            return false;
        }
        if (state.getBlock() instanceof MercuryFluxReceiverHost host) {
            return host.acceptsFluxReceiver(level, pos, state, side)
                    && level.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, pos, state, null, side) != null;
        }
        if (state.getBlock() instanceof MercuryFluxReceiverBlock
                || state.getBlock() instanceof MercuryFluxTransporterBlock) {
            return false;
        }
        if (level.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, pos, state, null, side) == null) {
            return false;
        }
        if (level.getBlockEntity(pos) instanceof SideModeSetter setter) {
            SideMode mode = setter.getSideMode(side);
            return mode == SideMode.INPUT || mode == SideMode.BOTH;
        }
        return true;
    }

    /**
     * @return true if the given world face maps to a local face that declares a brass pipe flange, i.e. a connector
     * the receiver can show on. Used by the heater and flux coil, whose flanged local sides are east, west and south.
     */
    public static boolean isFlangedPipeSide(PipeAnchorProvider anchors, BlockState state, Direction side) {
        Direction localFace = toLocalFace(state, side);
        return !localFace.getAxis().isVertical() && !anchors.getLocalPipeAnchors(localFace).isEmpty();
    }

    /**
     * Maps a world face back into the north-facing local frame of a block with a horizontal facing.
     */
    public static Direction toLocalFace(BlockState state, Direction side) {
        int turns = PipeAnchorProvider.quarterTurns(state);
        Direction localFace = side;
        if (side.getAxis().isHorizontal()) {
            for (int i = 0; i < Math.floorMod(-turns, 4); i++) {
                localFace = localFace.getClockWise();
            }
        }
        return localFace;
    }
}
