// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Renders the pipe-mounted mercury selector with the selected mercury icon on its panel.
 */
public class MercurySelectorRenderer extends SelectorRenderer<MercurySelectorBlockEntity> {

    public MercurySelectorRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }
}
