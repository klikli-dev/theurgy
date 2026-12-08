// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeAnchorProvider;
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
}
