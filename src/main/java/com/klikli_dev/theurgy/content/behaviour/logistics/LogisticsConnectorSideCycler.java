// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.logistics;

import com.klikli_dev.theurgy.TheurgyConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Client-free logic for cycling which side of the attached block a logistics connector accesses. Only sides that
 * actually expose the matching capability are offered, in a stable order starting with the attached default side.
 */
public final class LogisticsConnectorSideCycler {

    private LogisticsConnectorSideCycler() {
    }

    public static <T> List<Direction> validTargetSides(Level level, BlockCapability<T, @Nullable Direction> capability,
                                                       BlockPos targetPos, Direction defaultSide) {
        if (level == null || targetPos == null) {
            return List.of();
        }
        List<Direction> result = new ArrayList<>();
        if (supports(level, capability, targetPos, defaultSide)) {
            result.add(defaultSide);
        }
        for (Direction side : Direction.values()) {
            if (side != defaultSide && supports(level, capability, targetPos, side)) {
                result.add(side);
            }
        }
        return List.copyOf(result);
    }

    private static <T> boolean supports(Level level, BlockCapability<T, @Nullable Direction> capability,
                                        BlockPos targetPos, Direction side) {
        if (!level.hasChunkAt(targetPos)) {
            return false;
        }
        return level.getCapability(capability, targetPos, side) != null;
    }

    public static @Nullable Direction nextTargetSide(LogisticsSideConfigurable target) {
        List<Direction> valid = target.validTargetSides();
        if (valid.isEmpty()) {
            return null;
        }
        if (valid.size() == 1) {
            return valid.getFirst();
        }
        int index = valid.indexOf(target.currentTargetSide());
        if (index < 0) {
            return valid.getFirst();
        }
        return valid.get((index + 1) % valid.size());
    }

    public static CycleResult cycle(LogisticsSideConfigurable target) {
        List<Direction> valid = target.validTargetSides();
        Direction previous = target.currentTargetSide();
        if (valid.isEmpty()) {
            return new CycleResult(previous, previous, null, false, false, false);
        }
        if (valid.size() == 1) {
            Direction only = valid.getFirst();
            Direction stored = only == target.defaultTargetSide() ? null : only;
            boolean changed = !Objects.equals(target.directionOverride(), stored);
            target.setTargetSide(stored);
            return new CycleResult(previous, only, only, true, true, changed);
        }
        int index = valid.indexOf(previous);
        Direction current = index < 0 ? valid.getFirst() : valid.get((index + 1) % valid.size());
        Direction next = valid.get((valid.indexOf(current) + 1) % valid.size());
        Direction stored = current == target.defaultTargetSide() ? null : current;
        boolean changed = !Objects.equals(target.directionOverride(), stored);
        target.setTargetSide(stored);
        return new CycleResult(previous, current, next, false, true, changed);
    }

    public static MutableComponent resultMessage(CycleResult result, LogisticsSideConfigurable target) {
        if (!result.hasCapability()) {
            return noCapabilityMessage(target).withStyle(ChatFormatting.YELLOW);
        }
        if (result.only()) {
            return Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_SIDE_ONLY,
                    sideName(result.current()).withStyle(ChatFormatting.GREEN)).withStyle(ChatFormatting.GRAY);
        }
        return Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_SIDE,
                sideName(result.current()).withStyle(ChatFormatting.GREEN),
                sideName(result.next()).withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY);
    }

    public static MutableComponent summaryMessage(LogisticsSideConfigurable target) {
        List<Direction> valid = target.validTargetSides();
        if (valid.isEmpty()) {
            return noCapabilityMessage(target).withStyle(ChatFormatting.YELLOW);
        }
        Direction current = target.currentTargetSide();
        if (valid.size() == 1) {
            return Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_SIDE_ONLY,
                    sideName(valid.getFirst()).withStyle(ChatFormatting.GREEN)).withStyle(ChatFormatting.GRAY);
        }
        Direction next = nextTargetSide(target);
        return Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_SIDE,
                sideName(current).withStyle(ChatFormatting.YELLOW),
                sideName(next == null ? current : next).withStyle(ChatFormatting.GREEN)).withStyle(ChatFormatting.GRAY);
    }

    private static MutableComponent noCapabilityMessage(LogisticsSideConfigurable target) {
        return Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_SIDE_NO_CAPABILITY,
                target.targetCapabilityName());
    }

    public static MutableComponent sideName(Direction side) {
        return Component.translatable("theurgy.side." + side.getName());
    }

    public record CycleResult(Direction previous, Direction current, @Nullable Direction next, boolean only,
                              boolean hasCapability, boolean changed) {
    }
}
