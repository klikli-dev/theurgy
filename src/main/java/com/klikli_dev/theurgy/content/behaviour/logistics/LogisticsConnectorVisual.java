// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.logistics;

/**
 * Common client-visible state of logistics connectors, used by the connector renderer.
 */
public interface LogisticsConnectorVisual {
    boolean isEnabled();

    boolean isRedstonePowered();
}
