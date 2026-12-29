// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.logistics;

import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented by logistics nodes that can be assigned to a colour sub-network by clicking them with a dye.
 */
public interface LogisticsColourSetter {
    /**
     * @return the current colour, or {@code null} for the uncoloured sub-network.
     */
    @Nullable DyeColor colour();

    void colour(@Nullable DyeColor colour);
}
