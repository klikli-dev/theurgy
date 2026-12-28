// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.hud;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * One line of an apparatus crosshair HUD panel, modeled after Principia Magica's InfoRow.
 */
public record ApparatusInfoRow(Component text, int color, ItemStack item, int marker, float barFraction, int barColor) {

    public static final int TEXT_COLOR = 0xFFFFFFFF;
    public static final int NEUTRAL_COLOR = 0xFFAAAAAA;
    public static final int HINT_COLOR = 0xFF888888;
    public static final int VALID_COLOR = 0xFF55DD55;
    public static final int PROBLEM_COLOR = 0xFFFF5555;
    public static final int WARNING_COLOR = 0xFFFFAA55;
    public static final int PROGRESS_COLOR = 0xFFFFD36B;
    public static final int FLUX_COLOR = 0xFF55CCFF;
    public static final float NO_BAR = -1.0F;

    public static ApparatusInfoRow plain(Component text) {
        return colored(text, TEXT_COLOR);
    }

    public static ApparatusInfoRow colored(Component text, int color) {
        return new ApparatusInfoRow(text, color, ItemStack.EMPTY, 0, NO_BAR, 0);
    }

    public static ApparatusInfoRow withItem(ItemStack item, Component text) {
        return withItem(item, text, TEXT_COLOR);
    }

    public static ApparatusInfoRow withItem(ItemStack item, Component text, int color) {
        return new ApparatusInfoRow(text, color, item, 0, NO_BAR, 0);
    }

    public static ApparatusInfoRow withBar(Component text, float fraction, int barColor) {
        return new ApparatusInfoRow(text, TEXT_COLOR, ItemStack.EMPTY, 0, Mth.clamp(fraction, 0.0F, 1.0F), barColor);
    }

    public boolean hasItem() {
        return !this.item.isEmpty();
    }

    public boolean hasBar() {
        return this.barFraction >= 0.0F;
    }
}
