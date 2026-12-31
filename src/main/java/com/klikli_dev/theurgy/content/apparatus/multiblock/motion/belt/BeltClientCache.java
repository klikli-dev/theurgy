// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The belts the client knows about, filled by {@link BeltSync} and read by the belt renderer. Common code, so it does not
 * reference any client class.
 * <p>
 * Belts are indexed by both their first endpoint ({@link #startingAt}) and either endpoint ({@link #at}, {@link #count})
 * for {@code O(1)} lookups, and carry the latest server-synced transient flow percentage per belt.
 */
public final class BeltClientCache {

    private static final Object LOCK = new Object();
    private static final Set<Belt> BELTS = new ObjectOpenHashSet<>();
    private static final Map<BlockPos, List<Belt>> BY_FIRST = new HashMap<>();
    private static final Map<BlockPos, List<Belt>> BY_ENDPOINT = new HashMap<>();
    private static final Object2IntOpenHashMap<Belt> FLOW = new Object2IntOpenHashMap<>();
    private static volatile int clearGeneration = 0;

    static {
        FLOW.defaultReturnValue(-1);
    }

    private BeltClientCache() {
    }

    /**
     * @return a snapshot of the known belts
     */
    public static Set<Belt> snapshot() {
        synchronized (LOCK) {
            return new ObjectOpenHashSet<>(BELTS);
        }
    }

    /**
     * @return the known belts whose first endpoint is the given position, empty if there are none
     */
    public static List<Belt> startingAt(BlockPos pos) {
        synchronized (LOCK) {
            List<Belt> belts = BY_FIRST.get(pos);
            return belts == null ? List.of() : List.copyOf(belts);
        }
    }

    /**
     * @return true if a known belt has the given position as its first endpoint
     */
    public static boolean startsBelt(BlockPos pos) {
        synchronized (LOCK) {
            return BY_FIRST.containsKey(pos);
        }
    }

    /**
     * @return a known belt that has the given position as either endpoint, or null. A wheel turns to its belt from either end,
     * so the wheel renderer uses this instead of {@link #startingAt}.
     */
    public static @Nullable Belt at(BlockPos pos) {
        synchronized (LOCK) {
            List<Belt> belts = BY_ENDPOINT.get(pos);
            return belts == null || belts.isEmpty() ? null : belts.getFirst();
        }
    }

    /**
     * @return number of known belts attached to the given endpoint position
     */
    public static int count(BlockPos pos) {
        synchronized (LOCK) {
            List<Belt> belts = BY_ENDPOINT.get(pos);
            return belts == null ? 0 : belts.size();
        }
    }

    /**
     * Records the server-synced flow percentage ({@code 0..100}) for a belt.
     */
    public static void setFlow(Belt belt, int load) {
        int clamped = Math.max(0, Math.min(100, load));
        synchronized (LOCK) {
            FLOW.put(belt, clamped);
        }
    }

    /**
     * @return the synced flow percentage ({@code 0..100}) for a belt, or {@code 0} if none has been synced
     */
    public static int flowOf(Belt belt) {
        synchronized (LOCK) {
            return Math.max(0, FLOW.getInt(belt));
        }
    }

    /**
     * @return the synced flow percentage ({@code 0..100}) for a belt, or {@code fallback} if no flow packet has been
     * received for it yet
     */
    public static int flowOrDefault(Belt belt, int fallback) {
        synchronized (LOCK) {
            int value = FLOW.getInt(belt);
            return value >= 0 ? value : fallback;
        }
    }

    /**
     * @return a counter incremented each time {@link #clear()} runs, so render caches can drop stale entries cheaply
     */
    public static int clearGeneration() {
        return clearGeneration;
    }

    public static void add(Collection<Belt> belts) {
        synchronized (LOCK) {
            for (Belt belt : belts) {
                if (BELTS.add(belt)) {
                    BY_FIRST.computeIfAbsent(belt.first(), pos -> new ArrayList<>()).add(belt);
                    BY_ENDPOINT.computeIfAbsent(belt.first(), pos -> new ArrayList<>()).add(belt);
                    if (!belt.second().equals(belt.first())) {
                        BY_ENDPOINT.computeIfAbsent(belt.second(), pos -> new ArrayList<>()).add(belt);
                    }
                }
            }
        }
    }

    public static void remove(Collection<Belt> belts) {
        synchronized (LOCK) {
            for (Belt belt : belts) {
                if (BELTS.remove(belt)) {
                    FLOW.removeInt(belt);
                    removeFrom(BY_FIRST, belt.first(), belt);
                    removeFrom(BY_ENDPOINT, belt.first(), belt);
                    if (!belt.second().equals(belt.first())) {
                        removeFrom(BY_ENDPOINT, belt.second(), belt);
                    }
                }
            }
        }
    }

    private static void removeFrom(Map<BlockPos, List<Belt>> map, BlockPos key, Belt belt) {
        List<Belt> list = map.get(key);
        if (list != null) {
            list.remove(belt);
            if (list.isEmpty()) {
                map.remove(key);
            }
        }
    }

    public static void clear() {
        synchronized (LOCK) {
            BELTS.clear();
            BY_FIRST.clear();
            BY_ENDPOINT.clear();
            FLOW.clear();
            clearGeneration++;
        }
    }
}
