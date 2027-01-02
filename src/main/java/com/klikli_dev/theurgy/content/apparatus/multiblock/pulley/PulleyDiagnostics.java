// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pulley;

import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPool;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belts;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.relay.MotionRelayBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Information about a pulley or a gearbox: its load, its drive belts, and the motion group its belts reach.
 * <p>
 * A gearbox reports the group of its relay. The relay is read from the saved topology, so it works for gearboxes in
 * unloaded chunks too, and only the pulleys of loaded gearboxes are counted.
 */
public final class PulleyDiagnostics {

    /**
     * Largest gearbox relay that is counted, so a long chain of gearboxes cannot make the description expensive.
     */
    private static final int MAX_RELAY = 256;

    private PulleyDiagnostics() {
    }

    /**
     * The cause of a pulley or gearbox that is not powered, in the order a player fixes it: a drive belt, a belt that reaches
     * an engine, the engine switched off by redstone, fuel for that engine, and the engine's capacity. A gearbox has a cause
     * of its relay: any of the pulleys of the relay may carry the belt.
     *
     * @return {@code no_belt}, {@code no_engine}, {@code switched_off}, {@code no_fuel}, {@code overloaded}, or null if the belts
     * supply the demand in full
     */
    public static @Nullable String causeKey(LevelReader level, BlockPos pos) {
        boolean relay = level.getBlockState(pos).getBlock() instanceof MotionRelayBlock;
        List<BlockPos> group = relay ? beltedPulleysOfRelay(level, pos) : List.of(pos);
        if (relay ? group.isEmpty() : BeltRules.beltCount(level, pos) == 0) {
            return "no_belt";
        }
        if (!relay && BeltRules.machineOf(level, pos) == null) {
            //no motion machine serves this pulley: e.g. a pulley on a mercurial engine pedestal with no engine above it
            return "no_engine";
        }
        MotionPool.Result result = MotionGroups.lastResultFor(level, group);
        if (result == null) {
            return "no_engine";
        }
        if (MotionGroups.isSwitchedOff(level, pos)) {
            return "switched_off";
        }
        if (result.ratio() <= 0 || !MotionGroups.isRunning(level, pos)) {
            return "no_fuel";
        }
        if (result.ratio() < 1) {
            return "overloaded";
        }
        return null;
    }

    /**
     * @return the group the pulley or gearbox reaches with its drive belts, or null if none
     */
    public static @Nullable MotionPool.Result resultFor(LevelReader level, BlockPos pos) {
        boolean relay = level.getBlockState(pos).getBlock() instanceof MotionRelayBlock;
        return MotionGroups.lastResultFor(level, relay ? beltedPulleysOfRelay(level, pos) : List.of(pos));
    }

    /**
     * @return the supply and demand line of the group the pulley or gearbox reaches, or null if no engine reaches it or the
     * group is idle (no demand)
     */
    public static @Nullable Component groupLine(LevelReader level, BlockPos pos) {
        MotionPool.Result result = resultFor(level, pos);
        return result == null || result.isIdle() ? null : groupLine(result);
    }

    /**
     * The non-error status translation key of a pulley or gearbox when {@link #causeKey} returns null: {@code idle} when
     * the group has no demand, otherwise {@code powered}.
     */
    public static String statusKey(LevelReader level, BlockPos pos) {
        MotionPool.Result result = resultFor(level, pos);
        return result != null && result.isIdle()
                ? "theurgy.apparatus.hud.part.idle"
                : "theurgy.apparatus.hud.part.powered";
    }

    /**
     * @return the line with the pulleys of a gearbox that carry a drive belt, or null for a pulley
     */
    public static @Nullable Component pulleyCountLine(LevelReader level, BlockPos pos) {
        Block block = level.getBlockState(pos).getBlock();
        if (!(block instanceof MotionRelayBlock)) {
            return null;
        }
        int[] counts = pulleyCounts(level, pos);
        String key = block instanceof AxleBlock ? "theurgy.apparatus.axle.pulleys" : "theurgy.apparatus.gearbox.pulleys";
        return Component.translatable(key, counts[0], counts[1]);
    }

    /**
     * @return the status lines of the pulley or gearbox at the position: its cause, if it is not powered, and its group
     */
    public static List<Component> describe(LevelReader level, BlockPos pos) {
        if (level.getBlockState(pos).getBlock() instanceof MotionRelayBlock) {
            return describeRelay(level, pos);
        }
        List<Component> lines = new ArrayList<>();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof AbstractBeltEndpointBlockEntity endpoint) {
            lines.add(Component.translatable("theurgy.apparatus.pulley.load", endpoint.getLoad()).withStyle(ChatFormatting.GRAY));
        }
        int belts = BeltRules.beltCount(level, pos);
        lines.add(Component.translatable("theurgy.apparatus.pulley.belts", belts, BeltRules.maxBelts(level, pos)).withStyle(ChatFormatting.GRAY));
        addPowerLines(level, pos, lines);
        return lines;
    }

    /**
     * A relay block (gearbox or axle) has no supply of its own. It reports how many of the pulleys of its relay carry a
     * drive belt, and the cause and the supply and demand of the group those belts reach.
     */
    private static List<Component> describeRelay(LevelReader level, BlockPos pos) {
        List<Component> lines = new ArrayList<>();
        lines.add(pulleyCountLine(level, pos).copy().withStyle(ChatFormatting.GRAY));
        addPowerLines(level, pos, lines);
        return lines;
    }

    /**
     * Adds the cause of a missing or reduced supply, and the group's supply and demand. Uses the same texts as the HUD.
     */
    private static void addPowerLines(LevelReader level, BlockPos pos, List<Component> lines) {
        String cause = causeKey(level, pos);
        if (cause == null) {
            String key = statusKey(level, pos);
            ChatFormatting color = key.endsWith(".idle") ? ChatFormatting.GRAY : ChatFormatting.GREEN;
            lines.add(Component.translatable(key).withStyle(color));
        } else {
            lines.add(Component.translatable("theurgy.apparatus.hud.part." + cause).withStyle(ChatFormatting.YELLOW));
        }
        Component group = groupLine(level, pos);
        if (group != null) {
            lines.add(group);
        }
    }

    /**
     * @return the number of pulleys of the gearbox's relay, and how many of them carry a drive belt
     */
    private static int[] pulleyCounts(LevelReader level, BlockPos pos) {
        int pulleys = 0;
        int belted = 0;
        for (BlockPos gearbox : relayOf(level, pos)) {
            if (!level.hasChunkAt(gearbox)) {
                continue;
            }
            for (Direction side : Direction.values()) {
                BlockPos pulley = gearbox.relative(side);
                if (level.hasChunkAt(pulley) && level.getBlockState(pulley).getBlock() instanceof PulleyBlock
                        && gearbox.equals(BeltRules.hostOf(level, pulley))) {
                    pulleys++;
                    if (BeltRules.beltCount(level, pulley) > 0) {
                        belted++;
                    }
                }
            }
        }
        return new int[]{belted, pulleys};
    }

    private static Component groupLine(MotionPool.Result result) {
        return Component.translatable("theurgy.apparatus.pulley.group",
                format(result.supply()), format(result.demand()), Math.round(result.ratio() * 100)).withStyle(ChatFormatting.AQUA);
    }

    /**
     * The gearboxes of the relay of a gearbox, from the saved topology. Without a server level there is no saved topology,
     * and the gearbox stands alone.
     */
    private static Set<BlockPos> relayOf(LevelReader level, BlockPos relayBlock) {
        if (level instanceof ServerLevel server) {
            return Belts.get(server).relay(relayBlock, MAX_RELAY);
        }
        return Set.of(relayBlock);
    }

    /**
     * The pulleys of the relay of a gearbox that carry a drive belt, from the saved topology.
     */
    private static List<BlockPos> beltedPulleysOfRelay(LevelReader level, BlockPos relayBlock) {
        if (level instanceof ServerLevel server) {
            Belts belts = Belts.get(server);
            return belts.pulleysOn(belts.relay(relayBlock, MAX_RELAY));
        }
        return List.of();
    }

    /**
     * Sends the lines of {@link #describe} to the player.
     */
    public static void sendToPlayer(Level level, BlockPos pos, Player player) {
        for (Component line : describe(level, pos)) {
            player.sendSystemMessage(line);
        }
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
