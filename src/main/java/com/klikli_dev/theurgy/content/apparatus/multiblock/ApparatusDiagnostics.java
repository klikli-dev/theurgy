// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity.ApparatusStatus;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionDiagnostics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Builds the network status shown to players who right-click an apparatus part, a controller, or a pipe with an empty hand.
 */
public final class ApparatusDiagnostics {

    private ApparatusDiagnostics() {
    }

    /**
     * Sends the status of the network at {@code pos} to the player.
     */
    public static void sendToPlayer(Level level, BlockPos pos, Player player) {
        for (Component line : describe(level, pos)) {
            player.sendSystemMessage(line);
        }
    }

    /**
     * Scans the network at {@code pos} and describes it.
     *
     * @return the status lines: machine, validity, problems, then the part count per role
     */
    public static List<Component> describe(LevelReader level, BlockPos pos) {
        ApparatusNetwork network = ApparatusNetwork.scan(level, pos);
        List<Component> lines = new ArrayList<>();

        ControllerChoice choice = chooseController(level, network);
        if (choice == null) {
            lines.add(Component.translatable("theurgy.apparatus.diagnostic.no_controller"));
        } else {
            ApparatusControllerBlockEntity controller = choice.controller();
            ApparatusStatus status = controller.evaluate(network);

            lines.add(Component.translatable("theurgy.apparatus.diagnostic.machine", controller.getMachineType().displayName()));
            lines.add(Component.translatable(status.valid()
                    ? "theurgy.apparatus.diagnostic.valid"
                    : "theurgy.apparatus.diagnostic.invalid"));
            lines.addAll(status.problems());
            lines.addAll(controller.describeRuntime(network));
            lines.addAll(MotionDiagnostics.describe(level, network, controller.getLastMotion()));

            Optional<BlockPos> master = network.getMasterController(controller.getMachineType().id());
            if (!network.hasMixedMachines() && master.isPresent() && !master.get().equals(choice.pos())) {
                lines.add(Component.translatable("theurgy.apparatus.diagnostic.secondary",
                        master.get().getX() + ", " + master.get().getY() + ", " + master.get().getZ()));
            }
        }

        for (Map.Entry<ApparatusRole, Set<BlockPos>> entry : sortedByRole(network)) {
            lines.add(Component.translatable("theurgy.apparatus.diagnostic.role_count", entry.getKey().displayName(), entry.getValue().size()));
        }
        lines.add(Component.translatable("theurgy.apparatus.diagnostic.pipe_count", network.getPipes().size()));

        if (network.getStatus() != ApparatusNetwork.Status.COMPLETE && choice == null) {
            lines.add(Component.translatable("theurgy.apparatus.diagnostic.not_loaded"));
        }
        return lines;
    }

    private static List<Map.Entry<ApparatusRole, Set<BlockPos>>> sortedByRole(ApparatusNetwork network) {
        return network.getPartsByRole().entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().id().toString()))
                .toList();
    }

    /**
     * Picks the controller that describes the network: the lowest position over all controllers, so mixed networks
     * still produce a stable report.
     */
    private static ControllerChoice chooseController(LevelReader level, ApparatusNetwork network) {
        BlockPos best = null;
        for (List<BlockPos> positions : network.getControllers().values()) {
            for (BlockPos candidate : positions) {
                if (best == null || candidate.compareTo(best) < 0) {
                    best = candidate;
                }
            }
        }
        if (best == null) {
            return null;
        }

        BlockEntity blockEntity = level.getBlockEntity(best);
        if (blockEntity instanceof ApparatusControllerBlockEntity controller) {
            return new ControllerChoice(best, controller);
        }
        return null;
    }

    private record ControllerChoice(BlockPos pos, ApparatusControllerBlockEntity controller) {
    }
}
