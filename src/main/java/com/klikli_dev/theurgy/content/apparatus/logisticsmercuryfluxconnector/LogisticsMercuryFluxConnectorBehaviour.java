// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector;

import com.klikli_dev.theurgy.content.behaviour.logistics.InserterNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.LeafNodeMode;
import com.klikli_dev.theurgy.content.behaviour.logistics.MercuryFluxNetworkNode;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.content.capability.SimpleMercuryFluxHandler;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.LogisticsNetwork;
import com.klikli_dev.theurgy.logistics.MercuryFluxWirePulseSync;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A leaf node behaviour that acts as a mercury flux conduit in the logistics network.
 * <p>
 * Unlike item/fluid inserters and extractors, there is no inserter/extractor split.
 * The connector has its own internal buffer that source blocks (e.g., Mercury Catalyst) push
 * flux into. On tick, the connector forwards buffer contents to understood network sinks
 * (blocks attached to other connectors, or cabled transmitters) of the same colour.
 * <p>
 * The target list is cached and invalidated through the {@link LogisticsNetwork} change version, so the forwarding
 * pass does not rescan the whole graph every time it runs.
 */
public class LogisticsMercuryFluxConnectorBehaviour extends InserterNodeBehaviour<MercuryFluxHandler, @Nullable Direction> implements MercuryFluxNetworkNode {

    /**
     * Average flux forwarded per tick for each target. A forwarding pass happens every
     * {@link #TRANSFER_EVERY_N_TICKS} ticks, so one pass pushes up to
     * {@link #TRANSFER_RATE_PER_TARGET_PER_TICK} * {@link #TRANSFER_EVERY_N_TICKS} per target.
     */
    public static final int TRANSFER_RATE_PER_TARGET_PER_TICK = 40;
    /**
     * Kept for compatibility with older callers/tests; equals the per-target per-tick rate.
     */
    public static final int DEFAULT_TRANSFER_RATE = TRANSFER_RATE_PER_TARGET_PER_TICK;
    public static final int TRANSFER_EVERY_N_TICKS = 4;
    public static final int TRANSFER_PER_TARGET_PER_PASS = TRANSFER_RATE_PER_TARGET_PER_TICK * TRANSFER_EVERY_N_TICKS;
    public static final int BUFFER_CAPACITY = 4000;
    private static final int FLOW_GRACE_TICKS = 12;

    private final int slowTickRandomOffset = (int) (Math.random() * TRANSFER_EVERY_N_TICKS);
    private final SimpleMercuryFluxHandler buffer;
    private final Set<BlockPos> excludedTargets = new HashSet<>();

    private @Nullable LogisticsNetwork cachedNetwork;
    private long cachedNetworkVersion = -1;
    private List<CachedSink> cachedSinks = List.of();
    private long lastTransferTick = Long.MIN_VALUE;
    private int lastTransferAmount;

    public LogisticsMercuryFluxConnectorBehaviour(BlockEntity blockEntity) {
        super(blockEntity, CapabilityRegistry.MERCURY_FLUX_HANDLER);
        this.buffer = new SimpleMercuryFluxHandler(BUFFER_CAPACITY, BUFFER_CAPACITY, TRANSFER_PER_TARGET_PER_PASS);
    }

    /**
     * Returns the connector's internal flux buffer.
     * This is exposed via capability registration so source blocks can push into it.
     */
    public MercuryFluxHandler buffer() {
        return this.buffer;
    }

    @Override
    protected void onBecameEnabled() {
        super.onBecameEnabled();
        this.invalidateSinkCache();
    }

    @Override
    protected void onBecameDisabled() {
        super.onBecameDisabled();
        this.invalidateSinkCache();
    }

    private void invalidateSinkCache() {
        this.cachedNetwork = null;
        this.cachedNetworkVersion = -1;
        this.cachedSinks = List.of();
    }

    @Override
    public LeafNodeMode mode() {
        // INSERT mode so that other connectors in the network can find us as targets
        return LeafNodeMode.INSERT;
    }

    @Override
    public @Nullable Direction getTargetContext(BlockPos targetPos) {
        // The target is the block the connector is attached to.
        // FACING points toward the attached block, so the context is FACING
        // (accessing the target from the direction the connector faces).
        return this.directionOverride != null ? this.directionOverride :
                this.blockEntity.getBlockState().getValue(BlockStateProperties.FACING);
    }

    @Override
    public boolean isActiveForNetworkFlux() {
        return this.enabled() && this.blockEntity.getLevel() != null && !this.blockEntity.isRemoved();
    }

    @Override
    public List<FluxSink> networkFluxSinks() {
        if (!this.isActiveForNetworkFlux()) {
            return List.of();
        }
        List<FluxSink> sinks = new ArrayList<>();
        for (var cache : this.availableTargetCapabilities()) {
            var capability = cache.getCapability();
            if (capability != null) {
                sinks.add(new FluxSink(this.blockEntity.getBlockPos(), cache.pos(), capability));
            }
        }
        return sinks;
    }

    /**
     * Called every server tick to forward flux from this connector's buffer
     * to other connectors' or transmitters' sinks in the logistics network.
     */
    public void tickServer() {
        if (!this.enabled()) {
            return;
        }
        var level = this.blockEntity.getLevel();
        if (level == null) {
            return;
        }
        long gameTime = level.getGameTime();
        if ((this.slowTickRandomOffset + gameTime) % TRANSFER_EVERY_N_TICKS != 0) {
            return;
        }
        if (this.buffer.getAmountAsInt() <= 0) {
            this.lastTransferAmount = 0;
            return;
        }

        List<FluxSink> sinks = this.activeSinks();
        if (sinks.isEmpty()) {
            this.lastTransferAmount = 0;
            return;
        }

        int totalToPush = Math.min(this.buffer.getAmountAsInt(), TRANSFER_PER_TARGET_PER_PASS * sinks.size());
        if (totalToPush <= 0) {
            return;
        }

        int perTarget = totalToPush / sinks.size();
        int remainder = totalToPush % sinks.size();
        int movedTotal = 0;

        for (int i = 0; i < sinks.size(); i++) {
            int amount = perTarget + (i < remainder ? 1 : 0);
            if (amount <= 0) {
                continue;
            }
            FluxSink sink = sinks.get(i);
            try (Transaction tx = Transaction.openRoot()) {
                int extracted = this.buffer.extract(amount, tx);
                if (extracted <= 0) {
                    continue;
                }
                int inserted = sink.handler().insert(extracted, tx);
                if (inserted <= 0) {
                    continue;
                }
                int refund = extracted - inserted;
                if (refund > 0 && this.buffer.insert(refund, tx) != refund) {
                    continue;
                }
                tx.commit();
                movedTotal += inserted;
                MercuryFluxWirePulseSync.get().reportFlow(level, this.blockEntity.getBlockPos(), sink.nodePos());
            } catch (RuntimeException ignored) {
                //A misbehaving sink must never corrupt the buffer or abort the whole pass; the transaction rolls back.
            }
        }

        this.lastTransferTick = gameTime;
        this.lastTransferAmount = movedTotal;
    }

    /**
     * Builds the cached sink view for the current network, refreshing it only if the network object or its version
     * changed. Returns the sinks whose owning node is currently active and whose target block is not the block this
     * connector is attached to (flux must never be returned to the block it came from).
     */
    private List<FluxSink> activeSinks() {
        var network = Logistics.get().getNetwork(this.globalPos());
        if (network == null) {
            this.cachedNetwork = null;
            this.cachedNetworkVersion = -1;
            this.cachedSinks = List.of();
            return List.of();
        }

        if (network != this.cachedNetwork || network.version() != this.cachedNetworkVersion) {
            this.rebuildSinkCache(network);
        }

        List<FluxSink> active = new ArrayList<>(this.cachedSinks.size());
        for (CachedSink cached : this.cachedSinks) {
            if (cached.node().isActiveForNetworkFlux()) {
                active.add(cached.sink());
            }
        }
        return active;
    }

    private void rebuildSinkCache(LogisticsNetwork network) {
        this.cachedNetwork = network;
        this.cachedNetworkVersion = network.version();
        List<CachedSink> result = new ArrayList<>();

        this.excludedTargets.clear();
        this.excludedTargets.addAll(this.targets);
        //Also exclude the position of the block this connector is attached to if it is not in the target list yet.
        if (this.blockEntity.getLevel() != null) {
            var state = this.blockEntity.getBlockState();
            if (state.hasProperty(BlockStateProperties.FACING)) {
                this.excludedTargets.add(this.blockEntity.getBlockPos().relative(state.getValue(BlockStateProperties.FACING).getOpposite()));
            }
        }

        Set<BlockPos> seenTargets = new HashSet<>();
        var otherNodes = network.getLeafNodes(this.capabilityType(), this.colour());
        for (var other : otherNodes) {
            if (other.equals(this.globalPos())) {
                continue;
            }
            var otherNode = Logistics.get().getLeafNode(other, LeafNodeMode.INSERT, this.capabilityType());
            if (!(otherNode instanceof MercuryFluxNetworkNode fluxNode)) {
                continue;
            }
            if (!fluxNode.isActiveForNetworkFlux()) {
                continue;
            }
            for (FluxSink sink : fluxNode.networkFluxSinks()) {
                if (this.excludedTargets.contains(sink.targetPos())) {
                    continue;
                }
                if (!seenTargets.add(sink.targetPos())) {
                    continue;
                }
                result.add(new CachedSink(fluxNode, sink));
            }
        }
        this.cachedSinks = List.copyOf(result);
    }

    /**
     * @return number of currently active sinks in the cached target list; inactive sinks (for example switched-off
     * connectors or removed targets) are not counted.
     */
    public int cachedSinkCount() {
        return this.activeSinks().size();
    }

    public List<BlockPos> cachedSinkTargets() {
        return this.activeSinks().stream().map(FluxSink::targetPos).toList();
    }

    /**
     * @return flux per tick forwarded in the last pass, or 0 if the connector has been idle for a few ticks.
     */
    public int getFlowRatePerTick() {
        var level = this.blockEntity.getLevel();
        if (level == null || this.lastTransferAmount <= 0) {
            return 0;
        }
        if (level.getGameTime() - this.lastTransferTick > FLOW_GRACE_TICKS) {
            return 0;
        }
        return (int) Math.round(this.lastTransferAmount / (double) TRANSFER_EVERY_N_TICKS);
    }

    public boolean isRecentlyFlowing() {
        return this.getFlowRatePerTick() > 0;
    }

    @Override
    public void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput bufferOutput = output.child("buffer");
        this.buffer.serialize(bufferOutput);
        if (bufferOutput.isEmpty()) {
            output.discard("buffer");
        }
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.child("buffer").ifPresent(this.buffer::deserialize);
        this.invalidateSinkCache();
    }

    private record CachedSink(MercuryFluxNetworkNode node, FluxSink sink) {
    }
}
