// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPart;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Status lines of the motion system for the apparatus diagnostics: supply and demand of the last tick, starved engines,
 * and the state of each boiler.
 */
public final class MotionDiagnostics {

    private MotionDiagnostics() {
    }

    /**
     * @param last the result of the last tick of the master, or null if the pool did not run yet
     * @return the status lines, empty if the network has no motion parts
     */
    public static List<Component> describe(LevelReader level, ApparatusNetwork network, @Nullable MotionPool.Result last) {
        List<Component> lines = new ArrayList<>();
        List<MotionEngine> engines = MotionPool.engines(level, network);
        List<MotionConsumer> consumers = MotionPool.consumers(level, network);
        List<BoilerBlockEntity> boilers = new MotionContext(level, network).boilers();
        MotionContext context = new MotionContext(level, network);
        if (engines.isEmpty() && consumers.isEmpty() && boilers.isEmpty() && context.pumps().isEmpty()) {
            return lines;
        }

        List<Component> engineLines = new ArrayList<>();
        for (MotionEngine engine : engines) {
            if (!(engine instanceof ApparatusPart part)) {
                continue;
            }
            String key = engineStateKey(engine, part, context);
            if (key != null) {
                ChatFormatting color = key.equals("theurgy.apparatus.motion.engine.no_load")
                        ? ChatFormatting.GRAY
                        : ChatFormatting.YELLOW;
                engineLines.add(Component.translatable(key, pos(((BlockEntity) part).getBlockPos())).withStyle(color));
            }
        }

        if (last != null) {
            if (!last.isIdle()) {
                lines.add(Component.translatable("theurgy.apparatus.motion.summary",
                        format(last.supply()), format(last.demand()), Math.round(last.ratio() * 100)).withStyle(ChatFormatting.AQUA));
            } else if (engineLines.isEmpty()) {
                lines.add(Component.translatable("theurgy.apparatus.motion.idle").withStyle(ChatFormatting.GRAY));
            }
        }

        lines.addAll(engineLines);

        for (MotionEngine engine : engines) {
            if (!(engine instanceof ApparatusPart part)) {
                continue;
            }
            BlockPos enginePos = ((BlockEntity) part).getBlockPos();
            MotionPool.Result group = MotionGroups.lastResultFor(level, List.of(enginePos));
            if (group != null && !group.isIdle()) {
                lines.add(Component.translatable("theurgy.apparatus.motion.engine_group", pos(enginePos),
                        format(group.supply()), format(group.demand()), Math.round(group.ratio() * 100)).withStyle(ChatFormatting.AQUA));
            }
        }

        for (BoilerBlockEntity boiler : boilers) {
            var status = boiler.getStatus(context);
            ChatFormatting color = switch (status) {
                case RUNNING -> ChatFormatting.GREEN;
                case NO_HEATER, NO_WATER, NO_HEAT -> ChatFormatting.YELLOW;
                default -> ChatFormatting.GRAY;
            };
            lines.add(Component.translatable("theurgy.apparatus.motion.boiler." + status.name().toLowerCase(Locale.ROOT),
                    pos(boiler.getBlockPos())).withStyle(color));
        }
        for (PumpBlockEntity pump : context.pumps()) {
            var status = pump.getStatus(context);
            ChatFormatting color = switch (status) {
                case RUNNING -> ChatFormatting.GREEN;
                case NO_SOURCE -> ChatFormatting.YELLOW;
                default -> ChatFormatting.GRAY;
            };
            lines.add(Component.translatable("theurgy.apparatus.motion.pump." + status.name().toLowerCase(Locale.ROOT),
                    pos(pump.getBlockPos())).withStyle(color));
        }
        for (BellowsBlockEntity bellows : context.bellows()) {
            var status = bellows.getStatus();
            if (status == BellowsBlockEntity.Status.NO_MOTION) {
                lines.add(Component.translatable("theurgy.apparatus.motion.bellows.no_motion",
                        pos(bellows.getBlockPos())).withStyle(ChatFormatting.YELLOW));
            } else if (status == BellowsBlockEntity.Status.NO_HEATER) {
                lines.add(Component.translatable("theurgy.apparatus.motion.bellows.no_heater",
                        pos(bellows.getBlockPos())).withStyle(ChatFormatting.YELLOW));
            }
        }
        for (CentrifugeMotorBlockEntity motor : context.centrifugeMotors()) {
            if (motor.getStatus() == CentrifugeMotorBlockEntity.Status.NO_MOTION) {
                lines.add(Component.translatable("theurgy.apparatus.motion.centrifuge_motor.no_motion",
                        pos(motor.getBlockPos())).withStyle(ChatFormatting.YELLOW));
            }
        }

        // The cause of a consumer without motion. Starved engines are listed above, so "no fuel" is not repeated here.
        // Pumps are passive without a belt, so they are not listed here.
        for (MotionConsumer consumer : consumers) {
            if (!(consumer instanceof BlockEntity consumerEntity) || consumer instanceof PumpBlockEntity) {
                continue;
            }
            BlockPos host = consumerEntity.getBlockPos();
            String cause = causeKey(level, host);
            if (cause != null && !cause.equals(NO_FUEL)) {
                lines.add(Component.translatable("theurgy.apparatus.motion." + cause, pos(host)).withStyle(ChatFormatting.YELLOW));
            }
        }
        return lines;
    }

    /**
     * The cause of a motion consumer that does not get motion, in the order a player fixes it: a pulley on the host, a
     * drive belt on the pulley, a belt that reaches an engine, and fuel for that engine.
     * <p>
     * The host is the consumer's motion machine. For consumers the attached block of its pulley is the consumer itself,
     * so {@link BeltRules#pulleyOf} finds the pulley. Engines reached through a pulley on the mercurial engine pedestal
     * are resolved through {@link BeltRules#machineOf} in {@link MotionGroups}, not here.
     *
     * @return one of {@code no_pulley}, {@code no_belt}, {@code no_engine}, {@code no_fuel}, or null if the consumer is powered
     * (or was not part of a group yet)
     */
    public static @Nullable String causeKey(LevelReader level, BlockPos host) {
        if (MotionGroups.isConnected(level, host)) {
            MotionPool.Result result = MotionGroups.lastResultFor(level, List.of(host));
            if (result != null) {
                if (result.ratio() > 0 && MotionGroups.isRunning(level, host)) {
                    return null;
                }
                BlockPos pulley = BeltRules.pulleyOf(level, host);
                if (pulley != null && BeltRules.beltCount(level, pulley) == 0) {
                    return NO_BELT;
                }
                if (MotionGroups.isSwitchedOff(level, host)) {
                    return SWITCHED_OFF;
                }
                if (hasDirectUnwoundCrank(level, host)) {
                    return HAND_CRANK_UNWOUND;
                }
                return NO_FUEL;
            }
        }
        BlockPos pulley = BeltRules.pulleyOf(level, host);
        if (pulley == null) {
            return NO_PULLEY;
        }
        if (BeltRules.beltCount(level, pulley) == 0) {
            return NO_BELT;
        }
        if (!MotionGroups.isConnected(level, host)) {
            return NO_ENGINE;
        }
        if (MotionGroups.isSwitchedOff(level, host)) {
            return SWITCHED_OFF;
        }
        MotionPool.Result result = MotionGroups.lastResultFor(level, List.of(host));
        if (result != null && (result.ratio() <= 0 || !MotionGroups.isRunning(level, host))) {
            return hasDirectUnwoundCrank(level, host) ? HAND_CRANK_UNWOUND : NO_FUEL;
        }
        return null;
    }

    private static boolean hasDirectUnwoundCrank(LevelReader level, BlockPos host) {
        for (Direction side : Direction.values()) {
            BlockPos crankPos = host.relative(side);
            if (!level.hasChunkAt(crankPos)) {
                continue;
            }
            BlockState state = level.getBlockState(crankPos);
            if (!(state.getBlock() instanceof HandCrankBlock)) {
                continue;
            }
            if (state.getValue(HandCrankBlock.FACING) != side.getOpposite()) {
                continue;
            }
            if (level.getBlockEntity(crankPos) instanceof HandCrankBlockEntity crank && crank.getStoredWork() <= 1e-9) {
                return true;
            }
        }
        return false;
    }

    /**
     * The state of an engine that is not delivering its full potential: switched off by redstone, without fuel, or running
     * without any load. An engine that runs with load and fuel has no line.
     *
     * @return the translation key of the line, or null if the engine is fine
     */
    private static @Nullable String engineStateKey(MotionEngine engine, ApparatusPart part, MotionContext context) {
        if (engine instanceof HandCrankBlockEntity crank) {
            return crank.getStoredWork() <= 1e-9 ? "theurgy.apparatus.motion.hand_crank.unwound" : null;
        }
        if (engine.isSwitchedOff()) {
            return "theurgy.apparatus.motion.engine.switched_off";
        }
        if (engine.getAvailableMotion(context) <= 0) {
            if (part.getApparatusRole().equals(ApparatusRole.STEAM_ENGINE)) {
                return "theurgy.apparatus.motion.starved.steam";
            }
            if (engine instanceof MercurialEngineBlockEntity mercurialEngine && mercurialEngine.getPedestal() == null) {
                return "theurgy.apparatus.motion.mercurial_engine.no_pedestal";
            }
            return "theurgy.apparatus.motion.starved.flux";
        }
        boolean noLoad = engine instanceof SteamEngineBlockEntity steam ? steam.getLoad() == 0
                : engine instanceof MercurialEngineBlockEntity mercurial && mercurial.getLoad() == 0;
        if (part.isApparatusActive() && noLoad) {
            return "theurgy.apparatus.motion.engine.no_load";
        }
        return null;
    }

    private static final String NO_PULLEY = "no_pulley";
    private static final String NO_BELT = "no_belt";
    private static final String NO_ENGINE = "no_engine";
    private static final String SWITCHED_OFF = "switched_off";
    private static final String NO_FUEL = "no_fuel";
    private static final String HAND_CRANK_UNWOUND = "hand_crank_unwound";

    private static String pos(BlockPos pos) {
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
