// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.logistics;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Shared click interactions for logistics connectors: dye colour selection and direction flipping.
 */
public final class LogisticsConnectorInteractions {
    private LogisticsConnectorInteractions() {
    }

    /**
     * Clicking with a dye sets the colour; clicking with the same dye resets to uncoloured. The dye is never consumed.
     */
    public static InteractionResult trySetColour(ItemStack stack, Player player, LogisticsColourSetter setter) {
        DyeColor dye = LogisticsColours.fromStack(stack);
        if (dye == null) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide()) {
            DyeColor next = Objects.equals(setter.colour(), dye) ? null : dye;
            setter.colour(next);
            player.sendOverlayMessage(colourMessage(next));
        }
        return InteractionResult.SUCCESS;
    }

    public static Component colourMessage(@Nullable DyeColor colour) {
        if (colour == null) {
            return Component.translatable(TheurgyConstants.I18n.Message.LOGISTICS_COLOUR_RESET);
        }
        return Component.translatable(TheurgyConstants.I18n.Message.LOGISTICS_COLOUR_SET, LogisticsColours.displayName(colour));
    }

    public static Component directionMessage(LogisticsConnectorDirection direction) {
        return Component.translatable(direction == LogisticsConnectorDirection.TAKES_OUT
                ? TheurgyConstants.I18n.Message.LOGISTICS_CONNECTOR_TAKES_OUT
                : TheurgyConstants.I18n.Message.LOGISTICS_CONNECTOR_PUTS_IN);
    }
}
