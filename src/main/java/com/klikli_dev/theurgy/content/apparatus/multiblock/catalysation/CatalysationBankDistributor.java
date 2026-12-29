// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation;

import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBank;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Distributes generated mercury flux fairly across all separate battery banks of one apparatus network.
 * <p>
 * Every bank receives an equal share of the current tick's flux. A bank that cannot take its whole share (because it
 * is full) is dropped for the rest of this pass and the remainder is redistributed evenly over the other banks. All
 * inserts happen in one transaction, so a failure cannot lose or duplicate flux.
 */
public final class CatalysationBankDistributor {

    private CatalysationBankDistributor() {
    }

    /**
     * @param banks    distinct battery banks of the network, in stable order
     * @param amount   total flux to store this tick, non-negative
     * @param rotation start offset for the equal-share order, so remainders rotate fairly between banks
     * @return the amount actually stored in the banks
     */
    public static int insertFair(List<MercuryFluxBatteryBank> banks, int amount, int rotation) {
        if (amount <= 0 || banks.isEmpty()) {
            return 0;
        }
        int bankCount = banks.size();
        int start = Math.floorMod(rotation, bankCount);
        try (Transaction transaction = Transaction.openRoot()) {
            int remaining = amount;
            int insertedTotal = 0;
            Set<Integer> open = new LinkedHashSet<>();
            for (int i = 0; i < bankCount; i++) {
                open.add((start + i) % bankCount);
            }
            while (remaining > 0 && !open.isEmpty()) {
                int count = open.size();
                int base = remaining / count;
                int remainder = remaining % count;
                int roundInserted = 0;
                List<Integer> nextOpen = new ArrayList<>(count);
                int index = 0;
                for (int bankIndex : open) {
                    int share = base + (index < remainder ? 1 : 0);
                    index++;
                    if (share <= 0) {
                        nextOpen.add(bankIndex);
                        continue;
                    }
                    MercuryFluxBatteryBank bank = banks.get(bankIndex);
                    int inserted = bank.insert(share, transaction);
                    if (inserted > 0) {
                        remaining -= inserted;
                        insertedTotal += inserted;
                        roundInserted += inserted;
                    }
                    if (inserted >= share) {
                        nextOpen.add(bankIndex);
                    }
                    // A partial insert means the bank took all its remaining free space: it is full for this pass.
                }
                if (roundInserted <= 0) {
                    break;
                }
                open.clear();
                open.addAll(nextOpen);
            }
            if (insertedTotal > 0) {
                transaction.commit();
            }
            return insertedTotal;
        }
    }
}
