// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pipe;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.HashSet;
import java.util.Set;

/**
 * Implemented by blocks that brass pipes can connect to, to declare where on each face a pipe may attach.
 * <p>
 * Anchors are declared in the block's local frame, where the block faces north. The default implementation
 * of {@link #getPipeAnchors(BlockState, Direction)} rotates them to the block's actual facing.
 * <p>
 * By default every face has a single anchor at its centre.
 */
public interface PipeAnchorProvider {

    /**
     * @param localFace a face in the north-facing local frame of the block
     * @return the in-plane lanes at which a pipe can attach to that face. The component along the face normal is ignored.
     */
    default Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return Set.of(PipeLane.CENTER);
    }

    /**
     * @return the in-plane lanes at which a pipe can attach to the given world face, for the given block state
     * (taking the HORIZONTAL_FACING rotation into account, if present). Normal components are normalised to CENTER.
     */
    default Set<PipeLane> getPipeAnchors(BlockState state, Direction face) {
        int turns = quarterTurns(state);
        //Map the world face back into the local frame: rotate by the inverse of the facing rotation.
        Direction localFace = face;
        if (face.getAxis().isHorizontal()) {
            for (int i = 0; i < Math.floorMod(-turns, 4); i++) {
                localFace = localFace.getClockWise();
            }
        }

        Set<PipeLane> result = new HashSet<>();
        for (PipeLane lane : this.getLocalPipeAnchors(localFace)) {
            result.add(lane.rotateYQuarterTurns(turns).inPlane(face.getAxis()));
        }
        return result;
    }

    /**
     * How far, in pixels, a pipe has to reach into this block to meet its body. Blocks that fill their face, or have a
     * flange on it, return 0. For any other value the pipe is extended and ends in a collar. This is only visual.
     */
    default double getPipeInset(BlockState state, Direction face) {
        return 0.0;
    }

    /**
     * @return the number of clockwise quarter turns from north to the block's HORIZONTAL_FACING, or 0 if it has none.
     */
    static int quarterTurns(BlockState state) {
        if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return 0;
        }
        return switch (state.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }
}
