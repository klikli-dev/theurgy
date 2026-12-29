// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.logistics;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Implemented by logistics connectors whose accessed side on the attached target block can be cycled with the
 * Mercurial Wand.
 */
public interface LogisticsSideConfigurable {

    LogisticsConnectorKind kind();

    /**
     * The attached side of the target block. This is the default accessed side.
     */
    Direction defaultTargetSide();

    /**
     * The side of the target block that is currently accessed.
     */
    Direction currentTargetSide();

    @Nullable
    Direction directionOverride();

    /**
     * Sets the accessed side. {@code null} resets it to the default (attached) side.
     */
    void setTargetSide(@Nullable Direction side);

    BlockPos targetPos();

    List<Direction> validTargetSides();

    default Component targetCapabilityName() {
        return switch (this.kind()) {
            case ITEM -> Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_TARGET_INVENTORY);
            case FLUID -> Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_TARGET_TANK);
            case FLUX -> Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_TARGET_FLUX);
        };
    }
}
