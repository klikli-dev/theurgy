// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeAnchorProvider;

/**
 * Marks a block as part of an apparatus network. Apparatus blocks that are directly adjacent to each other are
 * always connected; they connect to brass pipes at the anchors declared by {@link PipeAnchorProvider}.
 */
public interface ApparatusBlock extends PipeAnchorProvider {
}
