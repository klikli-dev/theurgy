// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.item.principle;

import com.klikli_dev.theurgy.content.principle.SaltDomain;
import net.minecraft.world.item.Item;

/**
 * Item representing one of the six {@link SaltDomain} principles for multiblock alchemy.
 */
public class PrincipleSaltItem extends Item {
    private final SaltDomain domain;

    public PrincipleSaltItem(Properties properties, SaltDomain domain) {
        super(properties);
        this.domain = domain;
    }

    public SaltDomain domain() {
        return this.domain;
    }
}
