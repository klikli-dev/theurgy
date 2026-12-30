// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pulley;

import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeAnchorProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented by blocks that a {@link PulleyBlock} can be attached to: engines, grinder, centrifuge motor, bellows, pump
 * and the mercurial engine pedestal.
 * <p>
 * A pulley is physically attached to this block: {@link #allowsPulleyOn} and {@link PulleyBlock#canSurvive} use it, and
 * the belt's wheel normal and obstruction checks use the attached block. The motion machine a pulley serves is separate:
 * for most hosts it is the host itself, but the mercurial engine pedestal serves the engine directly above it, see
 * {@link #motionMachineOf}. Motion code resolves the machine, never the attached block alone.
 */
public interface PulleyHost {

    /**
     * @param state the host's block state
     * @param side  the direction from the host to the pulley
     * @return true if a pulley may be attached to this side of the host
     */
    boolean allowsPulleyOn(BlockState state, Direction side);

    /**
     * Placement and survival check with world context, so hosts can consider neighbouring blocks (e.g. a flux receiver
     * occupying a socket).
     *
     * @param level     the level, to check neighbour blocks
     * @param hostPos   position of the attached block
     * @param state     the host's block state
     * @param side      the direction from the host to the pulley
     * @return true if a pulley may be attached to this side of the host right now
     */
    default boolean allowsPulleyOn(LevelReader level, BlockPos hostPos, BlockState state, Direction side) {
        return this.allowsPulleyOn(state, side);
    }

    /**
     * The motion machine a pulley on this block serves: an engine or a consumer whose motion the belt drives. Defaults to
     * the host itself. Override when the pulley is attached to a different block than the machine it serves.
     *
     * @param level    the level, to check the machine block
     * @param hostPos  the position of the attached block
     * @param hostState the state of the attached block
     * @return the position of the motion machine, or null if none is present (or its chunk is not loaded)
     */
    default @Nullable BlockPos motionMachineOf(LevelReader level, BlockPos hostPos, BlockState hostState) {
        return hostPos;
    }

    /**
     * Converts a face from the north-facing local frame of a block into the world frame, using its HORIZONTAL_FACING.
     *
     * @return the world direction of {@code localFace}
     */
    static Direction worldFace(BlockState state, Direction localFace) {
        Direction result = localFace;
        if (localFace.getAxis().isHorizontal()) {
            for (int i = 0; i < PipeAnchorProvider.quarterTurns(state); i++) {
                result = result.getClockWise();
            }
        }
        return result;
    }
}
