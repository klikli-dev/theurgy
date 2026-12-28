// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.collector;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Shared helper for network {@link CollectorBlockEntity} parts and atomically inserting output stacks into them.
 * Merges into existing matching stacks first before using empty slots, and plays the deposit sound on commit.
 */
public final class CollectorOutputHelper {

    private CollectorOutputHelper() {
    }

    /**
     * @return every collector in the network, sorted by position
     */
    public static List<CollectorBlockEntity> collectors(@Nullable Level level, ApparatusNetwork scan) {
        List<CollectorBlockEntity> collectors = new ArrayList<>();
        if (level == null) {
            return collectors;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.COLLECTOR).stream().sorted(Comparator.naturalOrder()).toList()) {
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof CollectorBlockEntity collector) {
                collectors.add(collector);
            }
        }
        return collectors;
    }

    public static boolean insert(@Nullable Level level, List<CollectorBlockEntity> collectors, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return true;
        }
        return insertAll(level, collectors, List.of(stack), simulate);
    }

    public static boolean insertAll(@Nullable Level level, List<CollectorBlockEntity> collectors, List<ItemStack> stacks, boolean simulate) {
        try (var tx = Transaction.openRoot()) {
            BlockPos depositedPos = null;
            for (ItemStack stack : stacks) {
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack remaining = stack.copy();
                // Pass 1: merge into existing matching stacks first so an empty slot is not consumed prematurely.
                for (CollectorBlockEntity collector : collectors) {
                    if (remaining.isEmpty()) {
                        break;
                    }
                    int before = remaining.getCount();
                    for (int slot = 0; slot < collector.output.size() && !remaining.isEmpty(); slot++) {
                        ItemStack existing = ItemUtil.getStack(collector.output, slot);
                        if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)) {
                            remaining = ItemUtil.insertItemReturnRemaining(collector.output, slot, remaining, false, tx);
                        }
                    }
                    if (remaining.getCount() < before && depositedPos == null) {
                        depositedPos = collector.getBlockPos();
                    }
                }
                // Pass 2: fill empty slots with any remainder.
                for (CollectorBlockEntity collector : collectors) {
                    if (remaining.isEmpty()) {
                        break;
                    }
                    int before = remaining.getCount();
                    for (int slot = 0; slot < collector.output.size() && !remaining.isEmpty(); slot++) {
                        if (ItemUtil.getStack(collector.output, slot).isEmpty()) {
                            remaining = ItemUtil.insertItemReturnRemaining(collector.output, slot, remaining, false, tx);
                        }
                    }
                    if (remaining.getCount() < before && depositedPos == null) {
                        depositedPos = collector.getBlockPos();
                    }
                }
                if (!remaining.isEmpty()) {
                    return false;
                }
            }
            if (!simulate) {
                tx.commit();
                if (depositedPos != null && level != null) {
                    level.playSound(null, depositedPos, SoundRegistry.APPARATUS_COLLECTOR_DEPOSIT.get(),
                            SoundSource.BLOCKS, 0.5F, 0.95F + level.getRandom().nextFloat() * 0.1F);
                }
            }
            return true;
        }
    }
}
