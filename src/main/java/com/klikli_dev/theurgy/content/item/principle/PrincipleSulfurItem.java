// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.item.principle;

import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import net.minecraft.world.item.Item;

/**
 * Item representing one of the six {@link SulfurAspect} principles for multiblock alchemy.
 */
public class PrincipleSulfurItem extends Item {
    private final SulfurAspect aspect;

    public PrincipleSulfurItem(Properties properties, SulfurAspect aspect) {
        super(properties);
        this.aspect = aspect;
    }

    public SulfurAspect aspect() {
        return this.aspect;
    }
}
