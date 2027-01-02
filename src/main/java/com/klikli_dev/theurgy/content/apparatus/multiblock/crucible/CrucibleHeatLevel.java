// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crucible;

import org.jetbrains.annotations.Nullable;

/**
 * Heat levels a Crucible can work with, ordered from coldest to hottest. Passive fire and lava are colder than a plain
 * heater; REFINED comes from a Mercurial Heater or a Heater with powered bellows; SUBLIMATED additionally needs a
 * charged Flux Coil facing the Crucible beside a Mercurial Heater.
 * <p>
 * The yield offset is relative to the CRUDE heater reference yield stored in the recipe data, see
 * {@link CrucibleConstants}.
 */
public enum CrucibleHeatLevel {
    FIRE("fire", CrucibleConstants.HEAT_OFFSET_FIRE_PERCENT),
    LAVA("lava", CrucibleConstants.HEAT_OFFSET_LAVA_PERCENT),
    CRUDE("crude", CrucibleConstants.HEAT_OFFSET_CRUDE_PERCENT),
    REFINED("refined", CrucibleConstants.HEAT_OFFSET_REFINED_PERCENT),
    SUBLIMATED("sublimated", CrucibleConstants.HEAT_OFFSET_SUBLIMATED_PERCENT);

    private final String serializedName;
    private final int yieldOffsetPercent;

    CrucibleHeatLevel(String serializedName, int yieldOffsetPercent) {
        this.serializedName = serializedName;
        this.yieldOffsetPercent = yieldOffsetPercent;
    }

    public String getSerializedName() {
        return this.serializedName;
    }

    public int yieldOffsetPercent() {
        return this.yieldOffsetPercent;
    }

    public String translationKey() {
        return "theurgy.apparatus.crucible.heat." + this.serializedName;
    }

    /**
     * @return the colder of the two levels, or the non-null one
     */
    public static @Nullable CrucibleHeatLevel lower(@Nullable CrucibleHeatLevel first, @Nullable CrucibleHeatLevel second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return first.ordinal() <= second.ordinal() ? first : second;
    }

    public static @Nullable CrucibleHeatLevel byOrdinal(int ordinal) {
        CrucibleHeatLevel[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
    }
}
