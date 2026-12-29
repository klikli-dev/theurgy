// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render.inworldhud.provider;

import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlockEntity;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsColourSetter;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDBuilder;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDProvider;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class MercuryFluxInfrastructureInWorldHUDProvider implements InWorldHUDProvider {

    public static final String CONNECTOR_DISABLED = "theurgy.apparatus.mercury_flux_connector.status.disabled";
    public static final String CONNECTOR_LEGACY_DISABLED = "theurgy.apparatus.mercury_flux_connector.status.legacy_disabled";
    public static final String CONNECTOR_NO_TARGETS = "theurgy.apparatus.mercury_flux_connector.status.no_targets";
    public static final String CONNECTOR_NO_FLUX = "theurgy.apparatus.mercury_flux_connector.status.no_flux";
    public static final String CONNECTOR_TARGETS_FULL = "theurgy.apparatus.mercury_flux_connector.status.targets_full";

    @Override
    public boolean applies(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return blockEntity instanceof MercuryFluxTransporterBlockEntity
                || blockEntity instanceof LogisticsMercuryFluxConnectorBlockEntity;
    }

    @Override
    public void appendServerData(InWorldHUDBuilder builder, ServerPlayer player, ServerLevel level, BlockPos pos,
                                 BlockState state, @Nullable BlockEntity blockEntity) {
        if (blockEntity instanceof MercuryFluxTransporterBlockEntity transporter) {
            appendTransporterLines(builder, level, transporter);
        } else if (blockEntity instanceof LogisticsMercuryFluxConnectorBlockEntity connector) {
            appendConnectorLines(builder, connector);
        }
    }

    public static void appendTransporterLines(InWorldHUDBuilder builder, ServerLevel level, MercuryFluxTransporterBlockEntity emitter) {
        builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux_flow", emitter.getFlowRatePerTick()).withStyle(ChatFormatting.GRAY));
        builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux",
                emitter.mercuryFluxHandler.getAmountAsInt(), emitter.mercuryFluxHandler.getCapacityAsInt()).withStyle(ChatFormatting.GRAY));
        var target = emitter.getBeamTargetPos();
        if (target == null) {
            builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux_emitter.no_target").withStyle(ChatFormatting.GRAY));
        } else {
            builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux_emitter.target",
                    targetName(level, target), target.getX(), target.getY(), target.getZ()).withStyle(ChatFormatting.GRAY));
        }
        if (!emitter.getStatus().isActive()) {
            builder.addLine(emitter.getStatus().displayName());
        }
        if (emitter instanceof MercuryFluxRelayBlockEntity relay) {
            BlockPos sender = relay.getReceivingSenderPos();
            if (sender != null) {
                builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux_relay.receiving",
                        targetName(level, sender), sender.getX(), sender.getY(), sender.getZ()).withStyle(ChatFormatting.GRAY));
            }
        }
        if (emitter instanceof LogisticsColourSetter colourSetter) {
            builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux_colour",
                    LogisticsColours.displayName(colourSetter.colour())).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static void appendConnectorLines(InWorldHUDBuilder builder, LogisticsMercuryFluxConnectorBlockEntity connector) {
        builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux_flow", connector.getFlowRatePerTick()).withStyle(ChatFormatting.GRAY));
        builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux",
                connector.leafNode().buffer().getAmountAsInt(), connector.leafNode().buffer().getCapacityAsInt()).withStyle(ChatFormatting.GRAY));
        builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux_connector.targets", connector.getCachedSinkCount()).withStyle(ChatFormatting.GRAY));
        var reason = connectorIdleReasonKey(connector);
        if (reason != null) {
            builder.addLine(Component.translatable(reason).withStyle(ChatFormatting.YELLOW));
        }
        builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux_colour",
                LogisticsColours.displayName(connector.colour())).withStyle(ChatFormatting.DARK_GRAY));
    }

    public static @Nullable String connectorIdleReasonKey(LogisticsMercuryFluxConnectorBlockEntity connector) {
        if (connector.leafNode().legacyDisabled()) {
            return CONNECTOR_LEGACY_DISABLED;
        }
        if (!connector.isEnabled()) {
            return CONNECTOR_DISABLED;
        }
        if (connector.leafNode().buffer().getAmountAsInt() <= 0) {
            return CONNECTOR_NO_FLUX;
        }
        if (connector.getCachedSinkCount() <= 0) {
            return CONNECTOR_NO_TARGETS;
        }
        if (connector.getFlowRatePerTick() <= 0) {
            return CONNECTOR_TARGETS_FULL;
        }
        return null;
    }

    public static Component targetName(Level level, BlockPos pos) {
        if (level.hasChunkAt(pos)) {
            var state = level.getBlockState(pos);
            if (!state.isAir()) {
                return state.getBlock().getName();
            }
        }
        return Component.literal("?");
    }
}
