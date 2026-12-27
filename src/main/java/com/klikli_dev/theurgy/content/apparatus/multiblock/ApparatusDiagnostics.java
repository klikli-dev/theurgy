// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity.ApparatusStatus;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPool;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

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
        ApparatusNetwork network = ApparatusNetwork.scan(level, ApparatusNetwork.resolveNodePos(level, pos));
        List<Component> lines = new ArrayList<>();

        ControllerChoice choice = chooseController(level, network);
        if (choice == null) {
            lines.add(Component.translatable("theurgy.apparatus.diagnostic.no_controller").withStyle(ChatFormatting.YELLOW));
            List<BlockPos> sortedApparatus = new ArrayList<>(network.getApparatus());
            sortedApparatus.sort(Comparator.naturalOrder());
            for (BlockPos apparatusPos : sortedApparatus) {
                if (!level.hasChunkAt(apparatusPos)) {
                    continue;
                }
                BlockState state = level.getBlockState(apparatusPos);
                if (state.getBlock() instanceof ApparatusBlock apparatus
                        && apparatus.requiresPipeConnection()
                        && !ApparatusNetwork.hasDirectPipe(level, apparatusPos)) {
                    lines.add(Component.translatable("theurgy.apparatus.diagnostic.needs_pipe",
                            state.getBlock().getName(), ApparatusControllerBlockEntity.format(apparatusPos)).withStyle(ChatFormatting.RED));
                }
            }
            for (BlockPos pedestal : network.getPartsWithRole(ApparatusRole.MERCURIAL_ENGINE_PEDESTAL)) {
                if (level.hasChunkAt(pedestal.above())
                        && !(level.getBlockState(pedestal.above()).getBlock() instanceof MercurialEngineBlock)) {
                    lines.add(Component.translatable("theurgy.apparatus.diagnostic.mercurial_engine_pedestal.no_engine",
                            ApparatusControllerBlockEntity.format(pedestal)).withStyle(ChatFormatting.YELLOW));
                }
            }
            MotionPool.Result standaloneMotion = findStandaloneMotion(level, network);
            lines.addAll(MotionDiagnostics.describe(level, network, standaloneMotion));
        } else {
            ApparatusControllerBlockEntity controller = choice.controller();
            ApparatusStatus status = controller.evaluate(network);

            Component statusBadge = Component.translatable(status.valid()
                    ? "theurgy.apparatus.diagnostic.badge.valid"
                    : "theurgy.apparatus.diagnostic.badge.invalid")
                    .withStyle(status.valid() ? ChatFormatting.GREEN : ChatFormatting.RED);
            lines.add(Component.translatable("theurgy.apparatus.diagnostic.header",
                    controller.getMachineType().displayName().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    statusBadge).withStyle(ChatFormatting.DARK_GRAY));
            lines.addAll(status.problems());
            lines.addAll(controller.describeRuntime(network));
            for (BlockPos grinderPos : network.getPartsWithRole(ApparatusRole.GRINDER).stream().sorted().toList()) {
                if (!level.hasChunkAt(grinderPos)) {
                    continue;
                }
                if (level.getBlockEntity(grinderPos) instanceof GrinderBlockEntity grinder) {
                    ItemStack incompatible = grinder.getIncompatibleItem();
                    if (!incompatible.isEmpty()) {
                        lines.add(Component.translatable("theurgy.apparatus.diagnostic.grinder.incompatible_item",
                                incompatible.getHoverName(),
                                controller.getMachineType().displayName(),
                                ApparatusControllerBlockEntity.format(grinderPos)).withStyle(ChatFormatting.RED));
                    }
                }
            }
            lines.addAll(MotionDiagnostics.describe(level, network, controller.getLastMotion()));

            Optional<BlockPos> master = network.getMasterController(controller.getMachineType().id());
            if (!network.hasMixedMachines() && master.isPresent() && !master.get().equals(choice.pos())) {
                lines.add(Component.translatable("theurgy.apparatus.diagnostic.secondary",
                        master.get().getX() + ", " + master.get().getY() + ", " + master.get().getZ())
                        .withStyle(ChatFormatting.GRAY));
            }
        }

        MutableComponent parts = buildPartsSummary(network);
        if (parts != null) {
            lines.add(Component.translatable("theurgy.apparatus.diagnostic.parts_summary", parts).withStyle(ChatFormatting.GRAY));
        }

        if (network.getStatus() != ApparatusNetwork.Status.COMPLETE && choice == null) {
            lines.add(Component.translatable("theurgy.apparatus.diagnostic.not_loaded").withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    private static MutableComponent buildPartsSummary(ApparatusNetwork network) {
        List<Map.Entry<ApparatusRole, Set<BlockPos>>> roles = sortedByRole(network);
        int pipeCount = network.getPipes().size();
        if (roles.isEmpty() && pipeCount == 0) {
            return null;
        }
        MutableComponent joined = Component.empty();
        boolean first = true;
        for (Map.Entry<ApparatusRole, Set<BlockPos>> entry : roles) {
            if (!first) {
                joined.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
            }
            first = false;
            joined.append(entry.getKey().displayName().copy().withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" x" + entry.getValue().size()).withStyle(ChatFormatting.YELLOW));
        }
        if (pipeCount > 0) {
            if (!first) {
                joined.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
            }
            joined.append(Component.translatable("block.theurgy.brass_pipe").withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" x" + pipeCount).withStyle(ChatFormatting.YELLOW));
        }
        return joined;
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

    /**
     * @return the result of the last motion group tick that included a part of this network, or null if none did
     */
    public static @Nullable MotionPool.Result findStandaloneMotion(LevelReader level, ApparatusNetwork network) {
        return MotionGroups.lastResultFor(level, network.getParts());
    }

    private record ControllerChoice(BlockPos pos, ApparatusControllerBlockEntity controller) {
    }
}
