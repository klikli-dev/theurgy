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
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBank;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.recipe.CatalysationRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventExtractWrapper;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.klikli_dev.theurgy.util.NetworkTagHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Controller of the Mercury Catalyst (catalysation) multiblock: the excitation coil.
 * <p>
 * Each coil on a valid network converts one catalysable item at a time, independently and in parallel, at twice the
 * legacy catalyst's base rate. Generated flux goes straight into the network's battery bank(s), split fairly when
 * several separate banks exist. When all banks are full, every job pauses without losing input or progress. A powered
 * optional grinder pre-grinds items: ground input converts faster (with diminishing returns per extra grinder) and
 * yields 25% more flux. An absent or unpowered grinder never blocks the machine.
 */
public class ExcitationCoilBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("catalysation"))
            .require(ApparatusRole.EXCITATION_COIL, 1)
            .require(ApparatusRole.MERCURY_FLUX_BATTERY, 1)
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

    /** Synced visual state: whether anything is loaded (shows the shard) and which battery receives the light arc. */
    private boolean syncedLoaded;
    @Nullable
    private BlockPos syncedChargeTarget;

    /**
     * Server-side hysteresis state held by the master coil: true while generation is paused because all battery banks
     * were full. Stays true until enough free space has recovered (see {@link CatalysationConstants#resumeFreeFlux}).
     */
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

    /**
     * @return true while generation is paused because all battery banks were full and have not drained enough yet
     */
    public boolean isPausedFull() {
        return this.pausedFull;
    }

    public boolean isLoadedVisual() {
        if (this.level != null && this.level.isClientSide()) {
            return this.syncedLoaded;
        }
        return this.computeLoaded();
    }

    public @Nullable BlockPos getChargeTarget() {
        return this.syncedChargeTarget;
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
        this.syncVisualState(this.syncedChargeTarget);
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

    /**
     * @return all battery positions of the network, sorted by position
     */
    private List<BlockPos> batteryPositions(ApparatusNetwork scan) {
        List<BlockPos> positions = new ArrayList<>(scan.getPartsWithRole(ApparatusRole.MERCURY_FLUX_BATTERY));
        positions.sort(Comparator.naturalOrder());
        return positions;
    }

    /**
     * @return distinct loaded battery banks of the network that have at least one enabled member, in stable order
     */
    private List<MercuryFluxBatteryBank> distinctBanks(ApparatusNetwork scan) {
        List<MercuryFluxBatteryBank> result = new ArrayList<>();
        if (this.level == null) {
            return result;
        }
        Set<BlockPos> seen = new HashSet<>();
        for (BlockPos pos : this.batteryPositions(scan)) {
            if (!this.level.hasChunkAt(pos)) {
                continue;
            }
            MercuryFluxBatteryBank bank = MercuryFluxBatteryBank.find(this.level, pos);
            if (bank == null) {
                continue;
            }
            List<BlockPos> members = bank.getMemberPositions();
            if (members.isEmpty() || !seen.add(members.getFirst())) {
                continue;
            }
            if (!this.hasEnabledMember(bank)) {
                continue;
            }
            result.add(bank);
        }
        result.sort(Comparator.comparing(bank -> bank.getMemberPositions().isEmpty()
                ? BlockPos.ZERO : bank.getMemberPositions().getFirst()));
        return result;
    }

    private boolean hasEnabledMember(MercuryFluxBatteryBank bank) {
        if (this.level == null) {
            return false;
        }
        for (BlockPos pos : bank.getMemberPositions()) {
            if (!this.level.hasChunkAt(pos)) {
                continue;
            }
            BlockState state = this.level.getBlockState(pos);
            if (state.hasProperty(MercuryFluxBatteryBlock.ENABLED)
                    && state.getValue(MercuryFluxBatteryBlock.ENABLED)
                    && this.level.getBlockEntity(pos) instanceof MercuryFluxBatteryBlockEntity) {
                return true;
            }
        }
        return false;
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
        return this.isValidStructure(scan) && !this.coils(scan).isEmpty() && !this.distinctBanks(scan).isEmpty();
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
        List<MercuryFluxBatteryBank> banks = this.distinctBanks(scan);
        if (coils.isEmpty() || banks.isEmpty()) {
            this.setAllCoilsIdle(scan);
            return;
        }

        List<GrinderBlockEntity> grinders = MotionWork.partsOf(this.level, scan, ApparatusRole.GRINDER, GrinderBlockEntity.class);
        GrinderBlockEntity grinder = GrinderBlockEntity.firstWithWork(scan, this.level);
        if (grinder != null) {
            grinder.grind(MotionWork.speed(this.level, grinders, GrinderBlockEntity::hasWork));
        }
        int poweredGrinders = this.countPoweredGrinders(grinders);

        this.updateFullPauseState(banks);

        //Start new batches on idle coils, but only while not paused for full banks so a full bank does not consume input.
        if (!this.pausedFull) {
            for (ExcitationCoilBlockEntity coil : coils) {
                if (coil.job == null && coil.isEnabledByRedstone()) {
                    this.tryStartJob(coil, scan);
                }
            }
        }

        //Desired flux of every coil this tick
        int[] desired = new int[coils.size()];
        int totalDesired = 0;
        if (!this.pausedFull) {
            for (int i = 0; i < coils.size(); i++) {
                ExcitationCoilBlockEntity coil = coils.get(i);
                if (coil.job != null && coil.isEnabledByRedstone()) {
                    desired[i] = coil.desiredFluxThisTick(poweredGrinders);
                    totalDesired += desired[i];
                }
            }
        }

        int accepted = 0;
        if (totalDesired > 0) {
            int rotation = (int) Math.floorMod(this.level.getGameTime(), banks.size());
            accepted = CatalysationBankDistributor.insertFair(banks, totalDesired, rotation);
        }
        if (accepted > 0) {
            //Generation may have just filled the last free space; enter the paused state right away so the next tick
            //does not start jobs or generate again before the hysteresis threshold is reached.
            this.updateFullPauseState(banks);
        }

        int remainingAccepted = accepted;
        for (int i = 0; i < coils.size(); i++) {
            ExcitationCoilBlockEntity coil = coils.get(i);
            int credit = 0;
            if (coil.job != null && desired[i] > 0 && remainingAccepted > 0) {
                credit = Math.min(desired[i], remainingAccepted);
                remainingAccepted -= credit;
                coil.applyEmittedFlux(credit);
            }
            coil.setCoilActive(credit > 0);
            coil.syncVisualState(this.pausedFull ? null : this.nearestBatteryPos(scan, coil.getBlockPos()));
        }
        this.setChanged();
    }

    /**
     * Re-evaluates the full-bank pause state from the current banks. Pauses only when every bank is full; resumes when
     * aggregate free space reaches the hysteresis threshold, or when any single bank passes its own threshold so a
     * small drained bank is not starved beside a large full one.
     */
    private void updateFullPauseState(List<MercuryFluxBatteryBank> banks) {
        long totalCapacity = 0L;
        long totalFree = 0L;
        boolean anyBankReady = false;
        for (MercuryFluxBatteryBank bank : banks) {
            long capacity = Math.max(0L, bank.getCapacityAsLong());
            long free = Math.max(0L, capacity - bank.getAmountAsLong());
            totalCapacity += capacity;
            totalFree += free;
            if (capacity > 0L && free >= CatalysationConstants.resumeFreeFlux(capacity)) {
                anyBankReady = true;
            }
        }
        if (this.pausedFull) {
            if (totalFree > 0L
                    && (totalFree >= CatalysationConstants.resumeFreeFlux(totalCapacity) || anyBankReady)) {
                this.setPausedFull(false);
            }
        } else if (totalFree <= 0L) {
            this.setPausedFull(true);
        }
    }

    private void setPausedFull(boolean paused) {
        if (this.pausedFull == paused) {
            return;
        }
        this.pausedFull = paused;
        this.setChanged();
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
            this.syncVisualState(null);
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
            this.syncVisualState(this.syncedChargeTarget);
            master.syncVisualState(master.syncedChargeTarget);
        }
    }

    private void setAllCoilsIdle(@Nullable ApparatusNetwork scan) {
        this.setCoilActive(false);
        this.syncVisualState(null);
        if (scan == null || this.level == null) {
            return;
        }
        for (ExcitationCoilBlockEntity coil : this.coils(scan)) {
            coil.setCoilActive(false);
            coil.syncVisualState(null);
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

    private @Nullable BlockPos nearestBatteryPos(ApparatusNetwork scan, BlockPos from) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : this.batteryPositions(scan)) {
            double distance = pos.distSqr(from);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos;
            }
        }
        return best;
    }

    /**
     * Updates the synced shard visibility and light-arc target, sending a block update only on change.
     */
    public void syncVisualState(@Nullable BlockPos chargeTarget) {
        boolean loaded = this.computeLoaded();
        if (this.syncedLoaded == loaded && Objects.equals(this.syncedChargeTarget, chargeTarget)) {
            return;
        }
        this.syncedLoaded = loaded;
        this.syncedChargeTarget = chargeTarget;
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
        this.syncedChargeTarget = input.getLong("chargeTarget").map(BlockPos::of).orElse(null);
    }

    public void writeNetwork(ValueOutput output) {
        output.putBoolean("loaded", this.computeLoaded());
        if (this.syncedChargeTarget != null) {
            output.putLong("chargeTarget", this.syncedChargeTarget.asLong());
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
        this.pausedFull = input.getBooleanOr("pausedFull", false);
        this.syncedLoaded = this.computeLoaded();
        this.syncedChargeTarget = null;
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
    public ApparatusStatus evaluate(ApparatusNetwork network) {
        ApparatusStatus base = super.evaluate(network);
        if (base.valid() || !network.hasMixedMachines()) {
            return base;
        }
        if (network.getPartsWithRole(ApparatusRole.MERCURY_FLUX_BATTERY).isEmpty()
                || !network.getControllers().containsKey(MACHINE_TYPE.id())) {
            return base;
        }
        List<Component> otherMachines = new ArrayList<>();
        for (ApparatusMachineType type : network.getMachineTypes()) {
            if (!type.id().equals(MACHINE_TYPE.id())) {
                otherMachines.add(type.displayName());
            }
        }
        Component others = Component.empty();
        for (int i = 0; i < otherMachines.size(); i++) {
            if (i > 0) {
                others = others.copy().append(", ");
            }
            others = others.copy().append(otherMachines.get(i));
        }
        List<Component> problems = new ArrayList<>();
        problems.add(Component.translatable("theurgy.apparatus.catalysation.diagnostic.shared_bank", others)
                .withStyle(ChatFormatting.RED));
        problems.addAll(base.problems());
        return new ApparatusStatus(false, problems);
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
        if (!anyWork) {
            return Optional.empty();
        }
        boolean anyEnabled = coils.stream().anyMatch(ExcitationCoilBlockEntity::isEnabledByRedstone);
        if (!anyEnabled) {
            return Optional.of(Component.translatable("theurgy.apparatus.catalysation.blocked.redstone"));
        }
        if (this.pausedFull) {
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
        List<MercuryFluxBatteryBank> banks = master.distinctBanks(network);
        int activeJobs = 0;
        for (ExcitationCoilBlockEntity coil : coils) {
            if (coil.job != null) {
                activeJobs++;
            }
        }
        int rate = 0;
        if (!master.pausedFull && master.level != null) {
            int poweredGrinders = master.countPoweredGrinders(
                    MotionWork.partsOf(master.level, network, ApparatusRole.GRINDER, GrinderBlockEntity.class));
            for (ExcitationCoilBlockEntity coil : coils) {
                if (coil.job != null) {
                    int desired = coil.desiredFluxThisTick(poweredGrinders);
                    rate += desired;
                }
            }
        }
        return Component.translatable("theurgy.apparatus.catalysation.hud.status", rate, activeJobs, banks.size());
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
        int banks = master.distinctBanks(network).size();
        int activeJobs = 0;
        for (ExcitationCoilBlockEntity coil : coils) {
            if (coil.job != null) {
                activeJobs++;
            }
        }
        lines.add(Component.translatable("theurgy.apparatus.catalysation.status.parts",
                coils.size(), grinders, banks, activeJobs).withStyle(ChatFormatting.GRAY));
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
            ExcitationCoilBlockEntity.this.syncVisualState(ExcitationCoilBlockEntity.this.syncedChargeTarget);
        }

        @Override
        protected void onContentsChanged(int slot) {
            ExcitationCoilBlockEntity.this.setChanged();
        }
    }
}
