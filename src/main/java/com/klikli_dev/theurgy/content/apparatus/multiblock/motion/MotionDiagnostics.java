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
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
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

        if (last != null) {
            if (last.demand() <= 0) {
                lines.add(Component.translatable("theurgy.apparatus.motion.idle").withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.translatable("theurgy.apparatus.motion.summary",
                        format(last.supply()), format(last.demand()), Math.round(last.ratio() * 100)).withStyle(ChatFormatting.AQUA));
            }
        }

        for (MotionEngine engine : engines) {
            if (!(engine instanceof ApparatusPart part) || engine.getAvailableMotion(context) > 0) {
                continue;
            }
            String key;
            if (part.getApparatusRole().equals(ApparatusRole.STEAM_ENGINE)) {
                key = "theurgy.apparatus.motion.starved.steam";
            } else if (engine instanceof MercurialEngineBlockEntity mercurialEngine && mercurialEngine.getPedestal() == null) {
                key = "theurgy.apparatus.motion.mercurial_engine.no_pedestal";
            } else {
                key = "theurgy.apparatus.motion.starved.flux";
            }
            lines.add(Component.translatable(key, pos(((BlockEntity) part).getBlockPos())).withStyle(ChatFormatting.YELLOW));
        }

        for (BoilerBlockEntity boiler : boilers) {
            var status = boiler.getStatus(context);
            ChatFormatting color = switch (status) {
                case RUNNING -> ChatFormatting.GREEN;
                case NO_HEATER, NO_WATER -> ChatFormatting.YELLOW;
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
            var status = bellows.getStatus(engines);
            if (status == BellowsBlockEntity.Status.NO_MOTION) {
                lines.add(Component.translatable("theurgy.apparatus.motion.bellows.no_motion",
                        pos(bellows.getBlockPos())).withStyle(ChatFormatting.YELLOW));
            } else if (status == BellowsBlockEntity.Status.NO_HEATER) {
                lines.add(Component.translatable("theurgy.apparatus.motion.bellows.no_heater",
                        pos(bellows.getBlockPos())).withStyle(ChatFormatting.YELLOW));
            }
        }
        for (CentrifugeMotorBlockEntity motor : context.centrifugeMotors()) {
            if (motor.getStatus(engines) == CentrifugeMotorBlockEntity.Status.NO_MOTION) {
                lines.add(Component.translatable("theurgy.apparatus.motion.centrifuge_motor.no_motion",
                        pos(motor.getBlockPos())).withStyle(ChatFormatting.YELLOW));
            }
        }
        return lines;
    }

    private static String pos(BlockPos pos) {
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
