// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Runtime status of a mercury flux receiver, used by the HUD, Jade, diagnostics and tests.
 */
public enum MercuryFluxReceiverStatus {
    ACTIVE,
    DISABLED,
    NO_MACHINE,
    UNSUITABLE_SIDE,
    NO_FLUX,
    TARGET_FULL;

    public String translationKey() {
        return "theurgy.apparatus.mercury_flux_receiver.status." + this.name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        ChatFormatting color = switch (this) {
            case ACTIVE -> ChatFormatting.AQUA;
            case DISABLED, NO_MACHINE, UNSUITABLE_SIDE -> ChatFormatting.YELLOW;
            case NO_FLUX, TARGET_FULL -> ChatFormatting.GRAY;
        };
        return Component.translatable(this.translationKey()).withStyle(color);
    }

    public boolean isActive() {
        return this == ACTIVE;
    }
}
