// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeAnchorProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Marks a block as part of an apparatus network. Apparatus blocks connect through brass pipes at the anchors declared
 * by {@link PipeAnchorProvider}, or directly when both adjacent blocks opt into a physical coupling via
 * {@link #connectsDirectlyTo}.
 */
public interface ApparatusBlock extends PipeAnchorProvider {

    /**
     * @return true if this block couples directly (without a pipe) to {@code neighbourState} in {@code direction}.
     */
    default boolean connectsDirectlyTo(BlockState state, Direction direction, BlockState neighbourState) {
        return false;
    }

    /**
     * @return false if this block state is not a node of the network, e.g. the upper half of a two-block apparatus.
     * Such states are neither visited by a network scan nor linked to.
     */
    default boolean isNetworkNode(BlockState state) {
        return true;
    }

    /**
     * @return the position that interactions, the HUD and Jade on {@code pos} resolve to, e.g. the lower half of a
     * two-block apparatus. Defaults to {@code pos}.
     */
    default BlockPos interactionPos(BlockState state, BlockPos pos) {
        return pos;
    }

    /**
     * @return true if this block needs a direct brass pipe connection to interact with the multiblock network
     * (e.g. transferring fluids, items, or pooled motion), rather than only coupling physically to an adjacent block.
     */
    default boolean requiresPipeConnection() {
        return false;
    }
}
