// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Colour helpers for logistics sub-networks. A {@code null} colour means "uncoloured", the default
 * sub-network that interacts only with other uncoloured nodes.
 */
public final class LogisticsColours {
    private LogisticsColours() {
    }

    /**
     * Maps a legacy integer frequency to a colour. Frequency 0 becomes uncoloured; all other values map
     * deterministically onto the 16 dye colours. Frequency 1 maps to white, 2 to orange, ... 16 to black
     * and then the pattern repeats, so frequencies 1, 17, 33, ... all share one colour. Collisions for
     * frequencies beyond the 16 colours are unavoidable.
     */
    public static @Nullable DyeColor fromLegacyFrequency(int frequency) {
        if (frequency == 0) {
            return null;
        }
        return DyeColor.byId(Math.floorMod(frequency - 1, DyeColor.VALUES.size()));
    }

    /**
     * Returns the dye colour carried by the given stack using the item dye component, so vanilla and
     * modded items that declare {@link DataComponents#DYE} behave the same way.
     */
    public static @Nullable DyeColor fromStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        return stack.get(DataComponents.DYE);
    }

    public static Component displayName(@Nullable DyeColor colour) {
        if (colour == null) {
            return Component.translatable("theurgy.logistics.colour.uncoloured").withStyle(ChatFormatting.GRAY);
        }
        return Component.translatable("color.minecraft." + colour.getName()).withColor(colour.getTextColor());
    }

    /**
     * Brass colour used for the uncoloured sub-network. Stored as opaque ARGB for model tinting.
     */
    public static final int UNCOLOURED_TINT = 0xFFC9A052;

    /**
     * RGB tint for colour-tinted model layers. Uncoloured uses brass so the band is still visibly tinted.
     */
    public static int tintColor(@Nullable DyeColor colour) {
        return colour == null ? UNCOLOURED_TINT : colour.getTextureDiffuseColor();
    }
}
