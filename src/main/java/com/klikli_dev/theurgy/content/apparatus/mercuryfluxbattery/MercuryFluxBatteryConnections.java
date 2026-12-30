// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery;

import com.klikli_dev.theurgy.content.apparatus.caloricfluxemitter.CaloricFluxEmitterBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.ApparatusPipe;
import com.klikli_dev.theurgy.content.apparatus.reformationarray.SulfuricFluxEmitterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Derives how a face of a mercury flux battery is connected to its neighbour. The connection type is not stored in the
 * block state (which already has one bit per face for battery links); the baked model and tests compute it on demand.
 * <p>
 * Priority from highest to lowest: a linked battery face, a flux apparatus mounted on the face, a brass pipe or a
 * side-touching excitation coil connected to the face, nothing. An excitation coil uses the pipe port on horizontal
 * battery faces so it meets the coil's side flanges, and the mount socket directly above or below the battery so it
 * does not clip the coil or its crystal.
 */
public final class MercuryFluxBatteryConnections {

    public enum ConnectionType {
        NONE,
        BATTERY,
        MOUNT,
        PIPE
    }

    private MercuryFluxBatteryConnections() {
    }

    /**
     * @return the connection type of the given battery face in the world, always {@link ConnectionType#NONE} for
     * non-battery states.
     */
    public static ConnectionType connectionType(BlockGetter level, BlockPos pos, BlockState state, Direction face) {
        if (!(state.getBlock() instanceof MercuryFluxBatteryBlock)) {
            return ConnectionType.NONE;
        }
        return connectionType(state, face, level.getBlockState(pos.relative(face)));
    }

    /**
     * Side-safe lookup from the battery state and the state of the block in front of {@code face}.
     */
    public static ConnectionType connectionType(BlockState state, Direction face, BlockState neighbourState) {
        if (!(state.getBlock() instanceof MercuryFluxBatteryBlock)) {
            return ConnectionType.NONE;
        }
        // A face linked to another battery always shows the link, even if the neighbour changes for a moment.
        if (state.getValue(MercuryFluxBatteryBlock.PROPERTY_BY_DIRECTION.get(face))
                || neighbourState.getBlock() instanceof MercuryFluxBatteryBlock) {
            return ConnectionType.BATTERY;
        }
        if (neighbourState.getBlock() instanceof ExcitationCoilBlock) {
            return face.getAxis().isVertical() ? ConnectionType.MOUNT : ConnectionType.PIPE;
        }
        if (MercuryFluxReceiverBlock.isAttachedTo(neighbourState, face)) {
            return ConnectionType.PIPE;
        }
        if (isMount(neighbourState, face)) {
            return ConnectionType.MOUNT;
        }
        if (isConnectedPipe(neighbourState, face)) {
            return ConnectionType.PIPE;
        }
        return ConnectionType.NONE;
    }

    /**
     * @return bit mask with two bits per direction (see {@link ConnectionType#ordinal()}): connections of all faces
     */
    public static int connectionMask(BlockGetter level, BlockPos pos, BlockState state) {
        int mask = 0;
        for (Direction face : Direction.values()) {
            mask |= connectionType(level, pos, state, face).ordinal() << (face.get3DDataValue() * 2);
        }
        return mask;
    }

    /**
     * A flux apparatus block mounted on the battery face. Directional apparatus count only when their mounting surface
     * faces the battery, i.e. when their {@code FACING} points away from the battery face.
     */
    public static boolean isMount(BlockState neighbourState, Direction face) {
        Block block = neighbourState.getBlock();
        if (block instanceof MercuryFluxTransporterBlock
                || block instanceof LogisticsMercuryFluxConnectorBlock
                || block instanceof CaloricFluxEmitterBlock
                || block instanceof SulfuricFluxEmitterBlock) {
            return neighbourState.hasProperty(DirectionalBlock.FACING)
                    && neighbourState.getValue(DirectionalBlock.FACING) == face;
        }
        return false;
    }

    /**
     * A brass pipe piece whose arm actually connects across the face towards the battery.
     */
    public static boolean isConnectedPipe(BlockState neighbourState, Direction face) {
        return neighbourState.getBlock() instanceof ApparatusPipe
                && ApparatusPipe.isConnected(neighbourState, face.getOpposite());
    }
}
