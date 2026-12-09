// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge;

/**
 * Implemented by apparatus controllers that drive 3-block centrifuge separation.
 */
public interface CentrifugeController {

    /**
     * @return true if the master controller holds an item currently waiting to be separated by the centrifuges
     */
    boolean hasSeparationWork();
}
