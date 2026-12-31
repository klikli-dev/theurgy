// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Cache of the apparatus networks (power plants) the motion system asks about, per level.
 * <p>
 * Every part of a network maps to the same network object, so all hosts of one plant share one scan. The cache is
 * dropped when an apparatus block changes ({@link ApparatusNetwork#onChanged}), when the drive belts change, and by a
 * slow safety rescan in {@link MotionGroups}.
 */
public final class MotionPlants {

    private static final Map<LevelReader, Map<BlockPos, ApparatusNetwork>> CACHES = new WeakHashMap<>();
    private static final Map<LevelReader, Long> VERSIONS = new WeakHashMap<>();

    private MotionPlants() {
    }

    /**
     * @return the network that contains the host, scanned once and shared by all its parts until the cache is dropped
     */
    public static ApparatusNetwork of(LevelReader level, BlockPos host) {
        Map<BlockPos, ApparatusNetwork> cache = CACHES.computeIfAbsent(level, l -> new HashMap<>());
        ApparatusNetwork cached = cache.get(host);
        if (cached != null) {
            return cached;
        }
        ApparatusNetwork scanned = ApparatusNetwork.scan(level, List.of(host), ApparatusNetwork.MAX_SIZE);
        for (BlockPos part : scanned.getParts()) {
            cache.put(part, scanned);
        }
        cache.putIfAbsent(host, scanned);
        return scanned;
    }

    /**
     * Drops all cached networks of the level, so the next lookup scans again.
     */
    public static void invalidate(LevelReader level) {
        CACHES.remove(level);
        VERSIONS.merge(level, 1L, Long::sum);
    }

    /**
     * @return monotonic counter bumped whenever {@link #invalidate} drops cached networks for the level
     */
    public static long version(LevelReader level) {
        return VERSIONS.getOrDefault(level, 0L);
    }
}
