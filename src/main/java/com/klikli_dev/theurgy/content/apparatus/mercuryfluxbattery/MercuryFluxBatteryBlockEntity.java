// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery;

import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.MercuryCapacitorBlock;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideMode;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBank.SideBankHandler;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideModeSetter;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.util.NetworkTagHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A single mercury flux battery block. Each block persists only its own share; face-adjacent batteries form a
 * {@link MercuryFluxBatteryBank} that aggregates the shares of its loaded members.
 * <p>
 * For renderers the block entity exposes cheap cached client data:
 * <ul>
 *     <li>{@link #getConnectionMask()}, {@link #isConnected(Direction)} and {@link #hasFaceNeighbor(Direction)} for
 *     the six face connections to adjacent batteries,</li>
 *     <li>{@link #getSyncedFillFraction()} for the bank fill fraction synced from the bank leader,</li>
 *     <li>{@link #getColumnIndex()} and {@link #getColumnHeight()} for the position inside the contiguous vertical
 *     battery column.</li>
 * </ul>
 * The column cache is invalidated when connections change. Fill updates are sent once per bank (from the
 * leader) and propagated to the other members on the client, so smooth fill display does not cost a packet per
 * member.
 */
public class MercuryFluxBatteryBlockEntity extends ApparatusPartBlockEntity implements SideModeSetter {

    /**
     * Capacity of one battery block (and therefore of each share). A bank's capacity is {@code blocks * CAPACITY}.
     */
    public static final int CAPACITY = 500_000;

    /**
     * Maximum number of blocks in one bank. Connected components larger than this are not merged; each battery in
     * such a component behaves as a single-block bank.
     */
    public static final int MAX_BANK_SIZE = 256;

    public static final int PUSH_TICK_INTERVAL = 20;
    /**
     * Average flux pushed per tick for each outer output face. A push pass happens every
     * {@link #PUSH_TICK_INTERVAL} ticks, so one pass pushes up to
     * {@link #PUSH_RATE_PER_FACE_PER_TICK} * {@link #PUSH_TICK_INTERVAL} per output face.
     */
    public static final int PUSH_RATE_PER_FACE_PER_TICK = 40;
    public static final long PUSH_RATE_PER_FACE_PER_PASS = (long) PUSH_RATE_PER_FACE_PER_TICK * PUSH_TICK_INTERVAL;

    public static final int LIGHT_STEPS = 4;
    private static final int[] LIGHT_INCREASE_PERCENT = {0, 20, 45, 75};
    private static final int[] LIGHT_DECREASE_PERCENT = {0, 15, 40, 70};

    private static final int BANK_REFRESH_INTERVAL_TICKS = 2;
    private static final Direction[] DIRECTIONS = Direction.values();

    /** Part of the remaining difference the shown fill catches up per tick. */
    private static final float DISPLAYED_FILL_SPEED = 0.12F;
    private static final float SPARK_FILL = 0.8F;
    /** Average time between two sparks of a bank. */
    private static final int SPARK_INTERVAL_TICKS = 50;

    private long storedFlux;
    private final FluxShareJournal shareJournal = new FluxShareJournal();

    private final Map<Direction, SideMode> sideModes = new EnumMap<>(Direction.class);
    private final Map<Direction, SideBankHandler> sideAwareStorages = new EnumMap<>(Direction.class);
    private final BankAccessHandler bankAccessHandler = new BankAccessHandler();

    @Nullable
    private MercuryFluxBatteryBank cachedBank;
    private int ticksSinceBankRefresh;

    /**
     * Bank state synced to the client for rendering and particles. Not persisted: it is derived from the shares.
     */
    private long syncedBankAmount;
    private long syncedBankCapacity = CAPACITY;
    private int syncedBankBlocks = 1;
    private boolean syncedBankLeader;

    /**
     * Cached client-side render data. Invalidated on neighbour changes and on bank invalidation.
     */
    private int cachedColumnIndex = -1;
    private int cachedColumnHeight = -1;
    private int cachedFaceConnectionMask = -1;

    /**
     * Client only: the fill as it is shown, which follows the synced fill smoothly. Negative until the first tick.
     */
    private float displayedFill = -1.0F;
    private float previousDisplayedFill = -1.0F;

    /**
     * Compatibility view used by callers/tests. Reads the whole bank; {@link #set(int)} sets this block's share.
     */
    public final MercuryFluxBatteryHandler mercuryFluxHandler = new MercuryFluxBatteryHandler();

    public MercuryFluxBatteryBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.MERCURY_FLUX_BATTERY.get(), pos, state);

        for (Direction direction : Direction.values()) {
            this.sideAwareStorages.put(direction, new SideAwareMercuryFluxHandler(direction));
        }

        // Default: TOP and BOTTOM are BOTH (allow receivers and transmitters), horizontal sides are INPUT (receive flux)
        this.sideModes.put(Direction.UP, SideMode.BOTH);
        this.sideModes.put(Direction.DOWN, SideMode.BOTH);
        this.sideModes.put(Direction.NORTH, SideMode.INPUT);
        this.sideModes.put(Direction.SOUTH, SideMode.INPUT);
        this.sideModes.put(Direction.EAST, SideMode.INPUT);
        this.sideModes.put(Direction.WEST, SideMode.INPUT);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.MERCURY_FLUX_BATTERY;
    }

    // ---------------------------------------------------------------------
    // Own share and transaction safety
    // ---------------------------------------------------------------------

    /**
     * @return this block's own persisted share, at most {@link #CAPACITY}
     */
    public long getStoredFlux() {
        return this.storedFlux;
    }

    private void setStoredFluxRaw(long value) {
        this.storedFlux = Math.clamp(value, 0L, CAPACITY);
    }

    /**
     * Applies a new share value inside an open transaction. The journal restores the old value on rollback and
     * fires {@link #onShareChanged(long)} only when the root transaction commits.
     */
    void applyShareFromBank(long newValue, TransactionContext transaction) {
        long clamped = Math.clamp(newValue, 0L, CAPACITY);
        if (clamped == this.storedFlux) {
            return;
        }
        this.shareJournal.updateSnapshots(transaction);
        this.storedFlux = clamped;
    }

    /**
     * Sets this block's share directly, outside a transaction (used for item component loading and test setup).
     */
    public void setStoredFlux(int amount) {
        TransferPreconditions.checkNonNegative(amount);
        long clamped = Math.clamp(amount, 0, CAPACITY);
        long previous = this.storedFlux;
        if (previous == clamped) {
            return;
        }
        this.setStoredFluxRaw(clamped);
        this.onShareChanged(previous);
    }

    private void onShareChanged(long previousAmount) {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        this.setChanged();
        this.ticksSinceBankRefresh = BANK_REFRESH_INTERVAL_TICKS;
    }

    private class FluxShareJournal extends SnapshotJournal<Long> {
        @Override
        protected Long createSnapshot() {
            return MercuryFluxBatteryBlockEntity.this.storedFlux;
        }

        @Override
        protected void revertToSnapshot(Long snapshot) {
            MercuryFluxBatteryBlockEntity.this.setStoredFluxRaw(snapshot);
        }

        @Override
        protected void onRootCommit(Long originalState) {
            if (originalState != MercuryFluxBatteryBlockEntity.this.storedFlux) {
                MercuryFluxBatteryBlockEntity.this.onShareChanged(originalState);
            }
        }
    }

    // ---------------------------------------------------------------------
    // Bank view
    // ---------------------------------------------------------------------

    /**
     * @return the cached bank view for this block. Cache is invalidated when the component changes or the block
     * entity loads. Never loads chunks.
     */
    public MercuryFluxBatteryBank getBank() {
        if (this.level == null) {
            return MercuryFluxBatteryBank.discoverEmpty(this.worldPosition);
        }
        if (this.cachedBank == null) {
            this.cachedBank = MercuryFluxBatteryBank.discover(this.level, this.worldPosition);
        }
        return this.cachedBank;
    }

    void invalidateBank() {
        this.cachedBank = null;
        this.invalidateRenderCache();
    }

    public long getBankStoredFlux() {
        if (this.level == null) {
            return this.storedFlux;
        }
        return this.getBank().getAmountAsLong();
    }

    public long getBankCapacity() {
        if (this.level == null) {
            return CAPACITY;
        }
        return this.getBank().getCapacityAsLong();
    }

    public int getBankBlockCount() {
        if (this.level == null) {
            return 1;
        }
        return this.getBank().getBlockCount();
    }

    public long getSyncedBankAmount() {
        return this.syncedBankAmount;
    }

    public long getSyncedBankCapacity() {
        return this.syncedBankCapacity;
    }

    public int getSyncedBankBlocks() {
        return this.syncedBankBlocks;
    }

    public boolean isSyncedBankLeader() {
        return this.syncedBankLeader;
    }

    /**
     * Fill fraction {@code 0..1} synced from the bank leader for renderers and particles.
     */
    public float getSyncedFillFraction() {
        if (this.syncedBankCapacity <= 0) {
            return 0.0F;
        }
        return (float) Math.clamp((double) this.syncedBankAmount / this.syncedBankCapacity, 0.0D, 1.0D);
    }

    /**
     * Fill fraction {@code 0..1} for renderers, eased towards {@link #getSyncedFillFraction()} on the client.
     */
    public float getDisplayedFill(float partialTick) {
        return this.displayedFill < 0.0F
                ? this.getSyncedFillFraction()
                : Mth.lerp(partialTick, this.previousDisplayedFill, this.displayedFill);
    }

    void applySyncedBankState(long amount, long capacity, int blocks, boolean leader) {
        this.syncedBankAmount = amount;
        this.syncedBankCapacity = capacity;
        this.syncedBankBlocks = blocks;
        this.syncedBankLeader = leader;
    }

    /**
     * Applies synced bank state on the client without sending another update.
     */
    private void applySyncedBankStateClient(long amount, long capacity, int blocks, boolean leader) {
        this.syncedBankAmount = amount;
        this.syncedBankCapacity = capacity;
        this.syncedBankBlocks = blocks;
        this.syncedBankLeader = leader;
    }

    private int insertIntoBank(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (this.level == null) {
            long[] share = {this.storedFlux};
            int inserted = MercuryFluxBatteryFluxMath.insert(share, CAPACITY, amount);
            if (inserted > 0) {
                this.applyShareFromBank(share[0], transaction);
            }
            return inserted;
        }
        return this.getBank().insert(amount, transaction);
    }

    private int extractFromBank(int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (this.level == null) {
            long[] share = {this.storedFlux};
            int extracted = MercuryFluxBatteryFluxMath.extract(share, amount);
            if (extracted > 0) {
                this.applyShareFromBank(share[0], transaction);
            }
            return extracted;
        }
        return this.getBank().extract(amount, transaction);
    }

    // ---------------------------------------------------------------------
    // Side configuration and capabilities
    // ---------------------------------------------------------------------

    @Override
    public SideMode getSideMode(Direction direction) {
        return this.sideModes.getOrDefault(direction, SideMode.NONE);
    }

    @Override
    public void setSideMode(Direction direction, SideMode mode) {
        if (this.sideModes.get(direction) == mode) {
            return;
        }
        this.sideModes.put(direction, mode);
        this.setChanged();
        this.sendBlockUpdated();
    }

    @Override
    public SideMode cycleSideMode(Direction direction) {
        SideMode current = this.getSideMode(direction);
        SideMode next = switch (current) {
            case NONE -> SideMode.INPUT;
            case INPUT -> SideMode.OUTPUT;
            case OUTPUT -> SideMode.BOTH;
            case BOTH -> SideMode.NONE;
        };
        this.setSideMode(direction, next);
        return next;
    }

    public boolean isEnabled() {
        return this.getBlockState().hasProperty(BlockStateProperties.ENABLED)
                && this.getBlockState().getValue(BlockStateProperties.ENABLED);
    }

    /**
     * @return true if the face towards {@code side} touches another battery block. Such faces are internal to a bank
     * (or between oversized separate banks) and neither push nor receive.
     */
    public boolean isInternalFace(Direction side) {
        if (this.level == null) {
            return false;
        }
        BlockPos neighbour = this.worldPosition.relative(side);
        if (!this.level.hasChunkAt(neighbour)) {
            return false;
        }
        return this.level.getBlockState(neighbour).getBlock() instanceof MercuryFluxBatteryBlock;
    }

    /**
     * @return true if the face towards {@code side} touches the legacy single-block capacitor. From the battery's
     * side such a face is inert, so a battery and a capacitor beside each other can never pass flux back and forth.
     */
    public boolean isCapacitorIsolatedFace(Direction side) {
        if (this.level == null) {
            return false;
        }
        BlockPos neighbour = this.worldPosition.relative(side);
        if (!this.level.hasChunkAt(neighbour)) {
            return false;
        }
        return this.level.getBlockState(neighbour).getBlock() instanceof MercuryCapacitorBlock;
    }

    /**
     * @param side the face being accessed, or null for unrestricted block access (e.g. HUD/probes)
     */
    public MercuryFluxHandler getMercuryFluxHandler(@Nullable Direction side) {
        if (side == null) {
            return this.bankAccessHandler;
        }
        return this.sideAwareStorages.getOrDefault(side, this.bankAccessHandler);
    }

    private class BankAccessHandler implements SideBankHandler {
        @Override
        public int insert(int amount, TransactionContext transaction) {
            if (!MercuryFluxBatteryBlockEntity.this.isEnabled()) {
                return 0;
            }
            return MercuryFluxBatteryBlockEntity.this.insertIntoBank(amount, transaction);
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            if (!MercuryFluxBatteryBlockEntity.this.isEnabled()) {
                return 0;
            }
            return MercuryFluxBatteryBlockEntity.this.extractFromBank(amount, transaction);
        }

        @Override
        public long getAmountAsLong() {
            return MercuryFluxBatteryBlockEntity.this.getBankStoredFlux();
        }

        @Override
        public long getCapacityAsLong() {
            return MercuryFluxBatteryBlockEntity.this.getBankCapacity();
        }
    }

    private class SideAwareMercuryFluxHandler implements SideBankHandler {
        private final Direction side;

        private SideAwareMercuryFluxHandler(Direction side) {
            this.side = side;
        }

        private boolean faceBlocked() {
            return !MercuryFluxBatteryBlockEntity.this.isEnabled()
                    || MercuryFluxBatteryBlockEntity.this.isInternalFace(this.side)
                    || MercuryFluxBatteryBlockEntity.this.isCapacitorIsolatedFace(this.side);
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            if (this.faceBlocked()) {
                return 0;
            }
            SideMode mode = MercuryFluxBatteryBlockEntity.this.getSideMode(this.side);
            if (mode != SideMode.INPUT && mode != SideMode.BOTH) {
                return 0;
            }
            return MercuryFluxBatteryBlockEntity.this.insertIntoBank(amount, transaction);
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            if (this.faceBlocked()) {
                return 0;
            }
            SideMode mode = MercuryFluxBatteryBlockEntity.this.getSideMode(this.side);
            if (mode != SideMode.OUTPUT && mode != SideMode.BOTH) {
                return 0;
            }
            return MercuryFluxBatteryBlockEntity.this.extractFromBank(amount, transaction);
        }

        @Override
        public long getAmountAsLong() {
            return MercuryFluxBatteryBlockEntity.this.getBankStoredFlux();
        }

        @Override
        public long getCapacityAsLong() {
            return MercuryFluxBatteryBlockEntity.this.getBankCapacity();
        }
    }

    /**
     * Compatibility handler exposed as {@link #mercuryFluxHandler}. It behaves as unrestricted access to the bank.
     */
    public class MercuryFluxBatteryHandler implements MercuryFluxHandler {
        @Override
        public long getAmountAsLong() {
            return MercuryFluxBatteryBlockEntity.this.getBankStoredFlux();
        }

        @Override
        public long getCapacityAsLong() {
            return MercuryFluxBatteryBlockEntity.this.getBankCapacity();
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            return MercuryFluxBatteryBlockEntity.this.insertIntoBank(amount, transaction);
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            return MercuryFluxBatteryBlockEntity.this.extractFromBank(amount, transaction);
        }

        /**
         * Sets this block's own share. When the block stands alone this is the bank total; in a bank it changes only
         * this block's share, leaving the other members untouched.
         */
        public void set(int amount) {
            MercuryFluxBatteryBlockEntity.this.setStoredFlux(amount);
        }
    }

    // ---------------------------------------------------------------------
    // Light levels with hysteresis
    // ---------------------------------------------------------------------

    /**
     * Maps the current light step and a fill fraction to the new light step, with separate increase/decrease
     * thresholds so small fluctuations around a threshold do not trigger repeated relighting.
     */
    public static int lightStepFor(int currentStep, float fillFraction) {
        int step = Math.clamp(currentStep, 0, LIGHT_STEPS - 1);
        float percent = Math.clamp(fillFraction, 0.0F, 1.0F) * 100.0F;
        while (step < LIGHT_STEPS - 1 && percent >= LIGHT_INCREASE_PERCENT[step + 1]) {
            step++;
        }
        while (step > 0 && percent < LIGHT_DECREASE_PERCENT[step]) {
            step--;
        }
        return step;
    }

    // ---------------------------------------------------------------------
    // Client renderer access (cached, invalidated on neighbour changes)
    // ---------------------------------------------------------------------

    /**
     * Bit per direction ({@code 1 << direction.get3DDataValue()}) that has a face-adjacent battery, taken from the
     * block state, so it always agrees with the visible model.
     */
    public int getConnectionMask() {
        return connectionMask(this.stateInLevel());
    }

    /**
     * @return true if the face towards {@code direction} touches another battery
     */
    public boolean isConnected(Direction direction) {
        return isLinked(this.stateInLevel(), direction);
    }

    /**
     * While a battery is being placed on the server it updates its own state, and the block entity is left with a copy of
     * the state from before. The level always has the current one.
     */
    private BlockState stateInLevel() {
        return this.level == null ? this.getBlockState() : this.level.getBlockState(this.worldPosition);
    }

    private static int connectionMask(BlockState state) {
        int mask = 0;
        for (Direction direction : DIRECTIONS) {
            if (isLinked(state, direction)) {
                mask |= 1 << direction.get3DDataValue();
            }
        }
        return mask;
    }

    private static boolean isLinked(BlockState state, Direction direction) {
        return state.getBlock() instanceof MercuryFluxBatteryBlock
                && state.getValue(MercuryFluxBatteryBlock.PROPERTY_BY_DIRECTION.get(direction));
    }

    /**
     * The client is not told about neighbour changes, only about the new state they cause. The other blocks of the column
     * do not change at all, so they have to be refreshed from here.
     */
    @Override
    public void setBlockState(BlockState state) {
        boolean relinked = connectionMask(this.getBlockState()) != connectionMask(state);
        super.setBlockState(state);
        if (relinked) {
            this.invalidateRenderCache();
            if (this.level != null && this.level.isClientSide()) {
                MercuryFluxBatteryBank.invalidateAround(this.level, this.worldPosition);
            }
        }
    }

    public boolean hasFaceNeighbor(Direction direction) {
        return this.isConnected(direction);
    }

    /**
     * @return 0-based index of this block inside its contiguous vertical column of batteries
     */
    public int getColumnIndex() {
        this.ensureColumnCache();
        return this.cachedColumnIndex;
    }

    /**
     * @return number of batteries in the contiguous vertical column containing this block
     */
    public int getColumnHeight() {
        this.ensureColumnCache();
        return this.cachedColumnHeight;
    }

    private void ensureColumnCache() {
        if (this.cachedColumnIndex >= 0) {
            return;
        }
        if (this.level == null) {
            this.cachedColumnIndex = 0;
            this.cachedColumnHeight = 1;
            return;
        }
        int below = this.countLinked(this.level, Direction.DOWN);
        int above = this.countLinked(this.level, Direction.UP);
        this.cachedColumnIndex = below;
        this.cachedColumnHeight = below + above + 1;
    }

    private int countLinked(Level level, Direction direction) {
        int count = 0;
        BlockPos cursor = this.worldPosition;
        BlockState state = this.stateInLevel();
        while (isLinked(state, direction)) {
            cursor = cursor.relative(direction);
            state = level.getBlockState(cursor);
            if (!(state.getBlock() instanceof MercuryFluxBatteryBlock)) {
                break;
            }
            count++;
        }
        return count;
    }

    /**
     * Invalidates the cached column bounds. Called on neighbour changes and placement/removal.
     */
    public void invalidateRenderCache() {
        this.cachedColumnIndex = -1;
        this.cachedColumnHeight = -1;
    }

    /**
     * Client-side: returns true if the connection type of any face changed since the last call, so the chunk
     * has to be re-meshed for the dynamic face model.
     */
    public boolean hasClientConnectionsChanged(Level level, BlockPos pos, BlockState state) {
        int mask = MercuryFluxBatteryConnections.connectionMask(level, pos, state);
        if (mask == this.cachedFaceConnectionMask) {
            return false;
        }
        this.cachedFaceConnectionMask = mask;
        return true;
    }

    // ---------------------------------------------------------------------
    // Persistence and networking
    // ---------------------------------------------------------------------

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        return NetworkTagHelper.write(pRegistries, this::writeNetwork);
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        this.readNetwork(input);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ValueInput input) {
        this.readNetwork(input);
    }

    public void readNetwork(ValueInput input) {
        this.syncedBankAmount = input.getLongOr("bankAmount", this.syncedBankAmount);
        this.syncedBankCapacity = input.getLongOr("bankCapacity", this.syncedBankCapacity);
        this.syncedBankBlocks = input.getIntOr("bankBlocks", this.syncedBankBlocks);
        this.syncedBankLeader = input.getBooleanOr("bankLeader", this.syncedBankLeader);

        input.child("sideModes").ifPresent(child -> {
            for (Direction direction : Direction.values()) {
                int modeOrdinal = child.getInt(direction.name()).orElse(0);
                int safeOrdinal = Math.clamp(modeOrdinal, 0, SideMode.values().length - 1);
                this.sideModes.put(direction, SideMode.values()[safeOrdinal]);
            }
        });
        if (this.level != null && this.level.isClientSide()) {
            this.propagateClientSync();
        }
    }

    public void writeNetwork(ValueOutput output) {
        output.putLong("bankAmount", this.syncedBankAmount);
        output.putLong("bankCapacity", this.syncedBankCapacity);
        output.putInt("bankBlocks", this.syncedBankBlocks);
        output.putBoolean("bankLeader", this.syncedBankLeader);

        ValueOutput sideModesOutput = output.child("sideModes");
        for (Direction direction : Direction.values()) {
            SideMode mode = this.sideModes.getOrDefault(direction, SideMode.NONE);
            sideModesOutput.putInt(direction.name(), mode.ordinal());
        }
    }

    /**
     * Copies the leader's synced bank state to the other loaded members of the same client-side battery component.
     * This keeps all members' fill display up to date without sending a packet per member.
     */
    private void propagateClientSync() {
        if (this.level == null || !this.level.isClientSide()) {
            return;
        }
        MercuryFluxBatteryBank bank = this.getBank();
        BlockPos leaderPos = bank.getLeaderPos();
        long amount = this.getSyncedBankAmount();
        long capacity = this.getSyncedBankCapacity();
        int blocks = this.getSyncedBankBlocks();
        for (BlockPos pos : bank.getMemberPositions()) {
            if (this.level.getBlockEntity(pos) instanceof MercuryFluxBatteryBlockEntity member && member != this) {
                member.applySyncedBankStateClient(amount, capacity, blocks, pos.equals(leaderPos));
            }
        }
    }

    public void sendBlockUpdated() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Sends one update to every player who tracks a member chunk of this bank but not the leader chunk. The leader's
     * normal block update only reaches players tracking the leader chunk; the member packet carries the same bank
     * state and updates the whole client-side bank through {@link #propagateClientSync()}.
     */
    void sendUpdateToNonLeaderTrackers(ServerLevel serverLevel) {
        ChunkMap chunkMap = serverLevel.getChunkSource().chunkMap;
        int leaderChunkX = this.worldPosition.getX() >> 4;
        int leaderChunkZ = this.worldPosition.getZ() >> 4;
        List<BlockPos> members = this.getBank().getMemberPositions();
        for (ServerPlayer player : serverLevel.players()) {
            if (chunkMap.isChunkTracked(player, leaderChunkX, leaderChunkZ)) {
                continue; // The leader's block update reaches this player.
            }
            for (BlockPos memberPos : members) {
                if (!chunkMap.isChunkTracked(player, memberPos.getX() >> 4, memberPos.getZ() >> 4)) {
                    continue;
                }
                if (serverLevel.getBlockEntity(memberPos) instanceof MercuryFluxBatteryBlockEntity member
                        && member != this) {
                    Packet<ClientGamePacketListener> packet = member.getUpdatePacket();
                    if (packet != null) {
                        player.connection.send(packet);
                    }
                }
                break;
            }
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        this.invalidateRenderCache();
        if (this.level != null) {
            MercuryFluxBatteryBank.invalidateAround(this.level, this.getBlockPos());
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        this.invalidateBank();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        this.invalidateBank();
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput fluxOutput = output.child("mercuryFluxHandler");
        fluxOutput.putInt("energy", (int) this.storedFlux);
        if (fluxOutput.isEmpty()) {
            output.discard("mercuryFluxHandler");
        }
        this.writeSideModes(output);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("mercuryFluxHandler").ifPresent(value -> {
            long energy = value.getLongOr("energy", 0L);
            this.setStoredFluxRaw(energy);
        });
        input.child("sideModes").ifPresent(child -> {
            for (Direction direction : Direction.values()) {
                int modeOrdinal = child.getInt(direction.name()).orElse(0);
                int safeOrdinal = Math.clamp(modeOrdinal, 0, SideMode.values().length - 1);
                this.sideModes.put(direction, SideMode.values()[safeOrdinal]);
            }
        });
        this.invalidateBank();
        this.syncedBankAmount = this.storedFlux;
        this.syncedBankCapacity = CAPACITY;
        this.syncedBankBlocks = 1;
        this.syncedBankLeader = false;
    }

    private void writeSideModes(ValueOutput output) {
        ValueOutput sideModesOutput = output.child("sideModes");
        for (Direction direction : Direction.values()) {
            SideMode mode = this.sideModes.getOrDefault(direction, SideMode.NONE);
            sideModesOutput.putInt(direction.name(), mode.ordinal());
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter pComponentInput) {
        super.applyImplicitComponents(pComponentInput);
        Integer stored = pComponentInput.get(DataComponentRegistry.MERCURY_FLUX_STORAGE.get());
        if (stored != null) {
            this.setStoredFluxRaw(stored);
            this.syncedBankAmount = this.storedFlux;
            this.syncedBankCapacity = CAPACITY;
            this.syncedBankBlocks = 1;
            this.syncedBankLeader = false;
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder pComponents) {
        super.collectImplicitComponents(pComponents);
        pComponents.set(DataComponentRegistry.MERCURY_FLUX_STORAGE, (int) this.storedFlux);
    }

    // ---------------------------------------------------------------------
    // Ticking
    // ---------------------------------------------------------------------

    public void tickServer() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        MercuryFluxBatteryBank bank = this.getBank();
        if (!bank.isLeader(this.worldPosition)) {
            return;
        }
        if (this.ticksSinceBankRefresh >= BANK_REFRESH_INTERVAL_TICKS) {
            this.ticksSinceBankRefresh = 0;
            bank.refreshLightAndSync();
        } else {
            this.ticksSinceBankRefresh++;
        }
        if (this.level.getGameTime() % PUSH_TICK_INTERVAL == 0) {
            bank.pushFlux();
        }
    }

    public void tickClient() {
        if (this.level == null) {
            return;
        }
        this.tickDisplayedFill();
        this.tickSparks(this.level);
    }

    private void tickDisplayedFill() {
        if (this.displayedFill < 0.0F) {
            // A battery that joins a bank starts with what its neighbours show, so all of them stay in step.
            this.displayedFill = this.neighbourDisplayedFill();
        }
        this.previousDisplayedFill = this.displayedFill;
        float target = this.getSyncedFillFraction();
        float next = Mth.lerp(DISPLAYED_FILL_SPEED, this.displayedFill, target);
        this.displayedFill = Math.abs(next - target) < 1.0E-4F ? target : next;
    }

    private float neighbourDisplayedFill() {
        for (Direction direction : Direction.values()) {
            if (this.isConnected(direction)
                    && this.level.getBlockEntity(this.worldPosition.relative(direction)) instanceof MercuryFluxBatteryBlockEntity neighbour
                    && neighbour.displayedFill >= 0.0F) {
                return neighbour.displayedFill;
            }
        }
        return this.getSyncedFillFraction();
    }

    /**
     * Now and then a spark jumps off a bulb of a highly charged battery. Large banks do not spark more often than small
     * ones. The game drops some or all of these particles according to the particle setting.
     */
    private void tickSparks(Level level) {
        if (this.displayedFill < SPARK_FILL || this.isConnected(Direction.UP)) {
            return;
        }
        RandomSource random = level.getRandom();
        if (random.nextInt(SPARK_INTERVAL_TICKS * Math.max(1, this.syncedBankBlocks)) != 0) {
            return;
        }
        double x = this.worldPosition.getX() + 0.5 + (random.nextBoolean() ? 0.33 : -0.33);
        double y = this.worldPosition.getY() + 0.97;
        double z = this.worldPosition.getZ() + 0.5 + (random.nextBoolean() ? 0.2 : -0.2);
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z,
                random.nextGaussian() * 0.6, 0.4 + random.nextDouble() * 0.6, random.nextGaussian() * 0.6);
    }
}
