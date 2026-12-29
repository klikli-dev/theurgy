// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery;

import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;

import java.util.Arrays;

/**
 * Pure arithmetic for distributing a battery bank's flux across its member shares.
 * <p>
 * All totals and intermediate sums use {@code long}, so a bank whose total capacity or content exceeds
 * {@link Integer#MAX_VALUE} still sums and distributes without overflow. Individual insert/extract calls stay
 * {@code int}-based because {@link MercuryFluxHandler} exposes int transfers.
 */
public final class MercuryFluxBatteryFluxMath {

    private MercuryFluxBatteryFluxMath() {
    }

    /**
     * Sums non-negative shares without overflowing {@code long}.
     */
    public static long sum(long[] shares) {
        long total = 0;
        for (long share : shares) {
            total += Math.max(0L, share);
        }
        return total;
    }

    /**
     * Inserts up to {@code amount} into {@code shares}, balancing the shares by filling the lowest first.
     *
     * @param shares           mutable share array, at most {@code capacityPerBlock} each
     * @param capacityPerBlock capacity of one member block
     * @param amount           requested insert; must be non-negative
     * @return the amount actually inserted
     */
    public static int insert(long[] shares, long capacityPerBlock, int amount) {
        if (amount <= 0 || shares.length == 0 || capacityPerBlock <= 0) {
            return 0;
        }

        long free = 0;
        for (long share : shares) {
            free += Math.max(0L, capacityPerBlock - Math.max(0L, share));
        }
        int toInsert = (int) Math.min((long) amount, free);
        if (toInsert <= 0) {
            return 0;
        }

        Integer[] order = sortedOrder(shares, true);
        long remaining = toInsert;
        while (remaining > 0) {
            int firstIndex = order[0];
            long level = shares[firstIndex];
            if (level >= capacityPerBlock) {
                break;
            }
            int groupEnd = 0;
            while (groupEnd < order.length && shares[order[groupEnd]] == level) {
                groupEnd++;
            }
            long nextLevel = groupEnd < order.length
                    ? Math.min(capacityPerBlock, shares[order[groupEnd]])
                    : capacityPerBlock;
            long cost = (nextLevel - level) * groupEnd;
            if (cost <= remaining) {
                for (int i = 0; i < groupEnd; i++) {
                    shares[order[i]] = nextLevel;
                }
                remaining -= cost;
            } else {
                long each = remaining / groupEnd;
                long remainder = remaining % groupEnd;
                for (int i = 0; i < groupEnd; i++) {
                    shares[order[i]] += each + (i < remainder ? 1 : 0);
                }
                remaining = 0;
            }
        }
        return toInsert;
    }

    /**
     * Extracts up to {@code amount} from {@code shares}, balancing the shares by draining the highest first.
     *
     * @param shares mutable share array
     * @param amount requested extract; must be non-negative
     * @return the amount actually extracted
     */
    public static int extract(long[] shares, int amount) {
        if (amount <= 0 || shares.length == 0) {
            return 0;
        }

        long total = sum(shares);
        int toExtract = (int) Math.min((long) amount, total);
        if (toExtract <= 0) {
            return 0;
        }

        Integer[] order = sortedOrder(shares, false);
        long remaining = toExtract;
        while (remaining > 0) {
            int firstIndex = order[0];
            long level = shares[firstIndex];
            if (level <= 0) {
                break;
            }
            int groupEnd = 0;
            while (groupEnd < order.length && shares[order[groupEnd]] == level) {
                groupEnd++;
            }
            long nextLevel = groupEnd < order.length ? Math.max(0L, shares[order[groupEnd]]) : 0L;
            long drop = level - nextLevel;
            long cost = drop * groupEnd;
            if (cost <= remaining) {
                for (int i = 0; i < groupEnd; i++) {
                    shares[order[i]] = nextLevel;
                }
                remaining -= cost;
            } else {
                long each = remaining / groupEnd;
                long remainder = remaining % groupEnd;
                for (int i = 0; i < groupEnd; i++) {
                    shares[order[i]] -= each + (i < remainder ? 1 : 0);
                }
                remaining = 0;
            }
        }
        return toExtract;
    }

    private static Integer[] sortedOrder(long[] shares, boolean ascending) {
        Integer[] order = new Integer[shares.length];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        Arrays.sort(order, (a, b) -> {
            int compare = Long.compare(shares[a], shares[b]);
            if (!ascending) {
                compare = -compare;
            }
            return compare != 0 ? compare : Integer.compare(a, b);
        });
        return order;
    }
}
