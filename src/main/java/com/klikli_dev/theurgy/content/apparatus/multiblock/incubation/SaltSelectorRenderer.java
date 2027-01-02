// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Renders the pipe-mounted salt selector with the selected salt icon on its panel.
 */
public class SaltSelectorRenderer extends SelectorRenderer<SaltSelectorBlockEntity> {

    public SaltSelectorRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }
}
