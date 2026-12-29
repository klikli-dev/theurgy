// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery;

import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.MercuryCapacitorBlock;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideMode;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A connected bank of mercury flux batteries and its shared flux storage.
 * <p>
 * Every battery block persists only its own share. A bank view aggregates the loaded shares into one storage with
 * capacity {@code blocks * CAPACITY}. Having no central total means merging, splitting, partial chunk unload and
 * save/load can never create or lose flux: the shares are the single source of truth.
 * <p>
 * Discovery never loads chunks. A connected component of more than
 * {@link MercuryFluxBatteryBlockEntity#MAX_BANK_SIZE} batteries is deliberately not merged: every block in such an
 * oversized component behaves as a single-block bank.
 * <p>
 * Battery banks are separate from the legacy single-block mercury capacitor. Storage neighbours of any kind are
 * never push targets, and the battery blocks reject flux transfers on faces touching a capacitor, so a battery and
 * a capacitor beside each other cannot duplicate or pass flux back and forth.
 */
public final class MercuryFluxBatteryBank implements MercuryFluxHandler {

    @Nullable
    private final Level level;
    private final List<BlockPos> members;
    private final Set<BlockPos> memberSet;
    @Nullable
    private BlockPos cachedLeader;

    private MercuryFluxBatteryBank(@Nullable Level level, List<BlockPos> members) {
        this.level = level;
        this.members = List.copyOf(members);
        this.memberSet = Set.copyOf(members);
    }

    static MercuryFluxBatteryBank create(@Nullable Level level, List<BlockPos> members) {
        return new MercuryFluxBatteryBank(level, members);
    }

    /**
     * @return the battery bank containing {@code pos}, or null if the chunk is not loaded, the block is not a
     * battery, or there is no block entity. Never loads a chunk.
     */
    public static @Nullable MercuryFluxBatteryBank find(LevelReader level, BlockPos pos) {
        if (!(level instanceof Level concreteLevel) || !concreteLevel.hasChunkAt(pos)) {
            return null;
        }
        if (!(concreteLevel.getBlockState(pos).getBlock() instanceof MercuryFluxBatteryBlock)) {
            return null;
        }
        if (concreteLevel.getBlockEntity(pos) instanceof MercuryFluxBatteryBlockEntity battery) {
            return battery.getBank();
        }
        return null;
    }

    /**
     * Convenience API for machines that only need a {@link MercuryFluxHandler} view of the bank at {@code pos}.
     */
    public static @Nullable MercuryFluxHandler getHandler(LevelReader level, BlockPos pos) {
        return find(level, pos);
    }

    /**
     * Discovers the bank for the battery block at {@code origin}. Never loads chunks.
     */
    static MercuryFluxBatteryBank discover(Level level, BlockPos origin) {
        List<BlockPos> component = collectComponent(level, origin, MercuryFluxBatteryBlockEntity.MAX_BANK_SIZE);
        if (component == null) {
            // Oversized component: defined behaviour is that no bank forms, every battery works alone.
            return new MercuryFluxBatteryBank(level, List.of(origin));
        }
        return new MercuryFluxBatteryBank(level, component);
    }

    static MercuryFluxBatteryBank discoverEmpty(BlockPos origin) {
        return new MercuryFluxBatteryBank(null, List.of(origin));
    }

    /**
     * Collects a connected battery component starting at {@code origin}.
     *
     * @return sorted loaded member positions, or null if the component is larger than {@code maxSize}
     */
    private static @Nullable List<BlockPos> collectComponent(LevelReader level, BlockPos origin, int maxSize) {
        if (!level.hasChunkAt(origin) || !isBattery(level.getBlockState(origin))) {
            return List.of(origin);
        }
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        visited.add(origin);
        queue.add(origin);
        List<BlockPos> result = new ArrayList<>();
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            result.add(pos);
            if (result.size() > maxSize) {
                return null;
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (!level.hasChunkAt(next)) {
                    continue;
                }
                if (!visited.add(next)) {
                    continue;
                }
                if (isBattery(level.getBlockState(next))) {
                    queue.add(next);
                }
            }
        }
        result.sort(Comparator.naturalOrder());
        return result;
    }

    private static boolean isBattery(BlockState state) {
        return state.getBlock() instanceof MercuryFluxBatteryBlock;
    }

    /**
     * Invalidates the cached bank view of every loaded battery in the component(s) touching {@code changed}.
     * Call after a battery is placed or removed, or when a battery block entity loads. Never loads chunks.
     */
    public static void invalidateAround(Level level, BlockPos changed) {
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<BlockPos> seeds = new ArrayList<>(7);
        seeds.add(changed);
        for (Direction direction : Direction.values()) {
            seeds.add(changed.relative(direction));
        }
        for (BlockPos seed : seeds) {
            if (!level.hasChunkAt(seed) || !isBattery(level.getBlockState(seed))) {
                continue;
            }
            if (visited.add(seed)) {
                queue.add(seed);
            }
        }
        // Safety cap: invalidation is only a cache clear, and oversized components are not merged anyway.
        int limit = MercuryFluxBatteryBlockEntity.MAX_BANK_SIZE * 4;
        while (!queue.isEmpty() && visited.size() <= limit) {
            BlockPos pos = queue.poll();
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof MercuryFluxBatteryBlockEntity battery) {
                battery.invalidateBank();
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (level.hasChunkAt(next) && isBattery(level.getBlockState(next)) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        if (level.hasChunkAt(changed) && level.getBlockEntity(changed) instanceof MercuryFluxBatteryBlockEntity battery) {
            battery.invalidateBank();
        }
    }

    public @Nullable Level getLevel() {
        return this.level;
    }

    public List<BlockPos> getMemberPositions() {
        return this.members;
    }

    public int getDeclaredBlockCount() {
        return this.members.size();
    }

    public boolean contains(BlockPos pos) {
        return this.memberSet.contains(pos);
    }

    private List<MercuryFluxBatteryBlockEntity> loadedMembers() {
        if (this.level == null) {
            return List.of();
        }
        List<MercuryFluxBatteryBlockEntity> result = new ArrayList<>(this.members.size());
        for (BlockPos pos : this.members) {
            if (!this.level.hasChunkAt(pos)) {
                continue;
            }
            if (!isBattery(this.level.getBlockState(pos))) {
                continue;
            }
            if (this.level.getBlockEntity(pos) instanceof MercuryFluxBatteryBlockEntity battery) {
                result.add(battery);
            }
        }
        return result;
    }

    /**
     * @return the number of currently loaded blocks in this bank
     */
    public int getBlockCount() {
        return this.loadedMembers().size();
    }

    @Override
    public long getAmountAsLong() {
        long total = 0;
        for (MercuryFluxBatteryBlockEntity member : this.loadedMembers()) {
            total += Math.max(0L, member.getStoredFlux());
        }
        return total;
    }

    @Override
    public long getCapacityAsLong() {
        return (long) this.loadedMembers().size() * MercuryFluxBatteryBlockEntity.CAPACITY;
    }

    public float getFillFraction() {
        long capacity = this.getCapacityAsLong();
        return capacity <= 0 ? 0.0F : (float) Math.clamp((double) this.getAmountAsLong() / capacity, 0.0, 1.0);
    }

    /**
     * @return the lowest loaded member position, or null if none is loaded
     */
    public @Nullable BlockPos getLeaderPos() {
        if (this.cachedLeader != null && this.isLeaderCandidateLoaded(this.cachedLeader)) {
            return this.cachedLeader;
        }
        BlockPos leader = null;
        for (BlockPos pos : this.members) {
            if (!this.isLeaderCandidateLoaded(pos)) {
                continue;
            }
            if (leader == null || pos.compareTo(leader) < 0) {
                leader = pos;
            }
        }
        this.cachedLeader = leader;
        return leader;
    }

    private boolean isLeaderCandidateLoaded(BlockPos pos) {
        if (this.level == null || !this.level.hasChunkAt(pos)) {
            return false;
        }
        return isBattery(this.level.getBlockState(pos)) && this.level.getBlockEntity(pos) instanceof MercuryFluxBatteryBlockEntity;
    }

    /**
     * @return true if {@code pos} is the one block of this bank that runs the shared push pass and refresh
     */
    public boolean isLeader(BlockPos pos) {
        return pos.equals(this.getLeaderPos());
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (amount <= 0) {
            return 0;
        }
        List<MercuryFluxBatteryBlockEntity> members = this.loadedMembers();
        if (members.isEmpty()) {
            return 0;
        }
        long[] shares = new long[members.size()];
        for (int i = 0; i < shares.length; i++) {
            shares[i] = members.get(i).getStoredFlux();
        }
        int inserted = MercuryFluxBatteryFluxMath.insert(shares, MercuryFluxBatteryBlockEntity.CAPACITY, amount);
        if (inserted <= 0) {
            return 0;
        }
        for (int i = 0; i < shares.length; i++) {
            members.get(i).applyShareFromBank(shares[i], transaction);
        }
        return inserted;
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (amount <= 0) {
            return 0;
        }
        List<MercuryFluxBatteryBlockEntity> members = this.loadedMembers();
        if (members.isEmpty()) {
            return 0;
        }
        long[] shares = new long[members.size()];
        for (int i = 0; i < shares.length; i++) {
            shares[i] = members.get(i).getStoredFlux();
        }
        int extracted = MercuryFluxBatteryFluxMath.extract(shares, amount);
        if (extracted <= 0) {
            return 0;
        }
        for (int i = 0; i < shares.length; i++) {
            members.get(i).applyShareFromBank(shares[i], transaction);
        }
        return extracted;
    }

    /**
     * Runs the single push pass for this bank. Must only be called by the {@link #isLeader(BlockPos) leader}.
     * Internal faces between members are skipped, and battery or capacitor neighbours are never transfer targets,
     * so banks cannot push flux back and forth between each other or with the legacy capacitor.
     */
    void pushFlux() {
        List<MercuryFluxBatteryBlockEntity> members = this.loadedMembers();
        if (members.isEmpty() || this.level == null) {
            return;
        }
        List<Target> targets = new ArrayList<>();
        for (MercuryFluxBatteryBlockEntity member : members) {
            if (!member.isEnabled()) {
                continue;
            }
            BlockPos memberPos = member.getBlockPos();
            for (Direction direction : Direction.values()) {
                SideMode mode = member.getSideMode(direction);
                if (mode != SideMode.OUTPUT && mode != SideMode.BOTH) {
                    continue;
                }
                BlockPos targetPos = memberPos.relative(direction);
                if (!this.level.hasChunkAt(targetPos)) {
                    continue;
                }
                BlockState targetState = this.level.getBlockState(targetPos);
                if (targetState.getBlock() instanceof MercuryFluxBatteryBlock
                        || targetState.getBlock() instanceof MercuryCapacitorBlock) {
                    // Face between bank members is internal; any storage neighbour is never a transfer target.
                    continue;
                }
                MercuryFluxHandler handler = this.level.getCapability(
                        CapabilityRegistry.MERCURY_FLUX_HANDLER,
                        targetPos,
                        targetState,
                        null,
                        direction.getOpposite()
                );
                if (handler == null) {
                    continue;
                }
                if (handler instanceof MercuryFluxBatteryBank || handler instanceof SideBankHandler) {
                    continue;
                }
                targets.add(new Target(targetPos, direction, handler));
            }
        }
        if (targets.isEmpty()) {
            return;
        }

        long perFacePass = MercuryFluxBatteryBlockEntity.PUSH_RATE_PER_FACE_PER_PASS;
        long available = this.getAmountAsLong();
        long totalToPush = Math.min(available, perFacePass * targets.size());
        if (totalToPush <= 0) {
            return;
        }
        long perTarget = totalToPush / targets.size();
        long remainder = totalToPush % targets.size();
        for (int i = 0; i < targets.size(); i++) {
            long amountLong = perTarget + (i < remainder ? 1 : 0);
            if (amountLong <= 0) {
                continue;
            }
            int amount = (int) Math.min(amountLong, Integer.MAX_VALUE);
            Target target = targets.get(i);
            try (Transaction tx = Transaction.openRoot()) {
                int extracted = this.extract(amount, tx);
                if (extracted <= 0) {
                    continue;
                }
                int inserted = target.handler().insert(extracted, tx);
                if (inserted <= 0) {
                    continue;
                }
                int refund = extracted - inserted;
                if (refund > 0) {
                    int refunded = this.insert(refund, tx);
                    if (refunded != refund) {
                        continue;
                    }
                }
                tx.commit();
            }
        }
    }

    /**
     * Recomputes the bank fill, updates member block light with hysteresis and throttles member client sync.
     * Runs on the bank leader only, at a low fixed interval.
     */
    void refreshLightAndSync() {
        if (this.level == null) {
            return;
        }
        List<MercuryFluxBatteryBlockEntity> members = this.loadedMembers();
        if (members.isEmpty()) {
            return;
        }
        long amount = 0;
        for (MercuryFluxBatteryBlockEntity member : members) {
            amount += Math.max(0L, member.getStoredFlux());
        }
        long capacity = (long) members.size() * MercuryFluxBatteryBlockEntity.CAPACITY;
        float fill = capacity <= 0 ? 0.0F : (float) Math.clamp((double) amount / capacity, 0.0, 1.0);

        for (MercuryFluxBatteryBlockEntity member : members) {
            BlockState state = this.level.getBlockState(member.getBlockPos());
            if (!state.hasProperty(MercuryFluxBatteryBlock.LIGHT_LEVEL)) {
                continue;
            }
            int currentStep = state.getValue(MercuryFluxBatteryBlock.LIGHT_LEVEL);
            int newStep = MercuryFluxBatteryBlockEntity.lightStepFor(currentStep, fill);
            if (newStep != currentStep) {
                // Only the light level changes: send it to clients and let the light engine update, but skip
                // neighbour updates and shape updates of the surrounding blocks.
                this.level.setBlock(
                        member.getBlockPos(),
                        state.setValue(MercuryFluxBatteryBlock.LIGHT_LEVEL, newStep),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
                );
            }
        }

        BlockPos leaderPos = this.getLeaderPos();
        long deltaThreshold = Math.max(20L, capacity / 8192);
        boolean syncNeeded = false;
        for (MercuryFluxBatteryBlockEntity member : members) {
            boolean leader = member.getBlockPos().equals(leaderPos);
            boolean membershipChanged = member.getSyncedBankCapacity() != capacity
                    || member.getSyncedBankBlocks() != members.size()
                    || member.isSyncedBankLeader() != leader
                    || member.getSyncedBankAmount() < 0;
            long amountDelta = Math.abs(member.getSyncedBankAmount() - amount);
            if (membershipChanged || amountDelta >= deltaThreshold) {
                syncNeeded = true;
            }
        }
        if (!syncNeeded) {
            return;
        }
        // Keep every member's synced state current so that its own chunk data or fallback packet carries the bank
        // state. The leader then sends one update for the bank; members whose chunks are tracked without the leader
        // chunk receive one targeted member packet each.
        MercuryFluxBatteryBlockEntity leader = null;
        for (MercuryFluxBatteryBlockEntity member : members) {
            boolean isLeader = member.getBlockPos().equals(leaderPos);
            member.applySyncedBankState(amount, capacity, members.size(), isLeader);
            if (isLeader) {
                leader = member;
            }
        }
        if (leader != null) {
            leader.sendBlockUpdated();
            if (this.level instanceof ServerLevel serverLevel) {
                leader.sendUpdateToNonLeaderTrackers(serverLevel);
            }
        }
    }

    private record Target(BlockPos pos, Direction side, MercuryFluxHandler handler) {
    }

    /**
     * Marker for side/access wrappers around a battery block, used to reject battery-to-battery transfers.
     */
    interface SideBankHandler extends MercuryFluxHandler {
    }
}
