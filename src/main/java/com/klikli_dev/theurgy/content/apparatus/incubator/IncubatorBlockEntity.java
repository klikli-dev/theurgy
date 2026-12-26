// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.incubator;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.recipe.IncubationRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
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
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Controller of the incubator apparatus. An incubator placed on a heater is a tower, and each tower incubates one job
 * at a time.
 * <p>
 * A job takes one mercury, one salt and one sulfur from the vessels when it starts. The items are removed in one
 * transaction, so a tower never holds an item that another tower could claim. The job then progresses over the full
 * recipe time while the heater of its tower provides heat. The finished result is inserted into the collectors. If there
 * is no space, the job waits as finished.
 * <p>
 * Only the master processes the machine. It starts and progresses the jobs of all towers, each tower keeps its own job.
 */
public class IncubatorBlockEntity extends ApparatusControllerBlockEntity {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("incubator"))
            .require(ApparatusRole.INCUBATOR, 1)
            .require(ApparatusRole.HEATER, 1)
            .require(ApparatusRole.INCUBATOR_SALT_VESSEL, 1)
            .require(ApparatusRole.INCUBATOR_MERCURY_VESSEL, 1)
            .require(ApparatusRole.INCUBATOR_SULFUR_VESSEL, 1)
            .require(ApparatusRole.COLLECTOR, 1)
            .adjacent(ApparatusRole.INCUBATOR, Direction.DOWN, ApparatusRole.HEATER)
            .optional(ApparatusRole.BELLOWS)
            .build();

    /**
     * The job of this tower, if any. Stored on each incubator, as each tower is a parallel slot.
     */
    @Nullable
    private Job job;

    /**
     * Output of the legacy incubator, which kept finished items in its own inventory. Dropped into the world on the
     * first server tick after loading.
     */
    public final MonitoredItemStackHandler legacyOutput = new MonitoredItemStackHandler(1) {
    };

    public IncubatorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.INCUBATOR.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.INCUBATOR;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    /**
     * @return the first recipe that matches the given mercury, salt and sulfur, or empty if there is none
     */
    public static Optional<RecipeHolder<IncubationRecipe>> findRecipe(Level level, ItemStack mercury, ItemStack salt, ItemStack sulfur) {
        if (mercury.isEmpty() || salt.isEmpty() || sulfur.isEmpty()) {
            return Optional.empty();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.INCUBATION.get(), level).stream()
                .filter(holder -> holder.value().mercury().test(mercury)
                        && holder.value().salt().test(salt)
                        && holder.value().sulfur().test(sulfur))
                .findFirst();
    }

    public void tickServer() {
        this.serverTick();

        this.dropLegacyOutput();

        ApparatusControllerBlockEntity master = this.getMaster();
        if (master != this) {
            return;
        }

        ApparatusNetwork scan = this.getLastScan();
        if (!this.isRunning(scan)) {
            this.updateActiveStates(scan, Set.of());
            return;
        }

        List<IncubatorBlockEntity> towers = this.validTowers(scan);
        Set<BlockPos> working = new HashSet<>();
        for (IncubatorBlockEntity tower : towers) {
            if (tower.job == null) {
                this.startJob(tower, scan);
            }
            if (tower.progressJob()) {
                working.add(tower.getBlockPos());
            }
            if (tower.job != null && tower.job.finished && this.insertIntoCollectors(scan, tower.job.result, false)) {
                tower.job = null;
                tower.setChanged();
            }
        }
        this.updateActiveStates(scan, working);
    }

    private void dropLegacyOutput() {
        ItemStack stack = ItemUtil.getStack(this.legacyOutput, 0);
        if (!stack.isEmpty() && this.level != null && !this.level.isClientSide()) {
            BlockPos pos = this.getBlockPos();
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stack);
            this.legacyOutput.set(0, ItemResource.of(ItemStack.EMPTY), 0);
            this.setChanged();
        }
    }

    /**
     * @return true if the machine has all required parts and at least one valid tower, and is not mixed with another machine.
     */
    private boolean isRunning(@Nullable ApparatusNetwork scan) {
        if (scan == null || this.level == null || !scan.isComplete() || scan.hasMixedMachines()) {
            return false;
        }
        for (var required : MACHINE_TYPE.requiredRoles().entrySet()) {
            if (scan.getPartsWithRole(required.getKey()).size() < required.getValue()) {
                return false;
            }
        }
        return !this.validTowers(scan).isEmpty();
    }

    /**
     * @return the incubators that have a heater directly below them, sorted by position.
     */
    private List<IncubatorBlockEntity> validTowers(ApparatusNetwork scan) {
        List<IncubatorBlockEntity> towers = new ArrayList<>();
        if (this.level == null) {
            return towers;
        }
        List<BlockPos> positions = new ArrayList<>(scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of()));
        positions.sort(Comparator.naturalOrder());
        for (BlockPos pos : positions) {
            if (this.level.getBlockEntity(pos) instanceof IncubatorBlockEntity incubator
                    && scan.getPartsWithRole(ApparatusRole.HEATER).contains(pos.below())) {
                towers.add(incubator);
            }
        }
        return towers;
    }

    /**
     * @return the vessels with the given role, sorted by position. Empty vessels are included.
     */
    private List<IncubatorVesselBlockEntity> vesselsOf(ApparatusNetwork scan, ApparatusRole role) {
        List<BlockPos> positions = new ArrayList<>(scan.getPartsWithRole(role));
        positions.sort(Comparator.naturalOrder());
        List<IncubatorVesselBlockEntity> vessels = new ArrayList<>();
        for (BlockPos pos : positions) {
            if (this.level != null && this.level.getBlockEntity(pos) instanceof IncubatorVesselBlockEntity vessel) {
                vessels.add(vessel);
            }
        }
        return vessels;
    }

    private @Nullable AbstractHeaterBlockEntity heaterOf(IncubatorBlockEntity tower) {
        return tower.level != null && tower.level.getBlockEntity(tower.getBlockPos().below()) instanceof AbstractHeaterBlockEntity heater
                ? heater : null;
    }

    /**
     * Takes one mercury, one salt and one sulfur from the vessels for the first recipe that can be made from them, and
     * starts it on the given tower. The vessel items are removed in one transaction, or not at all.
     */
    private void startJob(IncubatorBlockEntity tower, ApparatusNetwork scan) {
        if (this.level == null) {
            return;
        }
        //a cold tower must not claim ingredients: it starts once its heater has heat (fuel or flux still burning counts)
        AbstractHeaterBlockEntity heater = this.heaterOf(tower);
        if (heater == null || !heater.hasHeatSource()) {
            return;
        }

        List<IncubatorVesselBlockEntity> mercuries = this.vesselsOf(scan, ApparatusRole.INCUBATOR_MERCURY_VESSEL);
        List<IncubatorVesselBlockEntity> salts = this.vesselsOf(scan, ApparatusRole.INCUBATOR_SALT_VESSEL);
        List<IncubatorVesselBlockEntity> sulfurs = this.vesselsOf(scan, ApparatusRole.INCUBATOR_SULFUR_VESSEL);
        //without an item in every kind no recipe can match, so the recipe walk is skipped
        if (allEmpty(mercuries) || allEmpty(salts) || allEmpty(sulfurs)) {
            return;
        }

        for (RecipeHolder<IncubationRecipe> holder : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.INCUBATION.get(), this.level)) {
            IncubationRecipe recipe = holder.value();
            IncubatorVesselBlockEntity mercury = firstMatching(mercuries, recipe.mercury()::test);
            IncubatorVesselBlockEntity salt = firstMatching(salts, recipe.salt()::test);
            IncubatorVesselBlockEntity sulfur = firstMatching(sulfurs, recipe.sulfur()::test);
            if (mercury == null || salt == null || sulfur == null) {
                continue;
            }

            ItemStack mercuryStack = mercury.getStack().copyWithCount(1);
            ItemStack saltStack = salt.getStack().copyWithCount(1);
            ItemStack sulfurStack = sulfur.getStack().copyWithCount(1);
            try (var tx = Transaction.openRoot()) {
                if (mercury.inputInventory.extract(0, ItemResource.of(mercuryStack), 1, tx) == 1
                        && salt.inputInventory.extract(0, ItemResource.of(saltStack), 1, tx) == 1
                        && sulfur.inputInventory.extract(0, ItemResource.of(sulfurStack), 1, tx) == 1) {
                    tx.commit();
                    tower.job = new Job(mercuryStack, saltStack, sulfurStack,
                            recipe.getResultItem(this.level.registryAccess()).copy(),
                            Math.max(1, recipe.time()));
                    tower.setChanged();
                    this.setChanged();
                    return;
                }
            }
        }
    }

    private static boolean allEmpty(List<IncubatorVesselBlockEntity> vessels) {
        return vessels.stream().allMatch(IncubatorVesselBlockEntity::isEmpty);
    }

    /**
     * @return true if the tower needs heat now: it progresses a job, or it would start one from the waiting ingredients
     */
    private boolean wantsHeat(IncubatorBlockEntity tower, boolean ingredientsWaiting) {
        return tower.job != null ? !tower.job.finished : ingredientsWaiting;
    }

    private static String noHeatKey(AbstractHeaterBlockEntity heater) {
        return heater instanceof MercurialHeaterBlockEntity
                ? "theurgy.apparatus.hud.error.heater.no_flux"
                : "theurgy.apparatus.hud.error.heater.no_fuel";
    }

    private static @Nullable IncubatorVesselBlockEntity firstMatching(List<IncubatorVesselBlockEntity> vessels, Predicate<ItemStack> ingredient) {
        for (IncubatorVesselBlockEntity vessel : vessels) {
            if (!vessel.isEmpty() && ingredient.test(vessel.getStack())) {
                return vessel;
            }
        }
        return null;
    }

    /**
     * Progresses the job of this tower by one tick, if it has one and its heater provides heat.
     *
     * @return true if the tower progressed this tick
     */
    private boolean progressJob() {
        Job current = this.job;
        if (current == null || current.finished) {
            return false;
        }
        AbstractHeaterBlockEntity heater = this.heaterOf(this);
        if (heater == null) {
            return false;
        }
        //bellows raise the heat: they burn fuel faster, and the job progresses faster
        double power = heater.getBellowsPower();
        if (!heater.tryProvideHeat(1 + AbstractHeaterBlockEntity.FUEL_RATE_PER_BELLOWS * power)) {
            return false;
        }

        current.progress += StageSpeed.speedFactor(1 + power);
        if (current.progress >= current.time) {
            current.finished = true;
        }
        this.setChanged();
        return true;
    }

    /**
     * Inserts the stack into the collectors of the network.
     *
     * @param simulate if true, nothing is changed, only whether the stack fits is returned
     * @return true if the whole stack fits (and was inserted, unless simulating)
     */
    private boolean insertIntoCollectors(ApparatusNetwork scan, ItemStack stack, boolean simulate) {
        if (this.level == null) {
            return false;
        }
        try (var tx = Transaction.openRoot()) {
            ItemStack remaining = stack.copy();
            BlockPos depositedPos = null;
            for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.COLLECTOR)) {
                if (remaining.isEmpty()) {
                    break;
                }
                if (this.level.getBlockEntity(pos) instanceof CollectorBlockEntity collector) {
                    int before = remaining.getCount();
                    for (int slot = 0; slot < collector.output.size() && !remaining.isEmpty(); slot++) {
                        remaining = ItemUtil.insertItemReturnRemaining(collector.output, slot, remaining, false, tx);
                    }
                    if (remaining.getCount() < before && depositedPos == null) {
                        depositedPos = pos;
                    }
                }
            }
            if (remaining.isEmpty() && !simulate) {
                tx.commit();
                if (depositedPos != null) {
                    this.level.playSound(null, depositedPos, SoundRegistry.APPARATUS_COLLECTOR_DEPOSIT.get(),
                            SoundSource.BLOCKS, 0.5F, 0.95F + this.level.getRandom().nextFloat() * 0.1F);
                }
                return true;
            }
            return remaining.isEmpty();
        }
    }

    /**
     * Sets the active state of every incubator of the machine: active while it progresses, for the smoke.
     */
    private void updateActiveStates(@Nullable ApparatusNetwork scan, Set<BlockPos> working) {
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of())) {
            if (this.level.getBlockEntity(pos) instanceof IncubatorBlockEntity incubator) {
                incubator.setActive(working.contains(pos));
            }
        }
    }

    private void setActive(boolean active) {
        BlockState state = this.getBlockState();
        if (this.level != null && state.getValue(IncubatorBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(IncubatorBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * @return true if this tower currently holds a job
     */
    public boolean hasJob() {
        return this.job != null;
    }

    /**
     * @return true if this tower holds a finished job that waits for space in the collectors
     */
    public boolean hasFinishedJob() {
        return this.job != null && this.job.finished;
    }

    /**
     * @return the progress of the job of this tower in ticks of the recipe time, 0 without a job
     */
    public double getJobProgress() {
        return this.job == null ? 0 : this.job.progress;
    }

    @Override
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        List<Component> lines = new ArrayList<>();
        if (this.level == null) {
            return lines;
        }
        List<IncubatorBlockEntity> towers = this.validTowers(network);
        lines.add(Component.translatable("theurgy.apparatus.incubator.towers", towers.size()).withStyle(ChatFormatting.GRAY));

        if (!this.isRunning(network)) {
            lines.add(Component.translatable("theurgy.apparatus.incubator.blocked.not_running").withStyle(ChatFormatting.YELLOW));
            return lines;
        }
        boolean ingredientsWaiting = this.hasCraftableVessels(network);
        for (IncubatorBlockEntity tower : towers) {
            AbstractHeaterBlockEntity heater = this.heaterOf(tower);
            if (heater != null && this.wantsHeat(tower, ingredientsWaiting) && !heater.hasHeatSource()) {
                lines.add(Component.translatable(heater.noHeatDiagnosticKey(), heater.getBlockPos().toShortString()).withStyle(ChatFormatting.YELLOW));
            }
        }
        List<ApparatusRole> emptyRoles = this.emptyVesselRoles(network);
        for (ApparatusRole role : emptyRoles) {
            lines.add(Component.translatable("theurgy.apparatus.incubator.blocked.vessel_empty",
                    role.displayName()).withStyle(ChatFormatting.YELLOW));
        }
        boolean anyJob = towers.stream().anyMatch(t -> t.job != null);
        if (!anyJob && emptyRoles.isEmpty() && !this.hasCraftableVessels(network)) {
            lines.add(Component.translatable("theurgy.apparatus.incubator.blocked.no_recipe").withStyle(ChatFormatting.YELLOW));
        }
        for (IncubatorBlockEntity tower : towers) {
            if (tower.job != null && tower.job.finished && !this.insertIntoCollectors(network, tower.job.result, true)) {
                lines.add(Component.translatable("theurgy.apparatus.incubator.blocked.collector_full").withStyle(ChatFormatting.YELLOW));
                break;
            }
        }
        return lines;
    }

    /**
     * @return the vessel roles in which no vessel holds an item
     */
    private List<ApparatusRole> emptyVesselRoles(ApparatusNetwork network) {
        List<ApparatusRole> empty = new ArrayList<>();
        for (ApparatusRole role : List.of(ApparatusRole.INCUBATOR_MERCURY_VESSEL, ApparatusRole.INCUBATOR_SALT_VESSEL, ApparatusRole.INCUBATOR_SULFUR_VESSEL)) {
            if (vesselsOf(network, role).stream().noneMatch(v -> !v.isEmpty())) {
                empty.add(role);
            }
        }
        return empty;
    }

    private boolean hasCraftableVessels(ApparatusNetwork network) {
        if (this.level == null) {
            return false;
        }
        for (IncubatorVesselBlockEntity mercury : vesselsOf(network, ApparatusRole.INCUBATOR_MERCURY_VESSEL)) {
            for (IncubatorVesselBlockEntity salt : vesselsOf(network, ApparatusRole.INCUBATOR_SALT_VESSEL)) {
                for (IncubatorVesselBlockEntity sulfur : vesselsOf(network, ApparatusRole.INCUBATOR_SULFUR_VESSEL)) {
                    if (findRecipe(this.level, mercury.getStack(), salt.getStack(), sulfur.getStack()).isPresent()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        if (this.level == null || !this.isRunning(network)) {
            return -1.0F;
        }
        float best = -1.0F;
        for (IncubatorBlockEntity tower : this.validTowers(network)) {
            Job j = tower.job;
            if (j != null) {
                float frac = Mth.clamp((float) (j.progress / j.time), 0.0F, 1.0F);
                if (frac > best) {
                    best = frac;
                }
            }
        }
        return best;
    }

    @Override
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        if (this.level == null || !this.isRunning(network)) {
            return Optional.empty();
        }
        BlockEntity lookedAtBe = this.level.getBlockEntity(lookedAtPos);
        if (lookedAtBe instanceof IncubatorVesselBlockEntity vessel) {
            //an empty vessel whose kind holds nothing at all blocks every job that needs it
            ApparatusRole role = vessel.getApparatusRole();
            if (vessel.isEmpty() && this.vesselsOf(network, role).stream().allMatch(IncubatorVesselBlockEntity::isEmpty)) {
                return Optional.of(Component.translatable("theurgy.apparatus.incubator.blocked.vessel_empty", role.displayName()));
            }
            return Optional.empty();
        }
        if (lookedAtBe instanceof AbstractHeaterBlockEntity heater) {
            return this.noHeatBlocker(network, heater);
        }
        if (lookedAtBe instanceof CollectorBlockEntity) {
            return this.collectorFullBlocker(network);
        }
        if (lookedAtBe instanceof IncubatorBlockEntity) {
            return this.machineBlocker(network);
        }
        return Optional.empty();
    }

    /**
     * @return the missing heat of the given heater, if a tower on it needs heat
     */
    private Optional<Component> noHeatBlocker(ApparatusNetwork network, AbstractHeaterBlockEntity heater) {
        boolean ingredientsWaiting = this.hasCraftableVessels(network);
        for (IncubatorBlockEntity tower : this.validTowers(network)) {
            if (this.heaterOf(tower) == heater && this.wantsHeat(tower, ingredientsWaiting) && !heater.hasHeatSource()) {
                return Optional.of(Component.translatable(noHeatKey(heater)));
            }
        }
        return Optional.empty();
    }

    private Optional<Component> collectorFullBlocker(ApparatusNetwork network) {
        for (IncubatorBlockEntity tower : this.validTowers(network)) {
            if (tower.job != null && tower.job.finished && !this.insertIntoCollectors(network, tower.job.result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.incubator.blocked.collector_full"));
            }
        }
        return Optional.empty();
    }

    /**
     * The most relevant reason the machine does not progress, in order: full collector, missing heat, empty vessel kind,
     * no matching recipe. Empty kinds and missing recipes only matter while no job holds ingredients.
     */
    private Optional<Component> machineBlocker(ApparatusNetwork network) {
        Optional<Component> collectorFull = this.collectorFullBlocker(network);
        if (collectorFull.isPresent()) {
            return collectorFull;
        }
        boolean ingredientsWaiting = this.hasCraftableVessels(network);
        for (IncubatorBlockEntity tower : this.validTowers(network)) {
            AbstractHeaterBlockEntity heater = this.heaterOf(tower);
            if (heater != null && this.wantsHeat(tower, ingredientsWaiting) && !heater.hasHeatSource()) {
                return Optional.of(Component.translatable(noHeatKey(heater)));
            }
        }

        boolean anyJob = this.validTowers(network).stream().anyMatch(t -> t.job != null);
        if (anyJob) {
            return Optional.empty();
        }
        List<ApparatusRole> emptyRoles = this.emptyVesselRoles(network);
        if (!emptyRoles.isEmpty()) {
            return Optional.of(Component.translatable("theurgy.apparatus.incubator.blocked.vessel_empty", emptyRoles.get(0).displayName()));
        }
        if (!ingredientsWaiting) {
            return Optional.of(Component.translatable("theurgy.apparatus.incubator.blocked.no_recipe"));
        }
        return Optional.empty();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);

        if (this.level == null) {
            return;
        }
        //items in progress go back as their ingredients, finished results go out as results
        if (this.job != null) {
            if (this.job.finished) {
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.job.result);
            } else {
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.job.mercury);
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.job.salt);
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.job.sulfur);
            }
        }
        ItemStack legacy = ItemUtil.getStack(this.legacyOutput, 0);
        if (!legacy.isEmpty()) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), legacy);
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);

        saveJob(output, "job", this.job);

        //legacy output is only dropped on the first tick, a save before that must keep it
        ValueOutput legacy = output.child("outputInventory");
        this.legacyOutput.serialize(legacy);
        if (legacy.isEmpty()) {
            output.discard("outputInventory");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);

        this.job = loadJob(input, "job");
        input.child("outputInventory").ifPresent(this.legacyOutput::deserialize);
    }

    private static void saveJob(ValueOutput output, String key, @Nullable Job job) {
        if (job == null) {
            output.discard(key);
            return;
        }
        ValueOutput jobOutput = output.child(key);
        jobOutput.store("mercury", ItemStack.CODEC, job.mercury);
        jobOutput.store("salt", ItemStack.CODEC, job.salt);
        jobOutput.store("sulfur", ItemStack.CODEC, job.sulfur);
        jobOutput.store("result", ItemStack.CODEC, job.result);
        jobOutput.putInt("time", job.time);
        jobOutput.putDouble("progress", job.progress);
        jobOutput.putBoolean("finished", job.finished);
    }

    private static @Nullable Job loadJob(ValueInput input, String key) {
        return input.child(key).flatMap(jobInput -> {
            Optional<ItemStack> mercury = jobInput.read("mercury", ItemStack.CODEC);
            Optional<ItemStack> salt = jobInput.read("salt", ItemStack.CODEC);
            Optional<ItemStack> sulfur = jobInput.read("sulfur", ItemStack.CODEC);
            Optional<ItemStack> result = jobInput.read("result", ItemStack.CODEC);
            if (mercury.isEmpty() || salt.isEmpty() || sulfur.isEmpty() || result.isEmpty()) {
                return Optional.empty();
            }
            Job loaded = new Job(mercury.get(), salt.get(), sulfur.get(), result.get(), jobInput.getIntOr("time", 1));
            loaded.progress = jobInput.getDoubleOr("progress", 0);
            loaded.finished = jobInput.getBooleanOr("finished", false);
            return Optional.of(loaded);
        }).orElse(null);
    }

    /**
     * A job of one tower: the ingredients it took from the vessels, the result, and its progress.
     */
    public static class Job {
        final ItemStack mercury;
        final ItemStack salt;
        final ItemStack sulfur;
        final ItemStack result;
        final int time;
        double progress = 0;
        boolean finished = false;

        Job(ItemStack mercury, ItemStack salt, ItemStack sulfur, ItemStack result, int time) {
            this.mercury = mercury;
            this.salt = salt;
            this.sulfur = sulfur;
            this.result = result;
            this.time = time;
        }
    }
}
