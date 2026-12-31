// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamEndpoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamLineOfSight;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamTargets;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterRange;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterStatus;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.content.recipe.CatalysationRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventExtractWrapper;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.klikli_dev.theurgy.util.NetworkTagHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Controller of the Mercury Catalyst (catalysation) apparatus: the excitation coil.
 * <p>
 * Each coil converts one catalysable item at a time, independently and in parallel, at twice the legacy catalyst's
 * base rate, and beams the generated mercury flux to a linked mercury flux receiver (or relay/transmitter). When the
 * target is full, missing, or blocked, the job pauses without losing input or progress. A powered optional grinder
 * connected via brass pipes pre-grinds items: ground input converts faster (with diminishing returns per extra grinder)
 * and yields 25% more flux. An absent or unpowered grinder never blocks the machine.
 */
public class ExcitationCoilBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity, MercuryFluxBeamEndpoint {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("catalysation"))
            .require(ApparatusRole.EXCITATION_COIL, 1)
            .optional(ApparatusRole.GRINDER)
            .build();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<ExcitationCoilBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("excitation_coil", true);

    /** Shared waiting input. Only the master's slot is used by the network. */
    public final InputSlot input;
    public final PreventExtractWrapper inputInsertOnly;

    /** In-flight conversion held by this coil. */
    @Nullable
    private CatalysationJob job;

    /** Linked beam target (a mercury flux receiver, relay, or transmitter) receiving generated flux. */
    @Nullable
    private BlockPos beamTarget;

    /** Synced visual state: whether anything is loaded (shows the shard). */
    private boolean syncedLoaded;

    /** True when this coil is currently paused because its linked target cannot accept flux. */
    private boolean pausedFull;

    public ExcitationCoilBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.EXCITATION_COIL.get(), pos, state);
        this.input = new InputSlot();
        this.inputInsertOnly = new PreventExtractWrapper(this.input);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.EXCITATION_COIL;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<ExcitationCoilBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(ExcitationCoilBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable ExcitationCoilBlockEntity getMasterCoil() {
        return this.getMaster() instanceof ExcitationCoilBlockEntity coil ? coil : null;
    }

    public @Nullable CatalysationJob getJob() {
        return this.job;
    }

    public boolean hasJob() {
        return this.job != null;
    }

    @Override
    public boolean isApparatusOperating(ApparatusNetwork network) {
        ExcitationCoilBlockEntity master = this.getMasterCoil();
        if (master == null) {
            master = this;
        }
        if (master.level == null || !master.isValidStructure(network)) {
            return false;
        }
        for (ExcitationCoilBlockEntity coil : master.coils(network)) {
            if (coil.isApparatusActive()) {
                return true;
            }
        }
        return GrinderBlockEntity.firstWithWork(network, master.level) != null;
    }

    /**
     * @return true while generation is paused because all battery banks were full and have not drained enough yet
     */
    public boolean isPausedFull() {
        return this.pausedFull;
    }

    public boolean isLoadedVisual() {
        return this.syncedLoaded;
    }

    public @Nullable BlockPos getChargeTarget() {
        return this.beamTarget;
    }

    @Override
    public @Nullable BlockPos getBeamTargetPos() {
        return this.beamTarget;
    }

    public void setBeamTarget(@Nullable BlockPos targetPos) {
        if (Objects.equals(this.beamTarget, targetPos)) {
            return;
        }
        this.beamTarget = targetPos;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public @Nullable BlockPos getClientReceiverTargetPos() {
        return null;
    }

    @Override
    public double getHeadTipDistancePx() {
        return 0.0;
    }

    @Override
    public double getReceiverTipDistancePx() {
        return 0.0;
    }

    @Override
    public @Nullable Vec3 getClientBeamTargetPoint(double timeSeconds) {
        return null;
    }

    public Vec3 getLineOfSightStartWorld() {
        Direction facing = this.getBlockState().hasProperty(ExcitationCoilBlock.FACING)
                ? this.getBlockState().getValue(ExcitationCoilBlock.FACING)
                : Direction.NORTH;
        return Vec3.atLowerCornerOf(this.getBlockPos()).add(ExcitationCoilGeometry.crystalTipLocal(facing));
    }

    public MercuryFluxTransporterStatus validateBeamTarget() {
        if (this.level == null) {
            return MercuryFluxTransporterStatus.NO_TARGET;
        }
        if (!this.isEnabledByRedstone()) {
            return MercuryFluxTransporterStatus.DISABLED;
        }
        if (this.beamTarget == null) {
            return MercuryFluxTransporterStatus.NO_TARGET;
        }
        BlockPos sourcePos = this.getBlockPos();
        if (!MercuryFluxTransporterRange.isInRange(sourcePos, this.beamTarget)) {
            return MercuryFluxTransporterStatus.OUT_OF_RANGE;
        }
        if (!this.level.hasChunkAt(this.beamTarget)) {
            return MercuryFluxTransporterStatus.TARGET_INVALID;
        }
        BlockState targetState = this.level.getBlockState(this.beamTarget);
        if (targetState.isAir()) {
            return MercuryFluxTransporterStatus.TARGET_INVALID;
        }
        if (!MercuryFluxBeamTargets.isValidTarget(targetState)) {
            return MercuryFluxBeamTargets.needsReceiver(this.level, this.beamTarget, targetState)
                    ? MercuryFluxTransporterStatus.NEEDS_RECEIVER
                    : MercuryFluxTransporterStatus.TARGET_INVALID;
        }
        if (!MercuryFluxBeamLineOfSight.isClear(this.level, sourcePos, this.beamTarget,
                this.getLineOfSightStartWorld(), Vec3.atCenterOf(this.beamTarget))) {
            return MercuryFluxTransporterStatus.BLOCKED;
        }
        if (this.level.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, this.beamTarget, targetState, null, null) == null) {
            return MercuryFluxTransporterStatus.TARGET_INVALID;
        }
        return MercuryFluxTransporterStatus.ACTIVE;
    }

    private @Nullable MercuryFluxHandler resolveTargetHandler() {
        if (this.level == null || this.beamTarget == null || this.validateBeamTarget() != MercuryFluxTransporterStatus.ACTIVE) {
            return null;
        }
        BlockState targetState = this.level.getBlockState(this.beamTarget);
        return this.level.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, this.beamTarget, targetState, null, null);
    }

    private static boolean canAcceptFlux(MercuryFluxHandler handler) {
        try (Transaction tx = Transaction.openRoot()) {
            return handler.insert(1, tx) > 0;
        }
    }

    private boolean computeLoaded() {
        return this.job != null || !ItemUtil.getStack(this.input, 0).isEmpty();
    }

    public boolean isEnabledByRedstone() {
        return this.getBlockState().hasProperty(ExcitationCoilBlock.ENABLED)
                && this.getBlockState().getValue(ExcitationCoilBlock.ENABLED);
    }

    public static Optional<RecipeHolder<CatalysationRecipe>> findRecipe(Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.CATALYSATION.get(), level).stream()
                .filter(holder -> holder.value().ingredient().test(stack))
                .findFirst();
    }

    public void giveInputTo(Player player) {
        ItemStack stack = ItemUtil.getStack(this.input, 0);
        if (stack.isEmpty()) {
            return;
        }
        this.input.set(0, ItemResource.EMPTY, 0);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        this.setChanged();
        this.syncVisualState();
    }

    /**
     * @return all excitation coils of the network, sorted by position
     */
    private List<ExcitationCoilBlockEntity> coils(ApparatusNetwork scan) {
        List<ExcitationCoilBlockEntity> result = new ArrayList<>();
        if (this.level == null) {
            return result;
        }
        List<BlockPos> positions = new ArrayList<>(scan.getPartsWithRole(ApparatusRole.EXCITATION_COIL));
        positions.sort(Comparator.naturalOrder());
        for (BlockPos pos : positions) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof ExcitationCoilBlockEntity coil) {
                result.add(coil);
            }
        }
        return result;
    }

    private boolean isValidStructure(@Nullable ApparatusNetwork scan) {
        if (scan == null || this.level == null || !scan.isComplete() || scan.hasMixedMachines()) {
            return false;
        }
        for (var required : MACHINE_TYPE.requiredRoles().entrySet()) {
            if (scan.getPartsWithRole(required.getKey()).size() < required.getValue()) {
                return false;
            }
        }
        return true;
    }

    private boolean isRunning(@Nullable ApparatusNetwork scan) {
        return this.isValidStructure(scan) && !this.coils(scan).isEmpty();
    }

    public void tickServer() {
        this.serverTick();

        ExcitationCoilBlockEntity master = this.getMasterCoil();
        if (master == null || master != this) {
            this.handOverToMaster(master);
            return;
        }
        if (this.level == null) {
            return;
        }

        ApparatusNetwork scan = this.getLastScan();
        if (!this.isValidStructure(scan)) {
            this.setAllCoilsIdle(scan);
            return;
        }
        List<ExcitationCoilBlockEntity> coils = this.coils(scan);
        if (coils.isEmpty()) {
            this.setAllCoilsIdle(scan);
            return;
        }

        List<GrinderBlockEntity> grinders = MotionWork.partsOf(this.level, scan, ApparatusRole.GRINDER, GrinderBlockEntity.class);
        this.feedGrindersFromInput(grinders, coils.size());
        GrinderBlockEntity grinder = GrinderBlockEntity.firstWithWork(scan, this.level);
        if (grinder != null) {
            grinder.grind(MotionWork.speed(this.level, grinders, GrinderBlockEntity::hasWork));
        }
        int poweredGrinders = this.countPoweredGrinders(grinders);
        long gameTime = this.level.getGameTime();

        boolean anyValidTarget = false;
        boolean allValidTargetsFull = true;
        for (ExcitationCoilBlockEntity coil : coils) {
            if (!coil.isEnabledByRedstone()) {
                coil.setPausedFull(false);
                coil.setCoilActive(false);
                coil.syncVisualState();
                continue;
            }
            MercuryFluxHandler targetHandler = coil.resolveTargetHandler();
            if (targetHandler == null) {
                coil.setPausedFull(false);
                coil.setCoilActive(false);
                coil.syncVisualState();
                continue;
            }
            anyValidTarget = true;
            boolean hasSpace = canAcceptFlux(targetHandler);
            if (coil.job == null && hasSpace) {
                this.tryStartJob(coil, scan);
            }
            int emitted = 0;
            if (coil.job != null) {
                int desired = coil.desiredFluxThisTick(poweredGrinders);
                if (desired > 0) {
                    try (Transaction tx = Transaction.openRoot()) {
                        emitted = targetHandler.insert(desired, tx);
                        if (emitted > 0) {
                            tx.commit();
                        }
                    }
                    if (emitted > 0) {
                        coil.applyEmittedFlux(emitted);
                        if (coil.beamTarget != null
                                && this.level.getBlockEntity(coil.beamTarget) instanceof MercuryFluxBeamEndpoint endpoint) {
                            endpoint.onFluxReceivedFrom(coil.getBlockPos(), gameTime);
                        }
                    }
                }
                boolean full = emitted <= 0 && desired > 0;
                coil.setPausedFull(full);
                if (!full) {
                    allValidTargetsFull = false;
                }
            } else {
                coil.setPausedFull(!hasSpace);
                if (hasSpace) {
                    allValidTargetsFull = false;
                }
            }
            coil.setCoilActive(emitted > 0);
            boolean nextWillStart = this.hasNextInput(scan) && canAcceptFlux(targetHandler);
            coil.syncVisualState(nextWillStart);
        }
        // Refill grinder immediately after a coil pulls its ground item so there is no dead tick between jobs.
        this.feedGrindersFromInput(grinders, coils.size());
        this.setPausedFull(anyValidTarget && allValidTargetsFull);
        this.setChanged();
    }

    private void setPausedFull(boolean paused) {
        if (this.pausedFull == paused) {
            return;
        }
        this.pausedFull = paused;
        this.setChanged();
    }

    private boolean hasNextInput(ApparatusNetwork scan) {
        if (this.level == null) {
            return false;
        }
        ItemStack masterStack = ItemUtil.getStack(this.input, 0);
        if (!masterStack.isEmpty() && findRecipe(this.level, masterStack).isPresent()) {
            return true;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.GRINDER)) {
            if (!this.level.hasChunkAt(pos) || !(this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder)) {
                continue;
            }
            ItemStack ground = grinder.getGround();
            if (!ground.isEmpty() && findRecipe(this.level, ground).isPresent()) {
                return true;
            }
            if (MotionGroups.isRunning(this.level, pos)) {
                ItemStack grinderInput = ItemUtil.getStack(grinder.input, 0);
                if (!grinderInput.isEmpty() && findRecipe(this.level, grinderInput).isPresent()) {
                    return true;
                }
            }
        }
        return false;
    }

    private void feedGrindersFromInput(List<GrinderBlockEntity> grinders, int coilCount) {
        if (this.level == null || grinders.isEmpty()) {
            return;
        }
        ItemStack masterStack = ItemUtil.getStack(this.input, 0);
        if (masterStack.isEmpty() || findRecipe(this.level, masterStack).isEmpty()) {
            return;
        }
        int maxGroundBuffer = Math.max(1, coilCount);
        List<GrinderBlockEntity> connected = MotionWork.connected(this.level, grinders);
        for (GrinderBlockEntity grinder : connected) {
            if (!MotionGroups.isRunning(this.level, grinder.getBlockPos())) {
                continue;
            }
            if (!ItemUtil.getStack(grinder.input, 0).isEmpty() || grinder.getGround().getCount() >= maxGroundBuffer) {
                continue;
            }
            ItemStack one = masterStack.copyWithCount(1);
            try (var tx = Transaction.openRoot()) {
                ItemStack remainder = ItemUtil.insertItemReturnRemaining(grinder.input, 0, one, false, tx);
                if (remainder.isEmpty()) {
                    tx.commit();
                    int remaining = masterStack.getCount() - 1;
                    this.input.set(0, remaining > 0 ? ItemResource.of(masterStack.copyWithCount(remaining)) : ItemResource.EMPTY, remaining);
                    this.setChanged();
                    return;
                }
            }
        }
    }

    private int countPoweredGrinders(List<GrinderBlockEntity> grinders) {
        int count = 0;
        for (GrinderBlockEntity grinder : MotionWork.connected(this.level, grinders)) {
            if (grinder.getMotionRatio() > 0.0) {
                count++;
            }
        }
        return count;
    }

    private boolean hasRunningGrinder(ApparatusNetwork scan) {
        if (this.level == null) {
            return false;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.GRINDER)) {
            if (MotionGroups.isRunning(this.level, pos)) {
                return true;
            }
        }
        return false;
    }

    private void tryStartJob(ExcitationCoilBlockEntity coil, ApparatusNetwork scan) {
        if (this.level == null) {
            return;
        }
        //Ground items come first: they convert faster and yield more flux.
        List<BlockPos> grinderPositions = new ArrayList<>(scan.getPartsWithRole(ApparatusRole.GRINDER));
        grinderPositions.sort(Comparator.naturalOrder());
        for (BlockPos pos : grinderPositions) {
            if (!this.level.hasChunkAt(pos) || !(this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder)) {
                continue;
            }
            ItemStack ground = grinder.getGround();
            if (ground.isEmpty()) {
                continue;
            }
            Optional<RecipeHolder<CatalysationRecipe>> recipe = findRecipe(this.level, ground);
            if (recipe.isEmpty()) {
                continue;
            }
            CatalysationRecipe value = recipe.get().value();
            coil.job = CatalysationJob.create(
                    ground.copyWithCount(1),
                    CatalysationConstants.groundTotalFlux(value.totalMercuryFlux()),
                    CatalysationConstants.baseFluxPerTick(value),
                    true
            );
            grinder.takeGround(1);
            coil.setChanged();
            this.setChanged();
            return;
        }

        // When a connected grinder is actively powered, let it grind waiting input rather than bypassing it raw.
        if (this.hasRunningGrinder(scan)) {
            return;
        }

        ItemStack stack = ItemUtil.getStack(this.input, 0);
        if (stack.isEmpty()) {
            return;
        }
        Optional<RecipeHolder<CatalysationRecipe>> recipe = findRecipe(this.level, stack);
        if (recipe.isEmpty()) {
            return;
        }
        CatalysationRecipe value = recipe.get().value();
        try (var tx = Transaction.openRoot()) {
            int extracted = this.input.extract(0, ItemResource.of(stack), 1, tx);
            if (extracted == 1) {
                tx.commit();
                coil.job = CatalysationJob.create(
                        stack.copyWithCount(1),
                        value.totalMercuryFlux(),
                        CatalysationConstants.baseFluxPerTick(value),
                        false
                );
                coil.setChanged();
                this.setChanged();
            }
        }
    }

    private int desiredFluxThisTick(int poweredGrinders) {
        CatalysationJob job = this.job;
        if (job == null) {
            return 0;
        }
        int remaining = job.remainingFlux();
        if (remaining <= 0) {
            return 0;
        }
        double rate = job.fluxPerTick;
        if (job.ground) {
            rate *= CatalysationConstants.GROUND_RATE_MULTIPLIER;
            rate *= StageSpeed.speedFactor(Math.max(1, poweredGrinders));
        }
        int perTick = Math.max(1, (int) Math.round(rate));
        return Math.min(remaining, perTick);
    }

    private void applyEmittedFlux(int amount) {
        if (this.job == null || amount <= 0) {
            return;
        }
        this.job.emittedFlux = Math.min(this.job.totalFlux, this.job.emittedFlux + amount);
        if (this.job.isDone()) {
            this.job = null;
        }
        this.setChanged();
    }

    private void handOverToMaster(@Nullable ExcitationCoilBlockEntity master) {
        if (!this.isDrivenByMaster(master)) {
            this.setCoilActive(false);
            this.syncVisualState();
        }
        if (master == null || this.level == null) {
            return;
        }
        ItemStack stack = ItemUtil.getStack(this.input, 0);
        if (!stack.isEmpty()) {
            try (var tx = Transaction.openRoot()) {
                var remainder = ItemUtil.insertItemReturnRemaining(master.input, 0, stack, false, tx);
                this.input.set(0, ItemResource.of(remainder), remainder.getCount());
                tx.commit();
            }
            this.setChanged();
            master.setChanged();
            this.syncVisualState();
            master.syncVisualState();
        }
    }

    private void setAllCoilsIdle(@Nullable ApparatusNetwork scan) {
        this.setCoilActive(false);
        this.syncVisualState();
        if (scan == null || this.level == null) {
            return;
        }
        for (ExcitationCoilBlockEntity coil : this.coils(scan)) {
            coil.setCoilActive(false);
            coil.syncVisualState();
        }
    }

    private void setCoilActive(boolean active) {
        this.setApparatusActive(active);
        BlockState state = this.getBlockState();
        if (this.level != null && state.hasProperty(ExcitationCoilBlock.ACTIVE)
                && state.getValue(ExcitationCoilBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(ExcitationCoilBlock.ACTIVE, active), Block.UPDATE_ALL);
        }
    }

    /**
     * Updates the synced shard visibility, sending a block update only on change.
     */
    public void syncVisualState() {
        this.syncVisualState(false);
    }

    public void syncVisualState(boolean nextWillStart) {
        boolean loaded = this.computeLoaded() || nextWillStart;
        if (this.syncedLoaded == loaded) {
            return;
        }
        this.syncedLoaded = loaded;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return NetworkTagHelper.write(registries, this::writeNetwork);
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        this.readNetwork(input);
    }

    public void tickClient() {
        ExcitationCoilClientParticles.tick(this);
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
        this.syncedLoaded = input.getBooleanOr("loaded", this.syncedLoaded);
        this.beamTarget = input.getLong("beamTarget").map(BlockPos::of).orElse(null);
    }

    public void writeNetwork(ValueOutput output) {
        output.putBoolean("loaded", this.syncedLoaded);
        if (this.beamTarget != null) {
            output.putLong("beamTarget", this.beamTarget.asLong());
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput inputOutput = output.child("input");
        this.input.serialize(inputOutput);
        if (inputOutput.isEmpty()) {
            output.discard("input");
        }
        if (this.job != null) {
            output.store("job", CatalysationJob.CODEC, this.job);
        } else {
            output.discard("job");
        }
        if (this.beamTarget != null) {
            output.putLong("beamTarget", this.beamTarget.asLong());
        } else {
            output.discard("beamTarget");
        }
        output.putBoolean("pausedFull", this.pausedFull);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("input").ifPresentOrElse(
                this.input::deserialize,
                () -> this.input.set(0, ItemResource.EMPTY, 0)
        );
        this.job = input.read("job", CatalysationJob.CODEC).orElse(null);
        this.beamTarget = input.getLong("beamTarget").map(BlockPos::of).orElse(null);
        this.pausedFull = input.getBooleanOr("pausedFull", false);
        this.syncedLoaded = this.computeLoaded();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) {
            return;
        }
        ItemStack waiting = ItemUtil.getStack(this.input, 0);
        if (!waiting.isEmpty()) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), waiting);
            this.input.set(0, ItemResource.EMPTY, 0);
        }
        if (this.job != null) {
            //Only return the source item while none of its flux has been delivered. Once any flux was stored, returning
            //the item too would duplicate its value; the remaining undelivered flux is lost with the coil instead.
            if (this.job.emittedFlux <= 0) {
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.job.ingredient);
            }
            this.job = null;
        }
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        ExcitationCoilBlockEntity master = this.getMasterCoil();
        if (master == null) {
            master = this;
        }
        if (!master.isRunning(network)) {
            return -1.0F;
        }
        float best = -1.0F;
        boolean hasJob = false;
        for (ExcitationCoilBlockEntity coil : master.coils(network)) {
            if (coil.job != null) {
                hasJob = true;
                best = Math.max(best, coil.job.overallProgress());
            }
        }
        if (best < 0.0F && !ItemUtil.getStack(master.input, 0).isEmpty()) {
            return 0.0F;
        }
        return hasJob ? best : -1.0F;
    }

    @Override
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        ExcitationCoilBlockEntity master = this.getMasterCoil();
        if (master == null) {
            master = this;
        }
        return master.computeBlocker(network);
    }

    public Optional<Component> computeBlocker(ApparatusNetwork network) {
        if (this.level == null || !this.isRunning(network)) {
            return Optional.empty();
        }
        List<ExcitationCoilBlockEntity> coils = this.coils(network);
        boolean anyWork = !ItemUtil.getStack(this.input, 0).isEmpty()
                || coils.stream().anyMatch(ExcitationCoilBlockEntity::hasJob);
        boolean anyEnabled = coils.stream().anyMatch(ExcitationCoilBlockEntity::isEnabledByRedstone);
        if (anyWork && !anyEnabled) {
            return Optional.of(Component.translatable("theurgy.apparatus.catalysation.blocked.redstone"));
        }
        boolean anyValidTarget = false;
        MercuryFluxTransporterStatus firstProblem = null;
        for (ExcitationCoilBlockEntity coil : coils) {
            if (!coil.isEnabledByRedstone()) {
                continue;
            }
            MercuryFluxTransporterStatus status = coil.validateBeamTarget();
            if (status == MercuryFluxTransporterStatus.ACTIVE) {
                anyValidTarget = true;
                break;
            }
            if (firstProblem == null) {
                firstProblem = status;
            }
        }
        if (!anyValidTarget) {
            if (firstProblem == MercuryFluxTransporterStatus.NO_TARGET || firstProblem == null) {
                return Optional.of(Component.translatable("theurgy.apparatus.catalysation.blocked.no_target"));
            }
            return Optional.of(firstProblem.displayName());
        }
        if (anyWork && this.pausedFull) {
            return Optional.of(Component.translatable("theurgy.apparatus.catalysation.blocked.bank_full"));
        }
        return Optional.empty();
    }

    public Component hudStatus(ApparatusNetwork network) {
        ExcitationCoilBlockEntity master = this.getMasterCoil();
        if (master == null) {
            master = this;
        }
        List<ExcitationCoilBlockEntity> coils = master.coils(network);
        int linkedCoils = 0;
        int activeJobs = 0;
        for (ExcitationCoilBlockEntity coil : coils) {
            if (coil.validateBeamTarget() == MercuryFluxTransporterStatus.ACTIVE) {
                linkedCoils++;
            }
            if (coil.job != null) {
                activeJobs++;
            }
        }
        int rate = 0;
        if (!master.pausedFull && master.level != null) {
            int poweredGrinders = master.countPoweredGrinders(
                    MotionWork.partsOf(master.level, network, ApparatusRole.GRINDER, GrinderBlockEntity.class));
            for (ExcitationCoilBlockEntity coil : coils) {
                if (coil.job != null && coil.isEnabledByRedstone()
                        && coil.validateBeamTarget() == MercuryFluxTransporterStatus.ACTIVE) {
                    int desired = coil.desiredFluxThisTick(poweredGrinders);
                    rate += desired;
                }
            }
        }
        return Component.translatable("theurgy.apparatus.catalysation.hud.status", rate, activeJobs, linkedCoils);
    }

    @Override
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        List<Component> lines = new ArrayList<>();
        ExcitationCoilBlockEntity master = this.getMasterCoil();
        if (master == null) {
            master = this;
        }
        if (master.level == null) {
            return lines;
        }
        List<ExcitationCoilBlockEntity> coils = master.coils(network);
        int grinders = network.getPartsWithRole(ApparatusRole.GRINDER).size();
        int linkedCoils = 0;
        int activeJobs = 0;
        for (ExcitationCoilBlockEntity coil : coils) {
            if (coil.validateBeamTarget() == MercuryFluxTransporterStatus.ACTIVE) {
                linkedCoils++;
            }
            if (coil.job != null) {
                activeJobs++;
            }
        }
        lines.add(Component.translatable("theurgy.apparatus.catalysation.status.parts",
                coils.size(), grinders, linkedCoils, activeJobs).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("theurgy.apparatus.catalysation.status.rate",
                master.hudStatus(network)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("theurgy.apparatus.catalysation.hint.ground_bonus",
                CatalysationConstants.GROUND_YIELD_BONUS_PERCENT).withStyle(ChatFormatting.GRAY));
        master.computeBlocker(network).ifPresent(blocker -> lines.add(blocker.copy().withStyle(ChatFormatting.YELLOW)));
        return lines;
    }

    /**
     * Single-slot input inventory accepting only items that have a catalysation recipe.
     */
    public class InputSlot extends MonitoredItemStackHandler {

        public InputSlot() {
            super(1);
        }

        @Override
        public boolean isValid(int slot, ItemResource resource) {
            return ExcitationCoilBlockEntity.this.level != null
                    && findRecipe(ExcitationCoilBlockEntity.this.level, resource.toStack(1)).isPresent();
        }

        @Override
        protected void onContentTypeChanged(int slot, ItemStack oldStack, ItemStack newStack) {
            ExcitationCoilBlockEntity.this.setChanged();
            ExcitationCoilBlockEntity.this.syncVisualState();
        }

        @Override
        protected void onContentsChanged(int slot) {
            ExcitationCoilBlockEntity.this.setChanged();
        }
    }
}
