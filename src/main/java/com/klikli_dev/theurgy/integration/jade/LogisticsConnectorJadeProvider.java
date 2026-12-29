// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jade;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusInfoRow;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorStatus;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsNetworkStats;
import com.klikli_dev.theurgy.content.render.inworldhud.provider.MercuryFluxInfrastructureInWorldHUDProvider;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Jade rows for item/fluid connectors and connection nodes. Server data is computed on demand when a player looks at
 * the block and contains only primitive values.
 */
public class LogisticsConnectorJadeProvider implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {

    public static final LogisticsConnectorJadeProvider INSTANCE = new LogisticsConnectorJadeProvider();
    public static final Identifier ID = Theurgy.loc("logistics_connector");

    @Override
    public Identifier getUid() {
        return ID;
    }

    @Override
    public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
        BlockEntity blockEntity = accessor.getBlockEntity();
        if (blockEntity instanceof LogisticsMercuryFluxConnectorBlockEntity) {
            return;
        }
        if (blockEntity instanceof LogisticsItemConnectorBlockEntity connector) {
            appendConnectorData(tag, accessor, connector.currentTargetSide(), connector.defaultTargetSide(),
                    connector.targetPos(), connector.colour(), connector.filter().filter().item(),
                    LogisticsConnectorStatus.evaluate(connector), LogisticsConnectorKind.ITEM,
                    accessor.getBlockState());
        } else if (blockEntity instanceof LogisticsFluidConnectorBlockEntity connector) {
            appendConnectorData(tag, accessor, connector.currentTargetSide(), connector.defaultTargetSide(),
                    connector.targetPos(), connector.colour(), connector.filter().filter().item(),
                    LogisticsConnectorStatus.evaluate(connector), LogisticsConnectorKind.FLUID,
                    accessor.getBlockState());
        } else if (accessor.getBlockState().is(BlockRegistry.LOGISTICS_CONNECTION_NODE.get())) {
            tag.putString("kind", "connection_node");
            var stats = LogisticsNetworkStats.forNode(accessor.getLevel(), accessor.getPosition());
            tag.putInt("wires", stats.wires());
            tag.putInt("connectors", stats.connectors());
        }
    }

    private static void appendConnectorData(CompoundTag tag, BlockAccessor accessor,
                                            Direction currentSide, Direction defaultSide, BlockPos targetPos,
                                            @Nullable DyeColor colour, ItemStack filter,
                                            LogisticsConnectorStatus.ConnectorState status,
                                            LogisticsConnectorKind kind, BlockState state) {
        tag.putString("kind", "connector");
        tag.putString("resource", kind.name().toLowerCase());
        var direction = state.getValue(LogisticsConnectorDirection.PROPERTY);
        tag.putString("direction", direction.getSerializedName());
        tag.putInt("targetX", targetPos.getX());
        tag.putInt("targetY", targetPos.getY());
        tag.putInt("targetZ", targetPos.getZ());
        if (currentSide != defaultSide) {
            tag.putString("side", currentSide.getName());
        }
        tag.putString("colour", colour == null ? "" : colour.getName());
        tag.putString("filter", filter.isEmpty() ? "" : filter.getItem().getDescriptionId());
        tag.putBoolean("transferring", status.transferring());
        tag.putString("reason", status.stateTranslationKey(kind));
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag tag = accessor.getServerData();
        String kind = tag.getStringOr("kind", "");
        if (kind.isEmpty()) {
            return;
        }
        List<ApparatusInfoRow> rows = new ArrayList<>();
        if ("connection_node".equals(kind)) {
            rows.add(ApparatusInfoRow.colored(Component.translatable(
                    TheurgyConstants.I18n.Message.LOGISTICS_NODE_WIRES, tag.getIntOr("wires", 0)),
                    ApparatusInfoRow.NEUTRAL_COLOR));
            rows.add(ApparatusInfoRow.colored(Component.translatable(
                    TheurgyConstants.I18n.Message.LOGISTICS_NODE_CONNECTORS, tag.getIntOr("connectors", 0)),
                    ApparatusInfoRow.NEUTRAL_COLOR));
            ApparatusJadeRows.add(tooltip, rows);
            return;
        }

        boolean takesOut = LogisticsConnectorDirection.TAKES_OUT.getSerializedName().equals(tag.getStringOr("direction", ""));
        rows.add(ApparatusInfoRow.colored(Component.translatable(
                TheurgyConstants.I18n.Message.CONNECTOR_HUD_DIRECTION,
                Component.translatable(takesOut
                        ? TheurgyConstants.I18n.Message.CONNECTOR_HUD_TAKES_OUT
                        : TheurgyConstants.I18n.Message.CONNECTOR_HUD_PUTS_IN)),
                ApparatusInfoRow.NEUTRAL_COLOR));

        BlockPos target = new BlockPos(tag.getIntOr("targetX", 0), tag.getIntOr("targetY", 0), tag.getIntOr("targetZ", 0));
        rows.add(ApparatusInfoRow.colored(Component.translatable(
                TheurgyConstants.I18n.Message.CONNECTOR_HUD_TARGET,
                MercuryFluxInfrastructureInWorldHUDProvider.targetName(accessor.getLevel(), target),
                target.getX(), target.getY(), target.getZ()), ApparatusInfoRow.NEUTRAL_COLOR));

        String side = tag.getStringOr("side", "");
        if (!side.isEmpty()) {
            rows.add(ApparatusInfoRow.colored(Component.translatable(
                    TheurgyConstants.I18n.Message.CONNECTOR_HUD_SIDE,
                    Component.translatable("theurgy.side." + side)), ApparatusInfoRow.NEUTRAL_COLOR));
        }

        String filterId = tag.getStringOr("filter", "");
        rows.add(ApparatusInfoRow.colored(Component.translatable(
                TheurgyConstants.I18n.Message.CONNECTOR_HUD_FILTER,
                filterId.isEmpty()
                        ? Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_FILTER_NONE)
                        : Component.translatable(filterId)), ApparatusInfoRow.NEUTRAL_COLOR));

        boolean transferring = tag.getBooleanOr("transferring", false);
        String reason = tag.getStringOr("reason", TheurgyConstants.I18n.Message.CONNECTOR_STATUS_WAITING);
        rows.add(ApparatusInfoRow.colored(Component.translatable(reason).withStyle(
                transferring ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                transferring ? ApparatusInfoRow.VALID_COLOR : ApparatusInfoRow.WARNING_COLOR));

        String colourName = tag.getStringOr("colour", "");
        DyeColor colour = colourName.isEmpty() ? null : DyeColor.byName(colourName, null);
        rows.add(ApparatusInfoRow.colored(Component.translatable("theurgy.apparatus.hud.mercury_flux_colour",
                LogisticsColours.displayName(colour)), ApparatusInfoRow.HINT_COLOR));
        ApparatusJadeRows.add(tooltip, rows);
    }
}
