// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.hud;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logisticscapabilityproxy.LogisticsCapabilityProxyBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlockEntity;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsColourSetter;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorSideCycler;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorStatus;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsNetworkStats;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crucible.CrucibleBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel.DigestionVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.divination.DivinationCradleBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationStillBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.relay.MotionRelayBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationPedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.PrincipleStorageBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.RegulatorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionEngine;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPool;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.storage.FluidStorageHelper;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Server-computed summary shown in the apparatus crosshair HUD.
 * <p>
 * A machine is a controller and its network: {@code hasController} is true for it. A {@code standalone} part works without a
 * machine: a pulley, a relay (gearbox or axle), or a pump. Its status lines are in {@link #part}. Any other block without a controller is
 * not connected to a machine, which the HUD says in so many words.
 *
 * @param title      the title line
 * @param hasController true if a machine controller stands in the network of the block
 * @param standalone true for a part that works without a machine, see the class documentation
 * @param valid      true if the machine is valid
 * @param progress   the crafting progress of the machine, or -1
 * @param blocker    the cause shown in the HUD, if any
 * @param contents   the fluids and items of the block
 * @param part       the status lines of a standalone part, empty otherwise
 */
public record ApparatusHudSnapshot(
        Component title,
        boolean hasController,
        boolean standalone,
        boolean valid,
        float progress,
        Optional<Component> blocker,
        BlockContents contents,
        PartStatus part
) {

    public static final ApparatusHudSnapshot EMPTY = new ApparatusHudSnapshot(
            Component.empty(), false, false, false, -1.0F, Optional.empty(), BlockContents.EMPTY, PartStatus.NONE
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ApparatusHudSnapshot> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, ApparatusHudSnapshot::title,
            ByteBufCodecs.BOOL, ApparatusHudSnapshot::hasController,
            ByteBufCodecs.BOOL, ApparatusHudSnapshot::standalone,
            ByteBufCodecs.BOOL, ApparatusHudSnapshot::valid,
            ByteBufCodecs.FLOAT, ApparatusHudSnapshot::progress,
            ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), ApparatusHudSnapshot::blocker,
            BlockContents.STREAM_CODEC, ApparatusHudSnapshot::contents,
            PartStatus.STREAM_CODEC, ApparatusHudSnapshot::part,
            ApparatusHudSnapshot::new
    );

    /**
     * The status lines of a standalone part: its power status or cause, the group it reaches, an extra line (the pulleys
     * of a gearbox), and any further detail rows (for logistics connectors). Each line is empty if it does not apply.
     *
     * @param status the power status, if the part is powered
     * @param group  the supply and demand of the group the part reaches, if an engine reaches it
     * @param extra  an extra line, if any
     * @param rows   further detail rows, in display order
     */
    public record PartStatus(Optional<Component> status, Optional<Component> group, Optional<Component> extra,
                             List<Row> rows) {

        public static final PartStatus NONE = new PartStatus(Optional.empty(), Optional.empty(), Optional.empty());

        public PartStatus(Optional<Component> status, Optional<Component> group, Optional<Component> extra) {
            this(status, group, extra, List.of());
        }

        public PartStatus {
            rows = List.copyOf(rows);
        }

        public record Row(Component text, int color) {
            public static final StreamCodec<RegistryFriendlyByteBuf, Row> STREAM_CODEC = StreamCodec.composite(
                    ComponentSerialization.STREAM_CODEC, Row::text,
                    ByteBufCodecs.INT, Row::color,
                    Row::new
            );
        }

        public static final StreamCodec<RegistryFriendlyByteBuf, PartStatus> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), PartStatus::status,
                ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), PartStatus::group,
                ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), PartStatus::extra,
                Row.STREAM_CODEC.apply(ByteBufCodecs.list()), PartStatus::rows,
                PartStatus::new
        );
    }

    /**
     * The display rows of a standalone part in the order they are shown, including the part's extra detail rows.
     */
    public List<PartStatus.Row> standaloneRows() {
        List<PartStatus.Row> rows = new ArrayList<>();
        PartStatus part = this.part();
        part.status().ifPresent(status -> rows.add(new PartStatus.Row(status, ApparatusInfoRow.NEUTRAL_COLOR)));
        this.blocker().ifPresent(blocker -> rows.add(new PartStatus.Row(blocker, ApparatusInfoRow.WARNING_COLOR)));
        part.group().ifPresent(group -> rows.add(new PartStatus.Row(group, ApparatusInfoRow.NEUTRAL_COLOR)));
        part.extra().ifPresent(extra -> rows.add(new PartStatus.Row(extra, ApparatusInfoRow.NEUTRAL_COLOR)));
        rows.addAll(part.rows());
        return rows;
    }

    public boolean isEmpty() {
        return this.title.getString().isEmpty();
    }

    public static ApparatusHudSnapshot gather(LevelReader level, BlockPos lookedAt) {
        if (BeltRules.isEndpoint(level, lookedAt) || level.getBlockState(lookedAt).getBlock() instanceof MotionRelayBlock) {
            return endpointSnapshot(level, lookedAt);
        }

        BlockState lookedAtState = level.getBlockState(lookedAt);
        BlockEntity lookedAtEntity = level.getBlockEntity(lookedAt);
        if (lookedAtEntity instanceof HandCrankBlockEntity crank) {
            return handCrankSnapshot(level, lookedAt, crank);
        }
        if (lookedAtEntity instanceof MercuryFluxTransporterBlockEntity
                || lookedAtEntity instanceof MercuryFluxReceiverBlockEntity
                || lookedAtEntity instanceof LogisticsMercuryFluxConnectorBlockEntity) {
            return mercuryFluxInfrastructureSnapshot(level, lookedAt, lookedAtEntity);
        }
        if (lookedAtState.getBlock() instanceof LogisticsConnectionNodeBlock) {
            return connectionNodeSnapshot(level, lookedAt);
        }
        if (lookedAtEntity instanceof LogisticsItemConnectorBlockEntity itemConnector) {
            return connectorSnapshot(level, lookedAt, LogisticsConnectorKind.ITEM,
                    itemConnector.currentTargetSide(), itemConnector.defaultTargetSide(), itemConnector.targetPos(),
                    itemConnector.colour(), itemConnector.filter().filter().item(),
                    LogisticsConnectorStatus.evaluate(itemConnector));
        }
        if (lookedAtEntity instanceof LogisticsFluidConnectorBlockEntity fluidConnector) {
            return connectorSnapshot(level, lookedAt, LogisticsConnectorKind.FLUID,
                    fluidConnector.currentTargetSide(), fluidConnector.defaultTargetSide(), fluidConnector.targetPos(),
                    fluidConnector.colour(), fluidConnector.filter().filter().item(),
                    LogisticsConnectorStatus.evaluate(fluidConnector));
        }
        if (lookedAtState.getBlock() instanceof HasWireEndPoint) {
            // Capability probe/proxy and any future wire endpoint without a dedicated snapshot.
            return wireEndpointSnapshot(level, lookedAt);
        }

        BlockPos pos = ApparatusNetwork.resolveNodePos(level, lookedAt);
        Component blockName = level.getBlockState(pos).getBlock().getName();
        BlockContents contents = gatherBlockContents(level, pos);
        ApparatusNetwork network = ApparatusNetwork.scan(level, pos);

        BlockPos bestPos = null;
        for (List<BlockPos> positions : network.getControllers().values()) {
            for (BlockPos candidate : positions) {
                if (bestPos == null || candidate.compareTo(bestPos) < 0) {
                    bestPos = candidate;
                }
            }
        }

        if (bestPos == null || !(level.getBlockEntity(bestPos) instanceof ApparatusControllerBlockEntity controller)) {
            if (level.getBlockEntity(pos) instanceof PumpBlockEntity pump) {
                return pumpSnapshot(level, pump, network, blockName, contents);
            }
            if (level.getBlockEntity(pos) instanceof MercuryFluxBatteryBlockEntity) {
                // A battery bank works standalone; the flux row already carries amount, capacity and block count.
                return new ApparatusHudSnapshot(blockName, false, true, false, -1.0F, Optional.empty(), contents, PartStatus.NONE);
            }
            Optional<Component> error = findLookedAtError(level, network, pos, null, false);
            PartStatus part = regulatorPartStatus(level, pos);
            if (part == PartStatus.NONE) {
                part = reformationPartStatus(level, pos);
            }
            if (part == PartStatus.NONE) {
                part = digestionPartStatus(level, pos);
            }
            return new ApparatusHudSnapshot(blockName, false, false, false, -1.0F, error, contents, part);
        }

        var status = controller.evaluate(network);
        Component title = Component.translatable("theurgy.apparatus.hud.title_with_block",
                controller.getMachineType().displayName(),
                blockName.copy().withStyle(ChatFormatting.GOLD));
        if (!status.valid()) {
            Optional<Component> error = findLookedAtError(level, network, pos, controller, false);
            if (error.isEmpty() && !status.problems().isEmpty()) {
                error = Optional.of(status.problems().getFirst());
            }
            PartStatus part = regulatorPartStatus(level, pos);
            if (part == PartStatus.NONE) {
                part = reformationPartStatus(level, pos);
            }
            if (part == PartStatus.NONE) {
                part = digestionPartStatus(level, pos);
            }
            return new ApparatusHudSnapshot(title, true, false, false, -1.0F, error, contents, part);
        }

        float progress = controller.getOverallCraftingProgress(network);
        Optional<Component> blocker = findLookedAtError(level, network, pos, controller, true);
        PartStatus part = blocker.isEmpty() ? idleEnginePartStatus(level, pos) : PartStatus.NONE;
        if (part == PartStatus.NONE && level.getBlockEntity(pos) instanceof BoilerBlockEntity boiler && boiler.isWaterBath()) {
            part = new PartStatus(Optional.of(Component.translatable("theurgy.apparatus.hud.boiler.water_bath")), Optional.empty(), Optional.empty());
        } else if (part == PartStatus.NONE && level.getBlockEntity(pos) instanceof PrincipleStorageBlockEntity<?> storage) {
            part = new PartStatus(Optional.of(storage.getHudLabel()), Optional.empty(), Optional.empty());
        } else if (part == PartStatus.NONE && level.getBlockEntity(pos) instanceof RegulatorBlockEntity<?> regulator) {
            part = new PartStatus(Optional.of(regulator.getHudLabel()), Optional.empty(), Optional.empty());
        } else if (part == PartStatus.NONE && level.getBlockEntity(pos) instanceof IncubationPedestalBlockEntity chamber) {
            IncubationPedestalBlockEntity master = chamber.getMasterChamber();
            if (master == null) {
                master = chamber;
            }
            var profile = master.getCachedProfile(network);
            if (profile != null) {
                int yieldUnits = master.getExpectedYieldUnits(profile, chamber);
                String yieldText = IncubationConstants.formatYieldPercent(yieldUnits);
                Component statusLine = profile.recipe() != null && level instanceof Level lvl
                        ? Component.translatable("theurgy.apparatus.incubation.diagnostic.target",
                                profile.recipe().value().getResultItem(lvl.registryAccess()).getHoverName(),
                                yieldText)
                        : Component.translatable("theurgy.apparatus.incubation.diagnostic.no_recipe_yield",
                                yieldText);
                Optional<Component> heatHint = master.isMoldOnCrudeHeat(profile, chamber)
                        ? Optional.of(Component.translatable("theurgy.apparatus.incubation.hint.hotter_heat"))
                        : Optional.empty();
                part = new PartStatus(Optional.of(statusLine), Optional.empty(), heatHint);
            }
        }
        if (part == PartStatus.NONE && level.getBlockEntity(pos) instanceof DivinationCradleBlockEntity cradle) {
            var cradleStatus = cradle.getStatus(network);
            if (!cradleStatus.blocker()) {
                part = new PartStatus(Optional.of(cradleStatus.message()), Optional.empty(), Optional.empty());
            }
        }
        if (part == PartStatus.NONE) {
            part = reformationPartStatus(level, pos);
        }
        if (part == PartStatus.NONE) {
            part = digestionPartStatus(level, pos);
        }
        if (part == PartStatus.NONE && controller instanceof ExcitationCoilBlockEntity catalysation) {
            part = new PartStatus(Optional.of(catalysation.hudStatus(network)), Optional.empty(), Optional.empty());
        }
        if (part == PartStatus.NONE && controller instanceof CrucibleBlockEntity) {
            if (level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible) {
                List<PartStatus.Row> rows = new ArrayList<>();
                for (Component row : crucible.hudInfoRows(network)) {
                    rows.add(new PartStatus.Row(row, ApparatusInfoRow.NEUTRAL_COLOR));
                }
                part = new PartStatus(crucible.hudStatus(), Optional.empty(), Optional.empty(), rows);
            }
        }
        return new ApparatusHudSnapshot(title, true, false, true, progress, blocker, contents, part);
    }

    private static ApparatusHudSnapshot handCrankSnapshot(LevelReader level, BlockPos pos, HandCrankBlockEntity crank) {
        Component blockName = level.getBlockState(pos).getBlock().getName();
        Optional<Component> blocker = Optional.empty();
        Optional<Component> status = Optional.empty();
        if (crank.getWindTicks() <= 0) {
            blocker = Optional.of(Component.translatable("theurgy.apparatus.hud.hand_crank.unwound"));
        } else {
            String key = crank.isUnwinding()
                    ? "theurgy.apparatus.hud.hand_crank.driving"
                    : "theurgy.apparatus.hud.hand_crank.idle";
            status = Optional.of(Component.translatable(key, crank.getRemainingSeconds(), HandCrankBlockEntity.MAX_WIND_TICKS / 20));
        }
        return new ApparatusHudSnapshot(blockName, false, true, false, crank.getWindFraction(), blocker, BlockContents.EMPTY,
                new PartStatus(status, Optional.empty(), Optional.empty()));
    }

    private static ApparatusHudSnapshot mercuryFluxInfrastructureSnapshot(LevelReader level, BlockPos pos, BlockEntity be) {
        Component blockName = level.getBlockState(pos).getBlock().getName();
        BlockContents contents = gatherBlockContents(level, pos);
        Optional<Component> blocker = Optional.empty();
        Optional<Component> status;
        Optional<Component> group;
        Optional<Component> extra;
        List<PartStatus.Row> rows = new ArrayList<>();
        if (be instanceof MercuryFluxTransporterBlockEntity emitter) {
            status = Optional.of(Component.translatable("theurgy.apparatus.hud.mercury_flux_flow", emitter.getFlowRatePerTick()));
            if (!emitter.getStatus().isActive()) {
                blocker = Optional.of(emitter.getStatus().displayName());
            }
            BlockPos target = emitter.getBeamTargetPos();
            if (target == null) {
                group = Optional.of(Component.translatable("theurgy.apparatus.hud.mercury_flux_transmitter.no_target"));
            } else {
                group = Optional.of(Component.translatable("theurgy.apparatus.hud.mercury_flux_transmitter.target",
                        targetName(level, target), target.getX(), target.getY(), target.getZ()));
            }
            extra = emitter instanceof LogisticsColourSetter colourSetter
                    ? Optional.of(Component.translatable("theurgy.apparatus.hud.mercury_flux_colour",
                    LogisticsColours.displayName(colourSetter.colour())))
                    : Optional.empty();
            if (emitter instanceof MercuryFluxRelayBlockEntity relay && relay.getReceivingSenderPos() != null) {
                BlockPos sender = relay.getReceivingSenderPos();
                rows.add(new PartStatus.Row(Component.translatable("theurgy.apparatus.hud.mercury_flux_relay.receiving",
                        targetName(level, sender), sender.getX(), sender.getY(), sender.getZ()), ApparatusInfoRow.NEUTRAL_COLOR));
            }
        } else if (be instanceof MercuryFluxReceiverBlockEntity receiver) {
            status = Optional.of(Component.translatable("theurgy.apparatus.hud.mercury_flux_flow", receiver.getFlowRatePerTick()));
            if (!receiver.getStatus().isActive()) {
                blocker = Optional.of(receiver.getStatus().displayName());
            }
            if (receiver.isConnected()) {
                BlockPos machine = receiver.attachedPos();
                group = Optional.of(Component.translatable("theurgy.apparatus.hud.mercury_flux_receiver.connected",
                        targetName(level, machine), machine.getX(), machine.getY(), machine.getZ()));
            } else {
                group = Optional.of(Component.translatable("theurgy.apparatus.hud.mercury_flux_receiver.not_connected"));
            }
            extra = Optional.empty();
            if (receiver.getReceivingSenderPos() != null) {
                BlockPos sender = receiver.getReceivingSenderPos();
                rows.add(new PartStatus.Row(Component.translatable("theurgy.apparatus.hud.mercury_flux_receiver.receiving",
                        targetName(level, sender), sender.getX(), sender.getY(), sender.getZ()), ApparatusInfoRow.NEUTRAL_COLOR));
            }
        } else {
            LogisticsMercuryFluxConnectorBlockEntity connector = (LogisticsMercuryFluxConnectorBlockEntity) be;
            status = Optional.of(Component.translatable("theurgy.apparatus.hud.mercury_flux_flow", connector.getFlowRatePerTick()));
            String idleReason = connectorIdleReasonKey(connector);
            if (idleReason != null) {
                blocker = Optional.of(Component.translatable(idleReason));
            }
            group = Optional.of(Component.translatable("theurgy.apparatus.hud.mercury_flux_connector.targets", connector.getCachedSinkCount()));
            extra = Optional.of(Component.translatable("theurgy.apparatus.hud.mercury_flux_colour",
                    LogisticsColours.displayName(connector.colour())));
        }
        return new ApparatusHudSnapshot(blockName, false, true, false, -1.0F, blocker, contents,
                new PartStatus(status, group, extra, rows));
    }

    public static @Nullable String connectorIdleReasonKey(LogisticsMercuryFluxConnectorBlockEntity connector) {
        if (connector.leafNode().legacyDisabled()) {
            return "theurgy.apparatus.mercury_flux_connector.status.legacy_disabled";
        }
        if (!connector.isEnabled()) {
            return "theurgy.apparatus.mercury_flux_connector.status.disabled";
        }
        if (connector.leafNode().buffer().getAmountAsInt() <= 0) {
            return "theurgy.apparatus.mercury_flux_connector.status.no_flux";
        }
        if (connector.getCachedSinkCount() <= 0) {
            return "theurgy.apparatus.mercury_flux_connector.status.no_targets";
        }
        if (connector.getFlowRatePerTick() <= 0) {
            return "theurgy.apparatus.mercury_flux_connector.status.targets_full";
        }
        return null;
    }

    private static ApparatusHudSnapshot connectionNodeSnapshot(LevelReader level, BlockPos pos) {
        Component blockName = level.getBlockState(pos).getBlock().getName();
        LogisticsNetworkStats stats = level instanceof Level concrete ? LogisticsNetworkStats.forNode(concrete, pos)
                : LogisticsNetworkStats.EMPTY;
        PartStatus part = new PartStatus(
                Optional.of(Component.translatable(TheurgyConstants.I18n.Message.LOGISTICS_NODE_WIRES, stats.wires())),
                Optional.of(Component.translatable(TheurgyConstants.I18n.Message.LOGISTICS_NODE_CONNECTORS, stats.connectors())),
                Optional.empty()
        );
        return new ApparatusHudSnapshot(blockName, false, true, false, -1.0F, Optional.empty(),
                BlockContents.EMPTY, part);
    }

    private static ApparatusHudSnapshot connectorSnapshot(LevelReader level, BlockPos pos, LogisticsConnectorKind kind,
                                                          Direction currentSide, Direction defaultSide, BlockPos targetPos,
                                                          @Nullable DyeColor colour, ItemStack filter,
                                                          LogisticsConnectorStatus.ConnectorState status) {
        Component blockName = level.getBlockState(pos).getBlock().getName();
        BlockContents contents = gatherBlockContents(level, pos);
        List<PartStatus.Row> rows = new ArrayList<>();
        var direction = level.getBlockState(pos).getValue(LogisticsConnectorDirection.PROPERTY);
        rows.add(new PartStatus.Row(Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_DIRECTION,
                direction == LogisticsConnectorDirection.TAKES_OUT
                        ? Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_TAKES_OUT)
                        : Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_PUTS_IN)),
                ApparatusInfoRow.NEUTRAL_COLOR));
        rows.add(new PartStatus.Row(Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_TARGET,
                targetName(level, targetPos), targetPos.getX(), targetPos.getY(), targetPos.getZ()),
                ApparatusInfoRow.NEUTRAL_COLOR));
        if (currentSide != defaultSide) {
            rows.add(new PartStatus.Row(Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_SIDE,
                    LogisticsConnectorSideCycler.sideName(currentSide)), ApparatusInfoRow.NEUTRAL_COLOR));
        }
        rows.add(new PartStatus.Row(Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_FILTER,
                filter.isEmpty()
                        ? Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_HUD_FILTER_NONE)
                        : filter.getHoverName()), ApparatusInfoRow.NEUTRAL_COLOR));
        rows.add(new PartStatus.Row(status.stateLine(kind),
                status.transferring() ? ApparatusInfoRow.VALID_COLOR : ApparatusInfoRow.WARNING_COLOR));
        rows.add(new PartStatus.Row(Component.translatable("theurgy.apparatus.hud.mercury_flux_colour",
                LogisticsColours.displayName(colour)), ApparatusInfoRow.HINT_COLOR));
        return new ApparatusHudSnapshot(blockName, false, true, false, -1.0F, Optional.empty(), contents,
                new PartStatus(Optional.empty(), Optional.empty(), Optional.empty(), rows));
    }

    private static ApparatusHudSnapshot wireEndpointSnapshot(LevelReader level, BlockPos pos) {
        Component blockName = level.getBlockState(pos).getBlock().getName();
        BlockContents contents = gatherBlockContents(level, pos);
        return new ApparatusHudSnapshot(blockName, false, true, false, -1.0F, Optional.empty(),
                contents, PartStatus.NONE);
    }

    private static Component targetName(LevelReader level, BlockPos pos) {
        if (level instanceof Level concrete && concrete.hasChunkAt(pos)) {
            var state = concrete.getBlockState(pos);
            if (!state.isAir()) {
                return state.getBlock().getName();
            }
        }
        return Component.literal("?");
    }

    private static PartStatus reformationPartStatus(LevelReader level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof CrystallizerBlockEntity) {
            ReformationStillBlockEntity master = ReformationStillBlockEntity.findReformationMaster(level, pos);
            if (master != null) {
                return new PartStatus(Optional.of(ReformationStillBlockEntity.targetLabel(master.getTargetAspect())),
                        Optional.empty(), Optional.empty());
            }
        } else if (level.getBlockEntity(pos) instanceof ReformationStillBlockEntity still) {
            ReformationStillBlockEntity master = still.getMasterStill();
            if (master == null) {
                master = still;
            }
            return new PartStatus(Optional.of(ReformationStillBlockEntity.targetLabel(master.getTargetAspect())),
                    Optional.empty(), Optional.empty());
        }
        return PartStatus.NONE;
    }

    /**
     * The digestion vessel HUD always names the current target salt, or that none is set, regardless of whether the
     * multiblock is complete, valid, blocked or working.
     */
    private static PartStatus digestionPartStatus(LevelReader level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof DigestionVesselBlockEntity vessel) {
            DigestionVesselBlockEntity master = vessel.getMasterVessel();
            SaltDomain target = (master != null ? master : vessel).getTargetDomain();
            Component status = target == null
                    ? Component.translatable("theurgy.apparatus.digestion.status.none")
                    : Component.translatable("theurgy.apparatus.digestion.status.target",
                            Component.translatable(target.translationKey()));
            return new PartStatus(Optional.of(status), Optional.empty(), Optional.empty());
        }
        return PartStatus.NONE;
    }

    private static PartStatus idleEnginePartStatus(LevelReader level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        boolean idle = false;
        if (be instanceof SteamEngineBlockEntity steam) {
            idle = !steam.isSwitchedOff() && steam.isApparatusActive() && steam.getLoad() == 0;
        } else if (be instanceof MercurialEngineBlockEntity mercurial) {
            idle = mercurial.getPedestal() != null && !mercurial.isSwitchedOff() && mercurial.isApparatusActive() && mercurial.getLoad() == 0;
        }
        return idle
                ? new PartStatus(Optional.of(Component.translatable("theurgy.apparatus.hud.part.idle")), Optional.empty(), Optional.empty())
                : PartStatus.NONE;
    }

    /**
     * A pump works without a machine: its status and its own cause. Its network may hold a tank, which shows in the contents.
     */
    private static ApparatusHudSnapshot pumpSnapshot(LevelReader level, PumpBlockEntity pump, ApparatusNetwork network,
                                                     Component blockName, BlockContents contents) {
        MotionContext context = new MotionContext(level, network);
        PumpBlockEntity.Status status = pump.getStatus(context);
        Optional<Component> blocker = status == PumpBlockEntity.Status.NO_SOURCE
                ? Optional.of(Component.translatable("theurgy.apparatus.hud.error.pump.no_source"))
                : Optional.empty();
        Optional<Component> statusLine = status == PumpBlockEntity.Status.NO_SOURCE
                ? Optional.empty()
                : Optional.of(Component.translatable("theurgy.apparatus.hud.pump." + status.name().toLowerCase(Locale.ROOT)));
        return new ApparatusHudSnapshot(blockName, false, true, false, -1.0F, blocker, contents,
                new PartStatus(statusLine, Optional.empty(), Optional.empty()));
    }

    /**
     * The HUD of a pulley or relay: its own name, and the cause if its belts give it no motion. A relay's cause is that of
     * its relay.
     */
    private static PartStatus regulatorPartStatus(LevelReader level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof RegulatorBlockEntity<?> regulator) {
            return new PartStatus(Optional.of(regulator.getHudLabel()), Optional.empty(), Optional.empty());
        }
        return PartStatus.NONE;
    }

    private static ApparatusHudSnapshot endpointSnapshot(LevelReader level, BlockPos pos) {
        Component blockName = level.getBlockState(pos).getBlock().getName();
        BlockContents contents = gatherBlockContents(level, pos);
        String cause = PulleyDiagnostics.causeKey(level, pos);
        Optional<Component> blocker = cause == null
                ? Optional.empty()
                : Optional.of(Component.translatable("theurgy.apparatus.hud.part." + cause));
        Optional<Component> status = cause == null
                ? Optional.of(Component.translatable(PulleyDiagnostics.statusKey(level, pos)))
                : Optional.empty();
        Optional<Component> group = Optional.ofNullable(PulleyDiagnostics.groupLine(level, pos));
        Optional<Component> extra = Optional.ofNullable(PulleyDiagnostics.pulleyCountLine(level, pos));
        return new ApparatusHudSnapshot(blockName, false, true, false, -1.0F, blocker, contents,
                new PartStatus(status, group, extra));
    }

    private static Optional<Component> findLookedAtError(
            LevelReader level,
            ApparatusNetwork network,
            BlockPos pos,
            @Nullable ApparatusControllerBlockEntity controller,
            boolean valid
    ) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof MercurialEnginePedestalBlock
                && (!level.hasChunkAt(pos.above())
                || !(level.getBlockState(pos.above()).getBlock() instanceof MercurialEngineBlock))) {
            return Optional.of(Component.translatable("theurgy.apparatus.hud.error.mercurial_engine_pedestal.no_engine"));
        }
        if (state.getBlock() instanceof ApparatusBlock apparatus
                && apparatus.requiresPipeConnection()
                && !ApparatusNetwork.hasDirectPipe(level, pos)) {
            return Optional.of(Component.translatable("theurgy.apparatus.hud.error.needs_pipe"));
        }

        if (controller != null) {
            for (ApparatusMachineType.AdjacencyRule rule : controller.getMachineType().adjacencyRules()) {
                if (network.getPartsWithRole(rule.source()).contains(pos)) {
                    Direction worldDirection = rule.worldDirection(state);
                    if (!network.getPartsWithRole(rule.target()).contains(pos.relative(worldDirection))) {
                        return Optional.of(Component.translatable("theurgy.apparatus.hud.error.adjacency",
                                rule.target().displayName(), worldDirection.getSerializedName()));
                    }
                }
            }
        }

        BlockEntity be = level.getBlockEntity(pos);
        MotionContext context = new MotionContext(level, network);
        MotionPool.Result lastMotion = controller != null
                ? controller.getLastMotion()
                : ApparatusDiagnostics.findStandaloneMotion(level, network);

        if (be instanceof BellowsBlockEntity bellows) {
            var bellowsStatus = bellows.getStatus();
            if (bellowsStatus == BellowsBlockEntity.Status.NO_HEATER) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.bellows.no_heater"));
            }
            if (bellowsStatus == BellowsBlockEntity.Status.NO_MOTION) {
                return motionCause(level, be.getBlockPos())
                        .or(() -> Optional.of(Component.translatable("theurgy.apparatus.hud.error.bellows.no_motion")));
            }
        } else if (be instanceof PumpBlockEntity pump) {
            if (pump.getStatus(context) == PumpBlockEntity.Status.NO_SOURCE) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.pump.no_source"));
            }
        } else if (be instanceof BoilerBlockEntity boiler) {
            var boilerStatus = boiler.getStatus(context);
            if (boilerStatus == BoilerBlockEntity.Status.NO_HEATER) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.boiler.no_heater"));
            }
            if (boilerStatus == BoilerBlockEntity.Status.NO_WATER) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.boiler.no_water"));
            }
            if (boilerStatus == BoilerBlockEntity.Status.NO_HEAT) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.boiler.no_heat"));
            }
        } else if (be instanceof SteamEngineBlockEntity steamEngine) {
            return engineStateError(steamEngine.isSwitchedOff(), steamEngine.isApparatusActive(), steamEngine.getLoad(),
                    "theurgy.apparatus.hud.error.steam_engine.no_steam");
        } else if (be instanceof MercurialEngineBlockEntity mercurialEngine) {
            if (mercurialEngine.getPedestal() == null) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.mercurial_engine.no_pedestal"));
            }
            return engineStateError(mercurialEngine.isSwitchedOff(), mercurialEngine.isApparatusActive(), mercurialEngine.getLoad(),
                    "theurgy.apparatus.hud.error.mercurial_engine.no_flux");
        } else if (be instanceof GrinderBlockEntity grinder) {
            if (controller == null) {
                // No machine: ApparatusHud's generic not_connected row says it, so no blocker here.
                // Return early so this does not fall through to the motion cause below.
                return Optional.empty();
            }
            ItemStack incompatible = grinder.getIncompatibleItem();
            if (!incompatible.isEmpty()) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.grinder.incompatible_item",
                        incompatible.getHoverName(), controller.getMachineType().displayName()));
            }
            if (grinder.hasWork()) {
                Optional<Component> cause = motionCause(level, be.getBlockPos());
                if (cause.isPresent()) {
                    return cause;
                }
            }
        } else if (be instanceof CentrifugeMotorBlockEntity motor) {
            if (motor.isStackComplete() && motor.isDemandingMotion(network)) {
                Optional<Component> cause = motionCause(level, be.getBlockPos());
                if (cause.isPresent()) {
                    return cause;
                }
            }
        }

        if (controller != null && valid) {
            return controller.getHudBlocker(network, pos);
        }
        return Optional.empty();
    }

    /**
     * The state of an engine that is a machine: switched off by redstone, without fuel, running without load, or fine.
     */
    private static Optional<Component> engineStateError(boolean switchedOff, boolean running, int load, String noFuelKey) {
        if (switchedOff) {
            return Optional.of(Component.translatable("theurgy.apparatus.hud.error.engine.switched_off"));
        }
        if (!running) {
            return Optional.of(Component.translatable(noFuelKey));
        }
        return Optional.empty();
    }

    /**
     * The cause of a machine without motion: no pulley on it, or a pulley without a drive belt. Empty if the pulley and
     * its belt are there, so the caller reports the generic lack of motion.
     */
    private static Optional<Component> motionCause(LevelReader level, BlockPos host) {
        String cause = MotionDiagnostics.causeKey(level, host);
        return cause == null ? Optional.empty() : Optional.of(Component.translatable("theurgy.apparatus.hud.error.motion." + cause));
    }

    private static BlockContents gatherBlockContents(LevelReader levelReader, BlockPos pos) {
        if (!(levelReader instanceof Level level)) {
            return BlockContents.EMPTY;
        }

        BlockState state = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);

        List<ItemStack> items = new ArrayList<>();
        if (be instanceof GrinderBlockEntity grinder) {
            addMergedItem(items, ItemUtil.getStack(grinder.input, 0));
            addMergedItem(items, grinder.getGround());
        } else if (be instanceof CrucibleBlockEntity crucible) {
            for (int i = 0; i < crucible.input.size(); i++) {
                addMergedItem(items, ItemUtil.getStack(crucible.input, i));
            }
            addMergedItem(items, ItemUtil.getStack(crucible.groundInput, 0));
            addMergedItem(items, ItemUtil.getStack(crucible.output, 0));
        } else if (be instanceof CalcinationKilnBlockEntity kiln) {
            var cap = kiln.getItemCapability();
            if (cap != null) {
                for (int i = 0; i < cap.size(); i++) {
                    addMergedItem(items, ItemUtil.getStack(cap, i));
                }
            } else {
                addMergedItem(items, ItemUtil.getStack(kiln.input, 0));
            }
        } else if (be instanceof PrincipleStorageBlockEntity<?> principleStorage) {
            addMergedItem(items, principleStorage.getStoredStack());
        } else {
            var itemHandler = getBlockCapabilityForHud(level, pos, state, be, CapabilityRegistry.ITEM_HANDLER);
            if (itemHandler != null) {
                for (int i = 0; i < itemHandler.size(); i++) {
                    addMergedItem(items, ItemUtil.getStack(itemHandler, i));
                }
            }
        }

        List<FluidEntry> fluids = new ArrayList<>();
        if (be instanceof BoilerBlockEntity boiler && boiler.isWaterBath()) {
            ApparatusNetwork network = ApparatusNetwork.scan(level, pos);
            MotionContext context = new MotionContext(level, network);
            int waterAmount = 0;
            int waterCapacity = 0;
            for (TankBlockEntity tank : context.tanks()) {
                FluidStack fluid = tank.tank.getFluid();
                if (fluid.isEmpty() || fluid.is(Tags.Fluids.WATER)) {
                    waterAmount += fluid.getAmount();
                    waterCapacity += tank.tank.getCapacity();
                }
            }
            if (waterCapacity > 0) {
                fluids.add(new FluidEntry(
                        waterAmount > 0 ? new FluidStack(Fluids.WATER, waterAmount) : FluidStack.EMPTY,
                        waterCapacity,
                        Optional.of(Fluids.WATER.getFluidType().getDescription())
                ));
            }
        } else {
            var fluidHandler = getBlockCapabilityForHud(level, pos, state, be, CapabilityRegistry.FLUID_HANDLER);
            if (fluidHandler != null) {
                int tanks = FluidStorageHelper.getTanks(fluidHandler);
                for (int i = 0; i < tanks; i++) {
                    FluidStack fluid = FluidStorageHelper.getFluidInTank(fluidHandler, i);
                    int capacity = FluidStorageHelper.getTankCapacity(fluidHandler, i);
                    Optional<Component> emptyLabel = Optional.empty();
                    if (be instanceof BoilerBlockEntity) {
                        if (i == BoilerBlockEntity.STEAM_SLOT) {
                            emptyLabel = Optional.of(FluidRegistry.STEAM.get().getFluidType().getDescription());
                        } else if (i == BoilerBlockEntity.WATER_SLOT) {
                            emptyLabel = Optional.of(Fluids.WATER.getFluidType().getDescription());
                        }
                    }
                    fluids.add(new FluidEntry(fluid.isEmpty() ? FluidStack.EMPTY : fluid.copy(), capacity, emptyLabel));
                }
            }
        }

        Optional<FluxEntry> mercuryFlux = Optional.empty();
        var fluxHandler = getBlockCapabilityForHud(level, pos, state, be, CapabilityRegistry.MERCURY_FLUX_HANDLER);
        if (fluxHandler != null && fluxHandler.getCapacityAsInt() > 0) {
            int blocks = be instanceof MercuryFluxBatteryBlockEntity battery
                    ? battery.getBankBlockCount()
                    : 0;
            mercuryFlux = Optional.of(new FluxEntry(fluxHandler.getAmountAsInt(), fluxHandler.getCapacityAsInt(), blocks));
        }

        return new BlockContents(items, fluids, mercuryFlux);
    }

    private static <T> @Nullable T getBlockCapabilityForHud(Level level, BlockPos pos, BlockState state,
                                                            @Nullable BlockEntity be,
                                                            BlockCapability<T, @Nullable Direction> capability) {
        if (be instanceof LogisticsCapabilityProxyBlockEntity proxy) {
            return proxy.peekProbeCapability(capability);
        }
        return level.getCapability(capability, pos, state, be, null);
    }

    private static void addMergedItem(List<ItemStack> items, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            ItemStack existing = items.get(i);
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                existing.grow(stack.getCount());
                return;
            }
        }
        items.add(stack.copy());
    }

    public record FluidEntry(FluidStack fluid, int capacity, Optional<Component> emptyLabel) {
        public static final StreamCodec<RegistryFriendlyByteBuf, FluidEntry> STREAM_CODEC = StreamCodec.composite(
                FluidStack.OPTIONAL_STREAM_CODEC, FluidEntry::fluid,
                ByteBufCodecs.VAR_INT, FluidEntry::capacity,
                ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), FluidEntry::emptyLabel,
                FluidEntry::new
        );
    }

    /**
     * @param blocks bank block count for a mercury flux battery bank, or 0 for other mercury flux handlers
     */
    public record FluxEntry(int amount, int capacity, int blocks) {
        public static final StreamCodec<RegistryFriendlyByteBuf, FluxEntry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, FluxEntry::amount,
                ByteBufCodecs.VAR_INT, FluxEntry::capacity,
                ByteBufCodecs.VAR_INT, FluxEntry::blocks,
                FluxEntry::new
        );
    }

    public record BlockContents(List<ItemStack> items, List<FluidEntry> fluids, Optional<FluxEntry> mercuryFlux) {
        public static final BlockContents EMPTY = new BlockContents(List.of(), List.of(), Optional.empty());

        public static final StreamCodec<RegistryFriendlyByteBuf, BlockContents> STREAM_CODEC = StreamCodec.composite(
                ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()), BlockContents::items,
                FluidEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), BlockContents::fluids,
                ByteBufCodecs.optional(FluxEntry.STREAM_CODEC), BlockContents::mercuryFlux,
                BlockContents::new
        );
    }
}
