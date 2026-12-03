// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.fluid;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * Gaseous fluid type of steam. Rendered translucent with the still and flowing textures, tinted light grey-white.
 * <p>
 * Steam has no bucket and no placed block: it only moves through tanks and engines, see the motion system.
 */
public class SteamFluidType extends FluidType {
    public final Identifier still;
    public final Identifier flowing;
    public final int tint;

    /**
     * @param properties the general properties of the fluid type
     * @param still      the still texture, as a block texture location
     * @param flowing    the flowing texture, as a block texture location
     * @param tint       the ARGB tint applied to both textures
     */
    public SteamFluidType(Properties properties, Identifier still, Identifier flowing, int tint) {
        super(properties);
        this.still = still;
        this.flowing = flowing;
        this.tint = tint;
    }
}
