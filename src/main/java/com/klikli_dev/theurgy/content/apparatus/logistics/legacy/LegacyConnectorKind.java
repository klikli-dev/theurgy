// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logistics.legacy;

import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;

/**
 * Kinds of the old logistics inserter/extractor blocks that are converted to the unified connectors on load.
 */
@Deprecated(forRemoval = true)
// TODO remove in the next Minecraft version once legacy worlds no longer exist.
public enum LegacyConnectorKind {
    ITEM_PUTS_IN(LogisticsConnectorDirection.PUTS_IN, false),
    ITEM_TAKES_OUT(LogisticsConnectorDirection.TAKES_OUT, false),
    FLUID_PUTS_IN(LogisticsConnectorDirection.PUTS_IN, true),
    FLUID_TAKES_OUT(LogisticsConnectorDirection.TAKES_OUT, true);

    private final LogisticsConnectorDirection direction;
    private final boolean fluid;

    LegacyConnectorKind(LogisticsConnectorDirection direction, boolean fluid) {
        this.direction = direction;
        this.fluid = fluid;
    }

    public LogisticsConnectorDirection direction() {
        return this.direction;
    }

    public boolean fluid() {
        return this.fluid;
    }

    public int defaultExtractionAmount() {
        return this.fluid ? 5000 : 64;
    }
}
