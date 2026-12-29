// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render.inworldhud.provider;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlockEntity;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorSideCycler;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorStatus;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDBuilder;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDProvider;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class LogisticsConnectorInWorldHUDProvider implements InWorldHUDProvider {

    @Override
    public boolean applies(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return blockEntity instanceof LogisticsItemConnectorBlockEntity
                || blockEntity instanceof LogisticsFluidConnectorBlockEntity;
    }

    @Override
    public void appendServerData(InWorldHUDBuilder builder, ServerPlayer player, ServerLevel level, BlockPos pos,
                                 BlockState state, @Nullable BlockEntity blockEntity) {
        var direction = state.getValue(LogisticsConnectorDirection.PROPERTY);
        if (blockEntity instanceof LogisticsItemConnectorBlockEntity connector) {
            appendConnectorLines(builder, level, LogisticsConnectorKind.ITEM, direction,
                    connector.currentTargetSide(), connector.defaultTargetSide(), connector.targetPos(),
                    connector.colour(), connector.filter().filter().item(),
                    LogisticsConnectorStatus.evaluate(connector));
        } else if (blockEntity instanceof LogisticsFluidConnectorBlockEntity connector) {
            appendConnectorLines(builder, level, LogisticsConnectorKind.FLUID, direction,
                    connector.currentTargetSide(), connector.defaultTargetSide(), connector.targetPos(),
                    connector.colour(), connector.filter().filter().item(),
                    LogisticsConnectorStatus.evaluate(connector));
        }
    }

    public static void appendConnectorLines(InWorldHUDBuilder builder, ServerLevel level,
                                            LogisticsConnectorKind kind, LogisticsConnectorDirection direction,
                                            Direction currentSide, Direction defaultSide, BlockPos targetPos,
                                            @Nullable DyeColor colour, ItemStack filter,
                                            LogisticsConnectorStatus.ConnectorState status) {
        builder.addLine(Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_DIRECTION,
                directionName(direction)).withStyle(ChatFormatting.GRAY));
        builder.addLine(Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_TARGET,
                MercuryFluxInfrastructureInWorldHUDProvider.targetName(level, targetPos),
                targetPos.getX(), targetPos.getY(), targetPos.getZ()).withStyle(ChatFormatting.GRAY));
        if (currentSide != defaultSide) {
            builder.addLine(Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_SIDE,
                    LogisticsConnectorSideCycler.sideName(currentSide)).withStyle(ChatFormatting.GRAY));
        }
        builder.addLine(Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_FILTER,
                filter.isEmpty()
                        ? Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_FILTER_NONE)
                        : filter.getHoverName()).withStyle(ChatFormatting.GRAY));
        builder.addLine(status.stateLine(kind));
        builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux_colour",
                LogisticsColours.displayName(colour)).withStyle(ChatFormatting.DARK_GRAY));
    }

    public static Component directionName(LogisticsConnectorDirection direction) {
        return Component.translatable(direction == LogisticsConnectorDirection.TAKES_OUT
                ? TheurgyConstants.I18n.Message.CONNECTOR_HUD_TAKES_OUT
                : TheurgyConstants.I18n.Message.CONNECTOR_HUD_PUTS_IN);
    }
}
