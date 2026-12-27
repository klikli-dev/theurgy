// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Shared rules for machines with several motion consumers of one kind (grinders, centrifuge motors).
 * <p>
 * Only connected parts count: a part is connected if its drive belt reaches a motion group with an engine. Parts that are
 * not connected neither work nor speed up the machine, so an unpowered part never blocks or slows a powered one.
 */
public final class MotionWork {

    private MotionWork() {
    }

    /**
     * @return the parts of the given role in the network that are block entities of the type, sorted by position
     */
    public static <T extends BlockEntity & MotionConsumer> List<T> partsOf(LevelReader level, ApparatusNetwork network,
                                                                         ApparatusRole role, Class<T> type) {
        List<BlockPos> positions = new ArrayList<>(network.getPartsWithRole(role));
        positions.sort(Comparator.naturalOrder());
        List<T> result = new ArrayList<>(positions.size());
        for (BlockPos pos : positions) {
            if (level.hasChunkAt(pos) && type.isInstance(level.getBlockEntity(pos))) {
                result.add(type.cast(level.getBlockEntity(pos)));
            }
        }
        return result;
    }

    /**
     * @return the parts that are connected to a motion group with an engine, in the order given
     */
    public static <T extends BlockEntity & MotionConsumer> List<T> connected(LevelReader level, List<T> parts) {
        List<T> result = new ArrayList<>(parts.size());
        for (T part : parts) {
            if (MotionGroups.isConnected(level, part.getBlockPos())) {
                result.add(part);
            }
        }
        return result;
    }

    /**
     * @return the first connected part, by the order given, that has work, or null
     */
    public static <T extends BlockEntity & MotionConsumer> @Nullable T firstConnectedWithWork(LevelReader level, List<T> parts,
                                                                                            Predicate<T> hasWork) {
        for (T part : connected(level, parts)) {
            if (hasWork.test(part)) {
                return part;
            }
        }
        return null;
    }

    /**
     * The speed of a machine that runs on several parts: {@code speedFactor(connected parts) * average ratio of the connected
     * working parts}. Zero if no connected part is working.
     */
    public static <T extends BlockEntity & MotionConsumer> double speed(LevelReader level, List<T> parts, Predicate<T> working) {
        List<T> connected = connected(level, parts);
        double sum = 0;
        int count = 0;
        for (T part : connected) {
            if (working.test(part)) {
                sum += part.getMotionRatio();
                count++;
            }
        }
        if (count == 0) {
            return 0;
        }
        return StageSpeed.speedFactor(connected.size()) * (sum / count);
    }
}
