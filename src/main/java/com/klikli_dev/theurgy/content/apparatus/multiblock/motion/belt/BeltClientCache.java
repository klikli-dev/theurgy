// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt;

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
 * Belts are also indexed by their first endpoint, so the renderer can find the belts of one pulley without scanning every
 * belt. The index is updated together with the set, and cleared together with it.
 */
public final class BeltClientCache {

    private static final Object LOCK = new Object();
    private static final Set<Belt> BELTS = new ObjectOpenHashSet<>();
    private static final Map<BlockPos, List<Belt>> BY_FIRST = new HashMap<>();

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
            for (Belt belt : BELTS) {
                if (belt.connects(pos)) {
                    return belt;
                }
            }
            return null;
        }
    }

    public static void add(Collection<Belt> belts) {
        synchronized (LOCK) {
            for (Belt belt : belts) {
                if (BELTS.add(belt)) {
                    BY_FIRST.computeIfAbsent(belt.first(), pos -> new ArrayList<>()).add(belt);
                }
            }
        }
    }

    public static void remove(Collection<Belt> belts) {
        synchronized (LOCK) {
            for (Belt belt : belts) {
                if (BELTS.remove(belt)) {
                    List<Belt> starting = BY_FIRST.get(belt.first());
                    if (starting != null) {
                        starting.remove(belt);
                        if (starting.isEmpty()) {
                            BY_FIRST.remove(belt.first());
                        }
                    }
                }
            }
        }
    }

    public static void clear() {
        synchronized (LOCK) {
            BELTS.clear();
            BY_FIRST.clear();
        }
    }
}
