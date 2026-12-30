// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.render.MercuryFluxTransporterClientParticles;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxBeamLineOfSight;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.behaviour.selection.SelectionBehaviour;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.content.capability.SimpleMercuryFluxHandler;
import com.klikli_dev.theurgy.content.capability.SimpleTheurgyEnergyHandler;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.util.NetworkTagHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Shared block entity of the mercury flux emitter and relay: flux and FE buffers, target selection, redstone,
 * transport ticks, beaming state, GeckoLib animation state and persistence. Wire and colour support live only on
 * the emitter.
 */
public abstract class MercuryFluxTransporterBlockEntity extends BlockEntity implements GeoBlockEntity, MercuryFluxBeamEndpoint {

    public static final int CAPACITY = 1000;
    public static final int RANGE = 16;
    /**
     * Flux is moved every two ticks, so a transporter delivers a constant 40 flux per tick.
     */
    public static final int TRANSFER_INTERVAL = 2;
    public static final int FLUX_PER_TRANSFER = 80;
    public static final int FLOW_RATE_PER_TICK = FLUX_PER_TRANSFER / TRANSFER_INTERVAL;
    public static final int BEAM_GRACE_TICKS = 4;
    public static final int FLOW_GRACE_TICKS = 12;

    public final MercuryFluxTransporterFluxHandler mercuryFluxHandler;
    public final MercuryFluxTransporterEnergyStorage energyStorage;
    protected final MercuryFluxTransporterFluxBehaviour mercuryFluxEmissionBehaviour;
    protected final MercuryFluxTransporterEnergyBehaviour energyEmissionBehaviour;
    protected List<MercuryFluxTransporterSelectedPoint> selectedPoints;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<MercuryFluxTransporterBlockEntity> animationDriver;

    private MercuryFluxTransporterStatus status = MercuryFluxTransporterStatus.NO_TARGET;
    private long lastTransferTick = Long.MIN_VALUE;
    private int lastTransferAmount;
    private boolean syncedBeaming;
    @Nullable
    private UUID pendingSelectionPlayer;

    protected MercuryFluxTransporterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, String animationName) {
        super(type, pos, state);
        this.mercuryFluxHandler = new MercuryFluxTransporterFluxHandler(CAPACITY);
        this.energyStorage = new MercuryFluxTransporterEnergyStorage(CAPACITY);
        this.mercuryFluxEmissionBehaviour = new MercuryFluxTransporterFluxBehaviour(this);
        this.energyEmissionBehaviour = new MercuryFluxTransporterEnergyBehaviour(this);
        this.selectedPoints = new ArrayList<>();
        this.animationDriver = new ApparatusAnimationHelper.StateDriver<>(animationName, true);
    }

    protected abstract MercuryFluxTransporterBlock transporterBlock();

    protected abstract String animationName();

    public abstract Vec3 getLineOfSightStartWorld();

    /**
     * @return the distance in model pixels from the block-centre aim pivot to the animated head's crystal tip.
     */
    public abstract double getHeadTipDistancePx();

    /**
     * @return the sender block the client receiver should point at, or null when this transporter has no receiver.
     */
    public @Nullable BlockPos getClientReceiverTargetPos() {
        return null;
    }

    /**
     * @return the distance in model pixels from the block-centre aim pivot to the receiver lens (relays only).
     */
    public double getReceiverTipDistancePx() {
        return 0.0;
    }

    /**
     * Client-side beam origin at render time, at the animated crystal tip.
     */
    public Vec3 getClientBeamOriginWorld(double timeSeconds) {
        return MercuryFluxClientAim.beamOriginWorld(this, timeSeconds);
    }

    /**
     * Client-side point where a beam hitting this transporter should end, or null to use the block centre. Relays
     * override this with their receiver lens while receiving.
     */
    public @Nullable Vec3 getClientBeamTargetPoint(double timeSeconds) {
        return null;
    }

    public SelectionBehaviour<MercuryFluxTransporterSelectedPoint> getSelectionBehaviour() {
        return this.transporterBlock().selectionBehaviour();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        this.selectedPoints.forEach(point -> point.setLevel(this.getLevel()));
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        MercuryFluxClientAim.forget(this);
    }

    public void tickServer() {
        this.mercuryFluxEmissionBehaviour.tickServer();
        this.energyEmissionBehaviour.tickServer();
    }

    public void tickClient() {
        MercuryFluxTransporterClientParticles.tick(this);
    }

    /**
     * Called by a feeding emitter or relay after a successful transfer into this transporter.
     */
    public void onFluxReceivedFrom(BlockPos senderPos, long gameTime) {
    }

    // ---------------------------------------------------------------------
    // Runtime status, flow and beaming state
    // ---------------------------------------------------------------------

    public MercuryFluxTransporterStatus getStatus() {
        return this.status;
    }

    public void setStatus(MercuryFluxTransporterStatus status) {
        this.status = status;
    }

    public void recordTransfer(long gameTime, int moved) {
        this.lastTransferTick = gameTime;
        this.lastTransferAmount = moved;
    }

    public void clearTransfer() {
        this.lastTransferTick = Long.MIN_VALUE;
        this.lastTransferAmount = 0;
    }

    public boolean hasRecentTransfer(long gameTime) {
        return this.lastTransferAmount > 0 && this.lastTransferTick != Long.MIN_VALUE
                && gameTime - this.lastTransferTick <= BEAM_GRACE_TICKS;
    }

    /**
     * @return recent flux flow in flux per tick, or 0 when the transporter has been idle for a few ticks.
     */
    public int getFlowRatePerTick() {
        var level = this.getLevel();
        if (level == null || this.lastTransferAmount <= 0) {
            return 0;
        }
        if (level.getGameTime() - this.lastTransferTick > FLOW_GRACE_TICKS) {
            return 0;
        }
        return Math.round(this.lastTransferAmount / (float) TRANSFER_INTERVAL);
    }

    public boolean isBeaming() {
        return this.syncedBeaming;
    }

    /**
     * Updates the synced beam/active state, the active light block state and the client update packet only when the
     * state changes.
     */
    public void updateBeaming(long gameTime, boolean shouldBeam) {
        if (this.syncedBeaming == shouldBeam) {
            return;
        }
        this.syncedBeaming = shouldBeam;
        if (this.level != null && !this.level.isClientSide()) {
            var state = this.getBlockState();
            if (state.hasProperty(MercuryFluxTransporterBlock.ENABLED)
                    && state.getValue(MercuryFluxTransporterBlock.ENABLED) != shouldBeam) {
                this.level.setBlock(this.getBlockPos(), state.setValue(MercuryFluxTransporterBlock.ENABLED, shouldBeam), Block.UPDATE_CLIENTS);
            }
            this.sendBlockUpdated();
        }
    }

    public boolean isEnabledByRedstone() {
        var level = this.getLevel();
        if (level == null) {
            return false;
        }
        return !level.hasNeighborSignal(this.getBlockPos());
    }

    public @Nullable BlockPos getBeamTargetPos() {
        return this.selectedPoints.isEmpty() ? null : this.selectedPoints.getFirst().getBlockPos();
    }

    /**
     * Evaluates the configured target without touching flux, for immediate feedback and diagnostics.
     */
    public MercuryFluxTransporterStatus validateConfiguration() {
        var level = this.getLevel();
        if (level == null) {
            return MercuryFluxTransporterStatus.NO_TARGET;
        }
        if (!this.isEnabledByRedstone()) {
            return MercuryFluxTransporterStatus.DISABLED;
        }
        if (this.selectedPoints.isEmpty()) {
            return MercuryFluxTransporterStatus.NO_TARGET;
        }
        BlockPos targetPos = this.selectedPoints.getFirst().getBlockPos();
        BlockPos emitterPos = this.getBlockPos();
        if (!MercuryFluxTransporterRange.isInRange(emitterPos, targetPos)) {
            return MercuryFluxTransporterStatus.OUT_OF_RANGE;
        }
        if (MercuryFluxTransporterLinkCheck.wouldCreateLoop(level, emitterPos, targetPos)) {
            return MercuryFluxTransporterStatus.LOOP;
        }
        if (!level.hasChunkAt(targetPos)) {
            return MercuryFluxTransporterStatus.TARGET_INVALID;
        }
        var targetState = level.getBlockState(targetPos);
        if (targetState.isAir()) {
            return MercuryFluxTransporterStatus.TARGET_INVALID;
        }
        if (!MercuryFluxBeamTargets.isValidTarget(targetState)) {
            return MercuryFluxBeamTargets.needsReceiver(level, targetPos, targetState)
                    ? MercuryFluxTransporterStatus.NEEDS_RECEIVER
                    : MercuryFluxTransporterStatus.TARGET_INVALID;
        }
        var start = this.getLineOfSightStartWorld();
        var end = Vec3.atCenterOf(targetPos);
        if (!MercuryFluxBeamLineOfSight.isClear(level, emitterPos, targetPos, start, end)) {
            return MercuryFluxTransporterStatus.BLOCKED;
        }
        var target = level.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, targetPos, targetState, null, null);
        if (target == null) {
            return MercuryFluxTransporterStatus.TARGET_INVALID;
        }
        return MercuryFluxTransporterStatus.ACTIVE;
    }

    // ---------------------------------------------------------------------
    // GeckoLib animation
    // ---------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<MercuryFluxTransporterBlockEntity>("controller", 2,
                event -> this.animationDriver.handle(event, this.isBeaming())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    // ---------------------------------------------------------------------
    // Persistence and networking
    // ---------------------------------------------------------------------

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput mercuryFluxOutput = output.child("mercuryFluxHandler");
        this.mercuryFluxHandler.serialize(mercuryFluxOutput);
        if (mercuryFluxOutput.isEmpty()) {
            output.discard("mercuryFluxHandler");
        }
        ValueOutput energyOutput = output.child("energyStorage");
        this.energyStorage.serialize(energyOutput);
        if (energyOutput.isEmpty()) {
            output.discard("energyStorage");
        }
        output.store("selectedPoints", MercuryFluxTransporterSelectedPoint.LIST_CODEC, this.selectedPoints);
        output.putBoolean("beaming", this.syncedBeaming);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("mercuryFluxHandler").ifPresent(this.mercuryFluxHandler::deserialize);
        input.child("energyStorage").ifPresent(this.energyStorage::deserialize);
        this.selectedPoints = input.read("selectedPoints", MercuryFluxTransporterSelectedPoint.LIST_CODEC).orElseGet(ArrayList::new);
        this.syncedBeaming = input.getBooleanOr("beaming", false);
        //Older saves may contain extra leaf node fields (colour, targets, enabled, frequency); only the emitter reads
        //its wire state, relays ignore them so a relay is never left stuck in an old wire state.
        this.pendingSelectionPlayer = null;
        this.clearTransfer();
    }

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
        this.selectedPoints = input.read("selectedPoints", MercuryFluxTransporterSelectedPoint.LIST_CODEC).orElseGet(ArrayList::new);
        this.selectedPoints.forEach(point -> point.setLevel(this.getLevel()));
        this.syncedBeaming = input.getBooleanOr("beaming", this.syncedBeaming);
    }

    public void writeNetwork(ValueOutput output) {
        output.store("selectedPoints", MercuryFluxTransporterSelectedPoint.LIST_CODEC, this.selectedPoints);
        output.putBoolean("beaming", this.syncedBeaming);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter pComponentInput) {
        super.applyImplicitComponents(pComponentInput);
        if (pComponentInput.get(DataComponentRegistry.MERCURY_FLUX_STORAGE.get()) != null) {
            this.mercuryFluxHandler.set(pComponentInput.get(DataComponentRegistry.MERCURY_FLUX_STORAGE.get()));
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.@NotNull Builder pComponents) {
        super.collectImplicitComponents(pComponents);
        pComponents.set(DataComponentRegistry.MERCURY_FLUX_STORAGE, this.mercuryFluxHandler.getAmountAsInt());
    }

    /**
     * Remembers that this transporter was just placed by {@code player}; the first selection packet after placement
     * may configure it even if placing the last item left the player's hand empty.
     */
    public void markSelectionPending(Player player) {
        this.pendingSelectionPlayer = player.getUUID();
    }

    public boolean consumePendingSelection(Player player) {
        boolean match = player.getUUID().equals(this.pendingSelectionPlayer);
        if (match) {
            this.pendingSelectionPlayer = null;
        }
        return match;
    }

    public void setSelectedPointsClient(List<MercuryFluxTransporterSelectedPoint> selectedPoints) {
        this.selectedPoints = new ArrayList<>(selectedPoints);
        this.selectedPoints.forEach(point -> point.setLevel(this.getLevel()));
    }

    public List<MercuryFluxTransporterSelectedPoint> getSelectedPoints() {
        return this.selectedPoints;
    }

    public void setSelectedPoints(List<MercuryFluxTransporterSelectedPoint> selectedPoints) {
        this.selectedPoints = new ArrayList<>(selectedPoints);
        this.selectedPoints.forEach(point -> point.setLevel(this.getLevel()));
        this.selectedPoints.removeIf(p -> !MercuryFluxTransporterRange.isInRange(this.getBlockPos(), p.getBlockPos()));
        this.setChanged();
        this.sendBlockUpdated();
    }

    public void sendBlockUpdated() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public class MercuryFluxTransporterFluxHandler extends SimpleMercuryFluxHandler {
        public MercuryFluxTransporterFluxHandler(int capacity) {
            super(capacity);
        }

        @Override
        protected void onEnergyChanged(int previousAmount) {
            MercuryFluxTransporterBlockEntity.this.setChanged();
        }
    }

    public class MercuryFluxTransporterEnergyStorage extends SimpleTheurgyEnergyHandler {
        public MercuryFluxTransporterEnergyStorage(int capacity) {
            super(capacity);
        }

        @Override
        protected void onEnergyChanged(int previousAmount) {
            MercuryFluxTransporterBlockEntity.this.setChanged();
        }
    }
}
