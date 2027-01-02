// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion.relay;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/**
 * A block that passes motion on between its pulleys: a gearbox or an axle. Each side of a relay block is either open
 * towards motion or closed. Two relay blocks join into one relay only if they are next to each other and both are open
 * towards the shared face, see {@link #connects}.
 */
public interface MotionRelayBlock {

    /**
     * Mask with every one of the six faces open (a gearbox).
     */
    int ALL_FACES = (1 << 6) - 1;

    /**
     * @return the mask of faces of this relay block that are open towards motion, see {@link #bit}
     */
    int openFaceMask(BlockState state);

    default boolean isOpen(BlockState state, Direction side) {
        return isOpen(this.openFaceMask(state), side);
    }

    static int bit(Direction side) {
        return 1 << side.get3DDataValue();
    }

    static int mask(Direction... sides) {
        int mask = 0;
        for (Direction side : sides) {
            mask |= bit(side);
        }
        return mask;
    }

    static int mask(Set<Direction> sides) {
        int mask = 0;
        for (Direction side : sides) {
            mask |= bit(side);
        }
        return mask;
    }

    static boolean isOpen(int mask, Direction side) {
        return (mask & bit(side)) != 0;
    }

    static int openFaceMask(Block block, BlockState state) {
        return block instanceof MotionRelayBlock relay ? relay.openFaceMask(state) : 0;
    }

    /**
     * Two neighbouring relay blocks join if the first is open towards the second and the second is open back towards the
     * first.
     */
    static boolean connects(int firstMask, int secondMask, Direction sideFromFirst) {
        return isOpen(firstMask, sideFromFirst) && isOpen(secondMask, sideFromFirst.getOpposite());
    }

    static boolean isRelay(Block block) {
        return block instanceof MotionRelayBlock;
    }
}
