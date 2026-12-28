// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.item.principle;

import com.klikli_dev.theurgy.content.principle.MercuryTier;
import net.minecraft.world.item.Item;

/**
 * Item representing one of the three {@link MercuryTier} purity tiers for multiblock alchemy.
 */
public class PrincipleMercuryItem extends Item {
    private final MercuryTier tier;

    public PrincipleMercuryItem(Properties properties, MercuryTier tier) {
        super(properties);
        this.tier = tier;
    }

    public MercuryTier tier() {
        return this.tier;
    }
}
