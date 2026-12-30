// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Runtime status of a mercury flux transmitter or relay, used by the HUD, Jade, diagnostics and the selection feedback.
 */
public enum MercuryFluxTransporterStatus {
    ACTIVE,
    DISABLED,
    NO_TARGET,
    OUT_OF_RANGE,
    BLOCKED,
    LOOP,
    NO_FLUX,
    TARGET_FULL,
    NEEDS_RECEIVER,
    TARGET_INVALID;

    public String translationKey() {
        return "theurgy.apparatus.mercury_flux_transmitter.status." + this.name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        ChatFormatting color = switch (this) {
            case ACTIVE -> ChatFormatting.AQUA;
            case DISABLED, NO_TARGET, OUT_OF_RANGE, BLOCKED, LOOP, NEEDS_RECEIVER, TARGET_INVALID -> ChatFormatting.YELLOW;
            case NO_FLUX, TARGET_FULL -> ChatFormatting.GRAY;
        };
        return Component.translatable(this.translationKey()).withStyle(color);
    }

    public boolean isActive() {
        return this == ACTIVE;
    }
}
