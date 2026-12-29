// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jade;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusInfoRow;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsColourSetter;
import com.klikli_dev.theurgy.content.render.inworldhud.provider.MercuryFluxInfrastructureInWorldHUDProvider;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Jade rows for the mercury flux emitter and connector: flux flow, buffer, target(s) and the idle reason.
 */
public class MercuryFluxInfrastructureJadeProvider implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {

    public static final MercuryFluxInfrastructureJadeProvider INSTANCE = new MercuryFluxInfrastructureJadeProvider();
    public static final Identifier ID = Theurgy.loc("mercury_flux_infrastructure");

    @Override
    public Identifier getUid() {
        return ID;
    }

    @Override
    public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
        BlockEntity blockEntity = accessor.getBlockEntity();
        if (blockEntity instanceof MercuryFluxTransporterBlockEntity emitter) {
            tag.putString("kind", "emitter");
            boolean hasColour = emitter instanceof LogisticsColourSetter;
            DyeColor colour = hasColour ? ((LogisticsColourSetter) emitter).colour() : null;
            fillCommon(tag, emitter.getFlowRatePerTick(), emitter.mercuryFluxHandler.getAmountAsInt(),
                    emitter.mercuryFluxHandler.getCapacityAsInt(), colour, hasColour);
            if (!emitter.getStatus().isActive()) {
                tag.putString("reason", emitter.getStatus().translationKey());
            }
            BlockPos target = emitter.getBeamTargetPos();
            if (target != null) {
                tag.putInt("targetX", target.getX());
                tag.putInt("targetY", target.getY());
                tag.putInt("targetZ", target.getZ());
                tag.putBoolean("hasTarget", true);
            }
            if (emitter instanceof MercuryFluxRelayBlockEntity relay && relay.getReceivingSenderPos() != null) {
                tag.putLong("receivingSender", relay.getReceivingSenderPos().asLong());
            }
        } else if (blockEntity instanceof LogisticsMercuryFluxConnectorBlockEntity connector) {
            tag.putString("kind", "connector");
            fillCommon(tag, connector.getFlowRatePerTick(), connector.leafNode().buffer().getAmountAsInt(),
                    connector.leafNode().buffer().getCapacityAsInt(), connector.colour(), true);
            tag.putInt("targets", connector.getCachedSinkCount());
            String reason = MercuryFluxInfrastructureInWorldHUDProvider.connectorIdleReasonKey(connector);
            if (reason != null) {
                tag.putString("reason", reason);
            }
        }
    }

    private static void fillCommon(CompoundTag tag, int flow, int amount, int capacity,
                                   @Nullable DyeColor colour, boolean hasColour) {
        tag.putInt("flow", flow);
        tag.putInt("amount", amount);
        tag.putInt("capacity", capacity);
        tag.putBoolean("hasColour", hasColour);
        if (hasColour) {
            tag.putString("colour", colour == null ? "" : colour.getName());
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag tag = accessor.getServerData();
        String kind = tag.getStringOr("kind", "");
        if (kind.isEmpty()) {
            return;
        }
        int amount = tag.getIntOr("amount", 0);
        int capacity = tag.getIntOr("capacity", 0);
        int flow = tag.getIntOr("flow", 0);
        String colourName = tag.getStringOr("colour", "");
        DyeColor colour = colourName.isEmpty() ? null : DyeColor.byName(colourName, null);
        List<ApparatusInfoRow> rows = new ArrayList<>();
        float fraction = capacity > 0 ? amount / (float) capacity : 0.0F;
        rows.add(ApparatusInfoRow.withBar(
                Component.translatable("theurgy.apparatus.hud.mercury_flux", amount, capacity),
                fraction, ApparatusInfoRow.FLUX_COLOR));
        rows.add(ApparatusInfoRow.colored(
                Component.translatable("theurgy.apparatus.hud.mercury_flux_flow", flow),
                ApparatusInfoRow.NEUTRAL_COLOR));
        if ("emitter".equals(kind)) {
            if (tag.getBooleanOr("hasTarget", false)) {
                BlockPos target = new BlockPos(tag.getIntOr("targetX", 0), tag.getIntOr("targetY", 0), tag.getIntOr("targetZ", 0));
                rows.add(ApparatusInfoRow.colored(
                        Component.translatable("theurgy.apparatus.hud.mercury_flux_emitter.target",
                                MercuryFluxInfrastructureInWorldHUDProvider.targetName(accessor.getLevel(), target),
                                target.getX(), target.getY(), target.getZ()),
                        ApparatusInfoRow.NEUTRAL_COLOR));
            } else {
                rows.add(ApparatusInfoRow.colored(
                        Component.translatable("theurgy.apparatus.hud.mercury_flux_emitter.no_target"),
                        ApparatusInfoRow.NEUTRAL_COLOR));
            }
            tag.getLong("receivingSender").map(BlockPos::of).ifPresent(sender ->
                    rows.add(ApparatusInfoRow.colored(
                            Component.translatable("theurgy.apparatus.hud.mercury_flux_relay.receiving",
                                    MercuryFluxInfrastructureInWorldHUDProvider.targetName(accessor.getLevel(), sender),
                                    sender.getX(), sender.getY(), sender.getZ()),
                            ApparatusInfoRow.NEUTRAL_COLOR)));
        } else {
            rows.add(ApparatusInfoRow.colored(
                    Component.translatable("theurgy.apparatus.hud.mercury_flux_connector.targets", tag.getIntOr("targets", 0)),
                    ApparatusInfoRow.NEUTRAL_COLOR));
        }
        String reason = tag.getStringOr("reason", "");
        if (!reason.isEmpty()) {
            rows.add(ApparatusInfoRow.colored(Component.translatable(reason).withStyle(ChatFormatting.YELLOW),
                    ApparatusInfoRow.NEUTRAL_COLOR));
        }
        if (tag.getBooleanOr("hasColour", false)) {
            rows.add(ApparatusInfoRow.colored(
                    Component.translatable("theurgy.apparatus.hud.mercury_flux_colour", LogisticsColours.displayName(colour)),
                    ApparatusInfoRow.HINT_COLOR));
        }
        ApparatusJadeRows.add(tooltip, rows);
    }
}
