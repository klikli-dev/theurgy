// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamEndpoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.content.capability.SimpleMercuryFluxHandler;
import com.klikli_dev.theurgy.content.capability.SimpleTheurgyEnergyHandler;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Block entity of the mercury flux receiver. It accepts flux and FE from beams into a small buffer and pushes it into
 * the machine it is attached to, using the capability with the face context of the attached machine. It never accepts
 * flux from the attached machine (batteries push out of output faces) and disables itself on redstone like a transmitter.
 */
public class MercuryFluxReceiverBlockEntity extends BlockEntity implements GeoBlockEntity, MercuryFluxBeamEndpoint {

    public static final int FLUX_CAPACITY = 200;
    public static final int ENERGY_CAPACITY = 200;
    public static final int FLUX_PER_PUSH = 80;
    public static final int PUSH_INTERVAL = 2;
    public static final int FLOW_RATE_PER_TICK = FLUX_PER_PUSH / PUSH_INTERVAL;
    public static final int ENERGY_PER_PUSH = 40;
    public static final int ENERGY_PUSH_INTERVAL = 20;
    public static final int ACTIVE_GRACE_TICKS = 12;
    public static final int FLOW_GRACE_TICKS = 12;

    public final ReceiverFluxHandler fluxHandler = new ReceiverFluxHandler(FLUX_CAPACITY);
    public final ReceiverEnergyStorage energyStorage = new ReceiverEnergyStorage(ENERGY_CAPACITY);

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<MercuryFluxReceiverBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("mercury_flux_receiver", true);
    private final Map<BlockPos, Long> senderActivity = new HashMap<>();

    private MercuryFluxReceiverStatus status = MercuryFluxReceiverStatus.NO_FLUX;
    private long lastPushTick = Long.MIN_VALUE;
    private int lastPushAmount;
    private long lastReceiveTick = Long.MIN_VALUE;
    private int lastReceiveAmount;
    private boolean syncedActive;
    @Nullable
    private BlockPos receivingSender;
    private boolean receiverRestored;

    public MercuryFluxReceiverBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.MERCURY_FLUX_RECEIVER.get(), pos, state);
    }

    // ---------------------------------------------------------------------
    // Attachment and side rules
    // ---------------------------------------------------------------------

    public Direction attachedSide() {
        return this.getBlockState().getValue(MercuryFluxReceiverBlock.FACING).getOpposite();
    }

    public Direction machineSide() {
        return this.getBlockState().getValue(MercuryFluxReceiverBlock.FACING);
    }

    public BlockPos attachedPos() {
        return this.getBlockPos().relative(this.attachedSide());
    }

    public boolean hasAttachedMachine() {
        var level = this.getLevel();
        if (level == null) {
            return false;
        }
        BlockPos machinePos = this.attachedPos();
        if (!level.hasChunkAt(machinePos)) {
            return false;
        }
        return !level.getBlockState(machinePos).isAir();
    }

    public boolean isAttachedSideSuitable() {
        var level = this.getLevel();
        if (level == null) {
            return false;
        }
        BlockPos machinePos = this.attachedPos();
        if (!level.hasChunkAt(machinePos)) {
            return false;
        }
        return MercuryFluxReceiverHosts.accepts(level, machinePos, level.getBlockState(machinePos), this.machineSide());
    }

    public boolean isConnected() {
        return this.hasAttachedMachine() && this.isAttachedSideSuitable();
    }

    public @Nullable MercuryFluxHandler fluxHandlerForSide(@Nullable Direction side) {
        if (side != null && side == this.attachedSide()) {
            return null;
        }
        return this.fluxHandler;
    }

    public @Nullable EnergyHandler energyStorageForSide(@Nullable Direction side) {
        if (side != null && side == this.attachedSide()) {
            return null;
        }
        return this.energyStorage;
    }

    // ---------------------------------------------------------------------
    // Runtime status, flow, active and sender tracking
    // ---------------------------------------------------------------------

    public MercuryFluxReceiverStatus getStatus() {
        return this.status;
    }

    public boolean isActive() {
        return this.syncedActive;
    }

    public boolean isEnabledByRedstone() {
        var level = this.getLevel();
        if (level == null) {
            return false;
        }
        return !level.hasNeighborSignal(this.getBlockPos());
    }

    public @Nullable BlockPos getReceivingSenderPos() {
        return this.receivingSender;
    }

    public int getFlowRatePerTick() {
        var level = this.getLevel();
        if (level == null || this.lastPushAmount <= 0) {
            return 0;
        }
        if (level.getGameTime() - this.lastPushTick > FLOW_GRACE_TICKS) {
            return 0;
        }
        return Math.round(this.lastPushAmount / (float) PUSH_INTERVAL);
    }

    public void neighborChanged() {
        var level = this.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        long gameTime = level.getGameTime();
        if (!this.isEnabledByRedstone()) {
            this.status = MercuryFluxReceiverStatus.DISABLED;
            this.clearPush();
            this.clearReceive();
            this.updateActive(gameTime, false);
            return;
        }
        this.updateReceiving(gameTime);
        this.status = this.evaluateStatus();
    }

    public void tickServer() {
        var level = this.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        long gameTime = level.getGameTime();
        if (!this.isEnabledByRedstone()) {
            this.status = MercuryFluxReceiverStatus.DISABLED;
            this.clearPush();
            this.clearReceive();
            this.updateActive(gameTime, false);
            return;
        }
        this.updateReceiving(gameTime);
        if (!this.hasAttachedMachine()) {
            this.status = MercuryFluxReceiverStatus.NO_MACHINE;
            this.clearPush();
        } else if (!this.isAttachedSideSuitable()) {
            this.status = MercuryFluxReceiverStatus.UNSUITABLE_SIDE;
            this.clearPush();
        } else {
            if (gameTime % PUSH_INTERVAL == 0) {
                this.pushFlux(gameTime);
            } else {
                this.updateIdleStatus();
            }
            if (gameTime % ENERGY_PUSH_INTERVAL == 0) {
                this.pushEnergy();
            }
        }
        this.updateActive(gameTime, this.hasRecentReceive(gameTime));
    }

    public void tickClient() {
    }

    private MercuryFluxReceiverStatus evaluateStatus() {
        if (!this.hasAttachedMachine()) {
            return MercuryFluxReceiverStatus.NO_MACHINE;
        }
        if (!this.isAttachedSideSuitable()) {
            return MercuryFluxReceiverStatus.UNSUITABLE_SIDE;
        }
        return this.fluxHandler.getAmountAsInt() <= 0 ? MercuryFluxReceiverStatus.NO_FLUX : this.status;
    }

    private void updateIdleStatus() {
        if (this.status == MercuryFluxReceiverStatus.NO_MACHINE) {
            return;
        }
        if (this.fluxHandler.getAmountAsInt() <= 0) {
            this.status = MercuryFluxReceiverStatus.NO_FLUX;
        } else if (!this.hasRecentPush(this.getLevel().getGameTime())) {
            this.status = MercuryFluxReceiverStatus.TARGET_FULL;
        }
    }

    private void pushFlux(long gameTime) {
        if (this.fluxHandler.getAmountAsInt() <= 0) {
            this.status = MercuryFluxReceiverStatus.NO_FLUX;
            this.clearPush();
            return;
        }
        var level = this.getLevel();
        if (level == null) {
            return;
        }
        BlockPos machinePos = this.attachedPos();
        BlockState machineState = level.getBlockState(machinePos);
        Direction side = this.machineSide();
        var target = level.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, machinePos, machineState, null, side);
        if (target == null) {
            this.status = MercuryFluxReceiverStatus.UNSUITABLE_SIDE;
            this.clearPush();
            return;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = this.fluxHandler.extract(FLUX_PER_PUSH, tx);
            if (extracted <= 0) {
                this.status = MercuryFluxReceiverStatus.NO_FLUX;
                this.clearPush();
                return;
            }
            int inserted = target.insert(extracted, tx);
            int remainder = extracted - inserted;
            if (remainder > 0 && this.fluxHandler.insert(remainder, tx) != remainder) {
                this.status = MercuryFluxReceiverStatus.TARGET_FULL;
                this.clearPush();
                return;
            }
            if (inserted <= 0) {
                this.status = MercuryFluxReceiverStatus.TARGET_FULL;
                this.clearPush();
                return;
            }
            tx.commit();
            this.recordPush(gameTime, inserted);
            this.status = MercuryFluxReceiverStatus.ACTIVE;
        }
    }

    private void pushEnergy() {
        var level = this.getLevel();
        if (level == null || this.energyStorage.getAmountAsInt() <= 0) {
            return;
        }
        BlockPos machinePos = this.attachedPos();
        BlockState machineState = level.getBlockState(machinePos);
        Direction side = this.machineSide();
        EnergyHandler target = level.getCapability(Capabilities.Energy.BLOCK, machinePos, machineState, null, side);
        if (target == null) {
            return;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = this.energyStorage.extract(ENERGY_PER_PUSH, tx);
            if (extracted <= 0) {
                return;
            }
            int inserted = target.insert(extracted, tx);
            int remainder = extracted - inserted;
            if (remainder > 0 && this.energyStorage.insert(remainder, tx) != remainder) {
                return;
            }
            if (inserted > 0) {
                tx.commit();
            }
        }
    }

    public void recordPush(long gameTime, int moved) {
        this.lastPushTick = gameTime;
        this.lastPushAmount = moved;
    }

    public void clearPush() {
        this.lastPushTick = Long.MIN_VALUE;
        this.lastPushAmount = 0;
    }

    public boolean hasRecentPush(long gameTime) {
        return this.lastPushAmount > 0 && this.lastPushTick != Long.MIN_VALUE
                && gameTime - this.lastPushTick <= FLOW_GRACE_TICKS;
    }

    public void recordReceive(long gameTime) {
        this.lastReceiveTick = gameTime;
        this.lastReceiveAmount = 1;
    }

    public void clearReceive() {
        this.lastReceiveTick = Long.MIN_VALUE;
        this.lastReceiveAmount = 0;
    }

    public boolean hasRecentReceive(long gameTime) {
        return this.lastReceiveAmount > 0 && this.lastReceiveTick != Long.MIN_VALUE
                && gameTime - this.lastReceiveTick <= ACTIVE_GRACE_TICKS;
    }

    public void updateActive(long gameTime, boolean shouldBeActive) {
        if (this.syncedActive == shouldBeActive) {
            return;
        }
        this.syncedActive = shouldBeActive;
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = this.getBlockState();
            if (state.hasProperty(MercuryFluxReceiverBlock.ENABLED)
                    && state.getValue(MercuryFluxReceiverBlock.ENABLED) != shouldBeActive) {
                this.level.setBlock(this.getBlockPos(),
                        state.setValue(MercuryFluxReceiverBlock.ENABLED, shouldBeActive), Block.UPDATE_CLIENTS);
            }
            this.sendBlockUpdated();
        }
    }

    private void updateReceiving(long gameTime) {
        if (!this.receiverRestored) {
            this.receiverRestored = true;
            if (this.receivingSender != null) {
                if (this.isSenderLinked(this.receivingSender)) {
                    this.senderActivity.put(this.receivingSender, gameTime);
                } else {
                    this.setReceivingSender(null);
                }
            }
        }
        this.senderActivity.entrySet().removeIf(entry ->
                !this.isSenderLinked(entry.getKey()) || gameTime - entry.getValue() > ACTIVE_GRACE_TICKS);
        if (this.receivingSender != null && !this.isSenderActive(this.receivingSender, gameTime)) {
            this.selectReceivingSender(gameTime);
        }
    }

    private void selectReceivingSender(long gameTime) {
        BlockPos best = null;
        for (var entry : this.senderActivity.entrySet()) {
            if (gameTime - entry.getValue() > ACTIVE_GRACE_TICKS || !this.isSenderLinked(entry.getKey())) {
                continue;
            }
            if (best == null || entry.getKey().compareTo(best) < 0) {
                best = entry.getKey();
            }
        }
        this.setReceivingSender(best);
    }

    private boolean isSenderActive(BlockPos senderPos, long gameTime) {
        Long lastReceived = this.senderActivity.get(senderPos);
        return lastReceived != null
                && gameTime - lastReceived <= ACTIVE_GRACE_TICKS
                && this.isSenderLinked(senderPos);
    }

    private boolean isSenderLinked(BlockPos senderPos) {
        Level level = this.getLevel();
        if (level == null || !level.hasChunkAt(senderPos)) {
            return false;
        }
        if (level.getBlockEntity(senderPos) instanceof MercuryFluxTransporterBlockEntity sender) {
            return this.getBlockPos().equals(sender.getBeamTargetPos());
        }
        return false;
    }

    private void setReceivingSender(@Nullable BlockPos senderPos) {
        if (Objects.equals(this.receivingSender, senderPos)) {
            return;
        }
        this.receivingSender = senderPos;
        if (this.level != null && !this.level.isClientSide()) {
            this.setChanged();
            this.sendBlockUpdated();
        }
    }

    @Override
    public void onFluxReceivedFrom(BlockPos senderPos, long gameTime) {
        this.onBeamReceivedFrom(senderPos, gameTime);
    }

    @Override
    public void onEnergyReceivedFrom(BlockPos senderPos, long gameTime) {
        this.onBeamReceivedFrom(senderPos, gameTime);
    }

    private void onBeamReceivedFrom(BlockPos senderPos, long gameTime) {
        var level = this.getLevel();
        if (level == null || level.isClientSide() || senderPos.equals(this.getBlockPos())) {
            return;
        }
        this.recordReceive(gameTime);
        this.senderActivity.put(senderPos, gameTime);
        if (this.receivingSender == null || !this.isSenderActive(this.receivingSender, gameTime)) {
            this.setReceivingSender(senderPos);
        }
    }

    // ---------------------------------------------------------------------
    // Beam endpoint / aiming
    // ---------------------------------------------------------------------

    @Override
    public @Nullable BlockPos getBeamTargetPos() {
        return null;
    }

    @Override
    public @Nullable BlockPos getClientReceiverTargetPos() {
        return this.receivingSender;
    }

    @Override
    public double getHeadTipDistancePx() {
        return 0.0;
    }

    @Override
    public double getReceiverTipDistancePx() {
        return MercuryFluxReceiverGeometry.LENS_DISTANCE_PX;
    }

    @Override
    public @Nullable Vec3 getClientBeamTargetPoint(double timeSeconds) {
        return Vec3.atCenterOf(this.getBlockPos());
    }

    // ---------------------------------------------------------------------
    // GeckoLib animation
    // ---------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<MercuryFluxReceiverBlockEntity>("controller", 2,
                event -> this.animationDriver.handle(event, this.isActive())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    // ---------------------------------------------------------------------
    // Persistence and networking
    // ---------------------------------------------------------------------

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        MercuryFluxReceiverClientAim.forget(this);
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput fluxOutput = output.child("mercuryFluxHandler");
        this.fluxHandler.serialize(fluxOutput);
        if (fluxOutput.isEmpty()) {
            output.discard("mercuryFluxHandler");
        }
        ValueOutput energyOutput = output.child("energyStorage");
        this.energyStorage.serialize(energyOutput);
        if (energyOutput.isEmpty()) {
            output.discard("energyStorage");
        }
        output.putBoolean("active", this.syncedActive);
        if (this.receivingSender != null) {
            output.putLong("receivingSender", this.receivingSender.asLong());
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("mercuryFluxHandler").ifPresent(this.fluxHandler::deserialize);
        input.child("energyStorage").ifPresent(this.energyStorage::deserialize);
        this.syncedActive = input.getBooleanOr("active", false);
        this.receivingSender = input.getLong("receivingSender").map(BlockPos::of).orElse(null);
        this.senderActivity.clear();
        this.receiverRestored = false;
        this.clearPush();
        this.clearReceive();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return NetworkTagHelper.write(registries, this::writeNetwork);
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
        this.syncedActive = input.getBooleanOr("active", this.syncedActive);
        this.receivingSender = input.getLong("receivingSender").map(BlockPos::of).orElse(null);
    }

    public void writeNetwork(ValueOutput output) {
        output.putBoolean("active", this.syncedActive);
        if (this.receivingSender != null) {
            output.putLong("receivingSender", this.receivingSender.asLong());
        }
    }

    public void sendBlockUpdated() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter input) {
        super.applyImplicitComponents(input);
        Integer stored = input.get(DataComponentRegistry.MERCURY_FLUX_STORAGE.get());
        if (stored != null) {
            this.fluxHandler.set(stored);
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.@NotNull Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponentRegistry.MERCURY_FLUX_STORAGE, this.fluxHandler.getAmountAsInt());
    }

    public class ReceiverFluxHandler extends SimpleMercuryFluxHandler {
        public ReceiverFluxHandler(int capacity) {
            super(capacity);
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            if (!MercuryFluxReceiverBlockEntity.this.isEnabledByRedstone()) {
                return 0;
            }
            return super.insert(amount, transaction);
        }

        @Override
        protected void onEnergyChanged(int previousAmount) {
            MercuryFluxReceiverBlockEntity.this.setChanged();
        }
    }

    public class ReceiverEnergyStorage extends SimpleTheurgyEnergyHandler {
        public ReceiverEnergyStorage(int capacity) {
            super(capacity);
        }

        @Override
        protected void onEnergyChanged(int previousAmount) {
            MercuryFluxReceiverBlockEntity.this.setChanged();
        }
    }
}
