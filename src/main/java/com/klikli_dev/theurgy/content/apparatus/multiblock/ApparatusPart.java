// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented by block entities of apparatus parts.
 */
public interface ApparatusPart {

    ApparatusRole getApparatusRole();

    /**
     * @return the position of the controller this part is linked to, or null if not linked.
     * The link is set by the controller while it scans its network and is not persisted.
     */
    @Nullable BlockPos getControllerPos();

    void setControllerPos(@Nullable BlockPos controllerPos);

    /**
     * @return whether the part is currently active. Synced to clients, for animations.
     */
    boolean isApparatusActive();

    void setApparatusActive(boolean active);
}
