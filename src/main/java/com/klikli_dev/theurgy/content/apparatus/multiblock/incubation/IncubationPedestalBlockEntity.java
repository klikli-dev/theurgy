// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVisual;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.SignatureIncubationRecipe;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Controller of the incubation multiblock apparatus. Lives in the pedestal, the lower block of the apparatus.
 * <p>
 * Only the elected master runs the pipeline and holds the cached profile, conjunction jobs, coagulation jobs,
 * and exact integer-percent yield remainders. Each valid tower (a pedestal on a heater with glass on top) holds its
 * own in-flight incubation job. The job stays on the pedestal while the glass is removed, so it pauses and resumes.
 */
public class IncubationPedestalBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("incubation_chamber"))
            .require(ApparatusRole.INCUBATION_PEDESTAL, 1)
            .require(ApparatusRole.INCUBATION_CHAMBER, 1)
            .require(ApparatusRole.HEATER, 1)
            .require(ApparatusRole.SALT_VESSEL, 1)
            .require(ApparatusRole.MERCURY_VESSEL, 1)
            .require(ApparatusRole.SULFUR_VESSEL, 1)
            .require(ApparatusRole.SULFUR_REGULATOR, 1)
            .require(ApparatusRole.COLLECTOR, 1)
            .adjacent(ApparatusRole.INCUBATION_PEDESTAL, Direction.DOWN, ApparatusRole.HEATER)
            .adjacent(ApparatusRole.INCUBATION_CHAMBER, Direction.DOWN, ApparatusRole.INCUBATION_PEDESTAL)
            .optional(ApparatusRole.PELICAN_VESSEL)
            .optional(ApparatusRole.PELICAN_SIPHON)
            .optional(ApparatusRole.COAGULATION_MOLD)
            .optional(ApparatusRole.BELLOWS)
            .optional(ApparatusRole.FLUX_COIL)
            .build();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    /** Job currently incubating on this tower (persisted on every chamber). */
    @Nullable
    private IncubationJob incubation;

    /** Jobs in the conjunction stage keyed by pelican vessel position (master only). */
    private final Map<BlockPos, IncubationJob> conjunctionJobs = new HashMap<>();

    /** Jobs in the coagulation stage keyed by mold position (master only). */
    private final Map<BlockPos, IncubationJob> coagulationJobs = new HashMap<>();

    /** Exact accumulated yield remainder per result item ID in integer percent [0..99] (master only). */
    private final Map<Identifier, Integer> yieldRemainders = new HashMap<>();

    /** Coarse resync interval (ticks), kept below {@code CondensationVisual.MAX_INTERPOLATION_TICKS} (25). */
    private static final int PELICAN_RESYNC_INTERVAL_TICKS = 20;

    /** Last synced pelican visual signature and game tick per vessel (master only, in-memory). */
    private final Map<BlockPos, String> lastPelicanSyncSignature = new HashMap<>();
    private final Map<BlockPos, Long> lastPelicanSyncTick = new HashMap<>();

    /** Cached profile rebuilt on rescan or setting change; never performs per-tick recipe lookups. */
    @Nullable
    private CachedProfile profile;
    private boolean profileDirty = true;

    /** Synced client visual state on every chamber. */
    private int syncedEmbryoStage = 0;
    private ItemStack syncedPreviewItem = ItemStack.EMPTY;
    private int syncedYieldPercent = IncubationConstants.BASE_YIELD_PERCENT;
    private boolean syncedRecipeMatched = false;

    public IncubationPedestalBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.INCUBATION_PEDESTAL.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.INCUBATION_PEDESTAL;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        // the pedestal itself is static, the embryo animation is played by the glass chamber on top
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable IncubationPedestalBlockEntity getMasterChamber() {
        return this.getMaster() instanceof IncubationPedestalBlockEntity chamber ? chamber : null;
    }

    public void invalidateProfile() {
        this.profileDirty = true;
    }

    public @Nullable IncubationJob getIncubationJob() {
        return this.incubation;
    }

    public Map<BlockPos, IncubationJob> getConjunctionJobs() {
        return this.conjunctionJobs;
    }

    public Map<BlockPos, IncubationJob> getCoagulationJobs() {
        return this.coagulationJobs;
    }

    public int getYieldRemainder(Item item) {
        IncubationPedestalBlockEntity master = this.getMasterChamber();
        if (master == null) {
            master = this;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        return master.yieldRemainders.getOrDefault(id, 0);
    }

    public int getSyncedEmbryoStage() {
        return this.syncedEmbryoStage;
    }

    public ItemStack getSyncedPreviewItem() {
        return this.syncedPreviewItem;
    }

    public int getSyncedYieldPercent() {
        return this.syncedYieldPercent;
    }

    public boolean isSyncedRecipeMatched() {
        return this.syncedRecipeMatched;
    }

    public @Nullable CachedProfile getCachedProfile(@Nullable ApparatusNetwork network) {
        if (network == null) {
            return null;
        }
        if (this.profileDirty || this.profile == null) {
            this.profile = this.buildProfile(network);
            this.profileDirty = false;
        }
        return this.profile;
    }

    @Override
    public void rescan() {
        super.rescan();
        this.profileDirty = true;
    }

    public void tickServer() {
        this.serverTick();

        IncubationPedestalBlockEntity master = this.getMasterChamber();
        if (master == null || master != this) {
            this.handOverToMaster(master);
            return;
        }

        ApparatusNetwork scan = this.getLastScan();
        if (scan == null || this.level == null || !scan.isComplete() || scan.hasMixedMachines()) {
            this.setAllChambersActive(scan, false);
            this.syncChamberVisual(this, 0, ItemStack.EMPTY, IncubationConstants.BASE_YIELD_PERCENT, false);
            return;
        }

        CachedProfile prof = this.getCachedProfile(scan);
        if (prof == null) {
            return;
        }

        this.reconcileOrphanedJobs(prof);

        boolean hasRequiredParts = this.evaluate(scan).valid();
        ItemStack preview = prof.recipe != null ? prof.recipe.value().getResultItem(this.level.registryAccess()).copy() : ItemStack.EMPTY;
        boolean recipeMatched = prof.recipe != null;

        if (!hasRequiredParts) {
            this.setAllInactive(prof);
            this.setAllChambersActive(scan, false);
            for (IncubationPedestalBlockEntity tower : prof.towers) {
                this.syncChamberVisual(tower, computeEmbryoStage(tower.incubation), preview, prof.yieldPercent, recipeMatched);
            }
            return;
        }

        // 1. Advance conjunction stage (only when complete pelican pairs are present)
        boolean anyPelicanActive = false;
        int pelicanCount = prof.pelicans.size();
        if (pelicanCount > 0) {
            for (PelicanVesselBlockEntity pelican : prof.pelicans) {
                BlockPos pos = pelican.getBlockPos();
                if (!this.conjunctionJobs.containsKey(pos)
                        && prof.canStartBatch()
                        && this.hasEligibleTowerForStart(prof, prof.signature.mercury())) {
                    IncubationJob started = this.tryStartBatch(prof);
                    if (started != null) {
                        this.conjunctionJobs.put(pos, started);
                        this.setChanged();
                    }
                }
            }
            int activePelicans = 0;
            for (PelicanVesselBlockEntity pelican : prof.pelicans) {
                IncubationJob job = this.conjunctionJobs.get(pelican.getBlockPos());
                if (job != null && !job.done) {
                    activePelicans++;
                }
            }
            double perPelicanSpeed = activePelicans > 0 ? StageSpeed.speedFactor(pelicanCount) / activePelicans : 0.0;
            for (PelicanVesselBlockEntity pelican : prof.pelicans) {
                BlockPos pos = pelican.getBlockPos();
                IncubationJob job = this.conjunctionJobs.get(pos);
                if (job != null && !job.done) {
                    job.progress += perPelicanSpeed;
                    if (job.progress >= job.conjunctionTicks) {
                        job.done = true;
                        job.progress = 0;
                    }
                    pelican.setAssemblyActive(true);
                    this.pushPelicanColorVisual(pelican, job, perPelicanSpeed);
                    anyPelicanActive = true;
                    this.setChanged();
                } else if (job == null) {
                    pelican.setAssemblyActive(false);
                    pelican.clearCirculation();
                    this.lastPelicanSyncSignature.remove(pos);
                    this.lastPelicanSyncTick.remove(pos);
                } else {
                    pelican.setAssemblyActive(false);
                }
            }
            // Move finished conjunction jobs into free towers
            for (PelicanVesselBlockEntity pelican : prof.pelicans) {
                BlockPos pos = pelican.getBlockPos();
                IncubationJob job = this.conjunctionJobs.get(pos);
                if (job != null && job.done) {
                    IncubationPedestalBlockEntity targetTower = this.findFreeTower(prof, job.signature.mercury());
                    if (targetTower != null) {
                        int mixColor = finalMixColorOf(job);
                        float levelPx = PelicanVisual.vesselLevelPx(job.conjunctionTicks, job.conjunctionTicks, false);
                        pelican.setColorDraining(mixColor, levelPx, this.level.getGameTime());
                        this.lastPelicanSyncSignature.remove(pos);
                        this.lastPelicanSyncTick.remove(pos);
                        job.done = false;
                        job.progress = 0;
                        targetTower.incubation = job;
                        this.conjunctionJobs.remove(pos);
                        targetTower.setChanged();
                        this.setChanged();
                    }
                }
            }
        }

        // 2. Start direct incubation on free towers when no pelican pair is present
        if (pelicanCount == 0 && prof.canStartBatch()) {
            for (IncubationPedestalBlockEntity tower : prof.towers) {
                if (tower.incubation == null && this.isTowerReadyForTier(tower, prof.signature.mercury())) {
                    IncubationJob started = this.tryStartBatch(prof);
                    if (started == null) {
                        break;
                    }
                    tower.incubation = started;
                    tower.setChanged();
                    this.setChanged();
                }
            }
        }

        // 3. Advance incubation stage on every tower
        boolean anyTowerActive = false;
        for (IncubationPedestalBlockEntity tower : prof.towers) {
            boolean progressed = this.progressTower(tower);
            tower.setChamberActive(progressed);
            anyTowerActive |= progressed;
            this.syncChamberVisual(tower, computeEmbryoStage(tower.incubation), preview, prof.yieldPercent, recipeMatched);
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.INCUBATION_PEDESTAL)) {
            if (this.level.getBlockEntity(pos) instanceof IncubationPedestalBlockEntity chamber && !prof.towers.contains(chamber)) {
                chamber.setChamberActive(false);
            }
        }

        // 4. Coagulation stage (when molds exist) or direct collector output
        int moldCount = prof.molds.size();
        if (moldCount > 0) {
            // Move finished tower jobs into free molds
            for (CoagulationMoldBlockEntity mold : prof.molds) {
                BlockPos pos = mold.getBlockPos();
                if (!this.coagulationJobs.containsKey(pos)) {
                    for (IncubationPedestalBlockEntity tower : prof.towers) {
                        if (tower.incubation != null && tower.incubation.done) {
                            IncubationJob job = tower.incubation;
                            job.done = false;
                            job.progress = 0;
                            this.coagulationJobs.put(pos, job);
                            tower.incubation = null;
                            tower.setChanged();
                            this.setChanged();
                            break;
                        }
                    }
                }
            }

            int activeMolds = 0;
            for (CoagulationMoldBlockEntity mold : prof.molds) {
                IncubationJob job = this.coagulationJobs.get(mold.getBlockPos());
                if (job != null && !job.done) {
                    activeMolds++;
                }
            }
            double perMoldSpeed = activeMolds > 0 ? StageSpeed.speedFactor(moldCount) / activeMolds : 0.0;
            for (CoagulationMoldBlockEntity mold : prof.molds) {
                BlockPos pos = mold.getBlockPos();
                IncubationJob job = this.coagulationJobs.get(pos);
                boolean moldActive = false;
                if (job != null) {
                    if (!job.done) {
                        job.progress += perMoldSpeed;
                        moldActive = true;
                        if (job.progress >= job.coagulationTicks) {
                            job.done = true;
                        }
                        this.setChanged();
                    }
                    if (job.done && this.tryOutputJob(prof, job)) {
                        this.coagulationJobs.remove(pos);
                        this.setChanged();
                    }
                }
                mold.setApparatusActive(moldActive);
            }
        } else {
            // Direct output from finished towers to collectors
            for (IncubationPedestalBlockEntity tower : prof.towers) {
                if (tower.incubation != null && tower.incubation.done) {
                    if (this.tryOutputJob(prof, tower.incubation)) {
                        tower.incubation = null;
                        tower.setChanged();
                        this.setChanged();
                    }
                }
            }
        }

        // 5. Update active state on regulators (visual glow while machine works)
        boolean working = anyPelicanActive || anyTowerActive || !this.coagulationJobs.isEmpty();
        for (SulfurRegulatorBlockEntity reg : prof.regulators) {
            reg.setApparatusActive(working);
        }
    }

    private void handOverToMaster(@Nullable IncubationPedestalBlockEntity master) {
        if (!this.isDrivenByMaster(master)) {
            this.setChamberActive(false);
        }
        if (master == null || this.level == null) {
            return;
        }
        if (!this.conjunctionJobs.isEmpty()) {
            this.conjunctionJobs.forEach((pos, job) -> master.conjunctionJobs.putIfAbsent(pos, job));
            this.conjunctionJobs.clear();
            master.setChanged();
            this.setChanged();
        }
        if (!this.coagulationJobs.isEmpty()) {
            this.coagulationJobs.forEach((pos, job) -> master.coagulationJobs.putIfAbsent(pos, job));
            this.coagulationJobs.clear();
            master.setChanged();
            this.setChanged();
        }
        if (!this.yieldRemainders.isEmpty()) {
            this.yieldRemainders.forEach((id, rem) -> master.yieldRemainders.merge(id, rem, Integer::sum));
            this.yieldRemainders.clear();
            master.setChanged();
            this.setChanged();
        }
    }

    private void reconcileOrphanedJobs(CachedProfile prof) {
        if (this.level == null) {
            return;
        }
        var pelicanPositions = prof.pelicans.stream().map(PelicanVesselBlockEntity::getBlockPos).toList();
        this.conjunctionJobs.entrySet().removeIf(entry -> {
            if (!pelicanPositions.contains(entry.getKey())) {
                this.dropJobIngredients(entry.getKey(), entry.getValue());
                this.lastPelicanSyncSignature.remove(entry.getKey());
                this.lastPelicanSyncTick.remove(entry.getKey());
                // A pelican that was only cut off (not broken) must not keep showing the lost batch.
                if (this.level.hasChunkAt(entry.getKey())
                        && this.level.getBlockEntity(entry.getKey()) instanceof PelicanVesselBlockEntity pelican) {
                    pelican.clearAll();
                }
                return true;
            }
            return false;
        });
        var moldPositions = prof.molds.stream().map(CoagulationMoldBlockEntity::getBlockPos).toList();
        this.coagulationJobs.entrySet().removeIf(entry -> {
            if (!moldPositions.contains(entry.getKey())) {
                this.dropJobIngredients(entry.getKey(), entry.getValue());
                return true;
            }
            return false;
        });
    }

    private void setAllInactive(CachedProfile prof) {
        for (IncubationPedestalBlockEntity tower : prof.towers) {
            tower.setChamberActive(false);
        }
        for (PelicanVesselBlockEntity pelican : prof.pelicans) {
            BlockPos pos = pelican.getBlockPos();
            pelican.setAssemblyActive(false);
            if (!this.conjunctionJobs.containsKey(pos)) {
                pelican.clearCirculation();
            } else {
                pelican.freeze();
            }
            this.lastPelicanSyncSignature.remove(pos);
            this.lastPelicanSyncTick.remove(pos);
        }
        for (CoagulationMoldBlockEntity mold : prof.molds) {
            mold.setApparatusActive(false);
        }
        for (SulfurRegulatorBlockEntity reg : prof.regulators) {
            reg.setApparatusActive(false);
        }
    }

    private void dropJobIngredients(BlockPos pos, IncubationJob job) {
        if (this.level == null) {
            return;
        }
        for (ItemStack stack : job.consumed) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    /**
     * Atomically takes 1 salt, 1 mercury, and the dialed parts for each regulator across all sulfur
     * vessels locked to that aspect, all in one transaction. Returns null if any ingredient is insufficient.
     */
    private @Nullable IncubationJob tryStartBatch(CachedProfile prof) {
        if (this.level == null || !prof.canStartBatch() || prof.saltVessel == null || prof.mercuryVessel == null || prof.recipe == null || prof.signature == null) {
            return null;
        }

        List<ItemStack> consumed = new ArrayList<>();
        try (var tx = Transaction.openRoot()) {
            ItemStack saltStack = prof.saltVessel.getStoredStack();
            if (prof.saltVessel.extractInTransaction(1, tx) != 1) {
                return null;
            }
            consumed.add(saltStack.copyWithCount(1));

            ItemStack mercuryStack = prof.mercuryVessel.getStoredStack();
            if (prof.mercuryVessel.extractInTransaction(1, tx) != 1) {
                return null;
            }
            consumed.add(mercuryStack.copyWithCount(1));

            for (SulfurRegulatorBlockEntity reg : prof.regulators) {
                SulfurAspect aspect = reg.getAspect();
                if (aspect == null) {
                    return null;
                }
                int remaining = reg.getDial();
                List<SulfurVesselBlockEntity> vessels = prof.sulfurVesselsByAspect.getOrDefault(aspect, List.of());
                for (SulfurVesselBlockEntity vessel : vessels) {
                    if (remaining <= 0) {
                        break;
                    }
                    ItemStack sulfurStack = vessel.getStoredStack();
                    if (sulfurStack.isEmpty()) {
                        continue;
                    }
                    int take = Math.min(remaining, sulfurStack.getCount());
                    int extracted = vessel.extractInTransaction(take, tx);
                    if (extracted > 0) {
                        consumed.add(sulfurStack.copyWithCount(extracted));
                        remaining -= extracted;
                    }
                }
                if (remaining > 0) {
                    return null;
                }
            }

            tx.commit();
        }

        SignatureIncubationRecipe recipe = prof.recipe.value();
        int totalTime = Math.max(1, recipe.time());
        boolean hasPelican = !prof.pelicans.isEmpty();
        boolean hasMold = !prof.molds.isEmpty();
        int conjunctionTicks = hasPelican ? Math.max(1, (int) Math.round(totalTime * IncubationConstants.CONJUNCTION_SHARE)) : 0;
        int coagulationTicks = hasMold ? Math.max(1, (int) Math.round(totalTime * IncubationConstants.COAGULATION_SHARE)) : 0;
        int incubationTicks = Math.max(1, totalTime - conjunctionTicks - coagulationTicks);
        ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();

        return new IncubationJob(prof.signature, result, prof.yieldPercent, conjunctionTicks, incubationTicks, coagulationTicks, consumed);
    }

    private boolean progressTower(IncubationPedestalBlockEntity tower) {
        IncubationJob job = tower.incubation;
        if (job == null || job.done) {
            this.setFluxCoilsActive(tower, false);
            return false;
        }
        AbstractHeaterBlockEntity heater = this.heaterOf(tower);
        if (heater == null) {
            this.setFluxCoilsActive(tower, false);
            return false;
        }

        MercuryTier requiredTier = job.signature.mercury();
        double bellowsPower = heater.getBellowsPower();
        boolean isMercurial = heater instanceof MercurialHeaterBlockEntity;

        if (requiredTier == MercuryTier.REFINED && !isMercurial && bellowsPower <= 0.0) {
            this.setFluxCoilsActive(tower, false);
            return false;
        }

        FluxCoilBlockEntity usedCoil = null;
        if (requiredTier == MercuryTier.SUBLIMATED) {
            if (!isMercurial) {
                this.setFluxCoilsActive(tower, false);
                return false;
            }
            usedCoil = this.findFluxCoilWithFlux(tower, IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK);
            if (usedCoil == null) {
                this.setFluxCoilsActive(tower, false);
                return false;
            }
        }

        if (!heater.tryProvideHeat(1 + AbstractHeaterBlockEntity.FUEL_RATE_PER_BELLOWS * bellowsPower)) {
            this.setFluxCoilsActive(tower, false);
            return false;
        }

        if (usedCoil != null) {
            if (!usedCoil.tryConsumeFlux(IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK)) {
                this.setFluxCoilsActive(tower, false);
                return false;
            }
            usedCoil.setApparatusActive(true);
            for (FluxCoilBlockEntity other : this.adjacentFluxCoils(tower)) {
                if (other != usedCoil) {
                    other.setApparatusActive(false);
                }
            }
        } else {
            this.setFluxCoilsActive(tower, false);
        }

        job.progress += StageSpeed.speedFactor(1 + bellowsPower);
        if (job.progress >= job.incubationTicks) {
            job.done = true;
        }
        tower.setChanged();
        return true;
    }

    /**
     * Exact deterministic integer-percent yield accumulator.
     * Only consumes the job when any produced whole items fit into the collectors.
     */
    private boolean tryOutputJob(CachedProfile prof, IncubationJob job) {
        if (this.level == null) {
            return false;
        }
        Identifier itemId = BuiltInRegistries.ITEM.getKey(job.result.getItem());
        int currentRem = this.yieldRemainders.getOrDefault(itemId, 0);
        int baseCount = Math.max(1, job.result.getCount());
        int totalPercent = currentRem + job.yieldPercent * baseCount;
        int wholeItems = totalPercent / 100;
        int nextRem = totalPercent % 100;

        if (wholeItems > 0) {
            ItemStack toInsert = job.result.copyWithCount(wholeItems);
            if (!this.insertIntoCollectors(prof.collectors, toInsert, false)) {
                return false;
            }
        }

        if (nextRem > 0) {
            this.yieldRemainders.put(itemId, nextRem);
        } else {
            this.yieldRemainders.remove(itemId);
        }
        return true;
    }

    private boolean insertIntoCollectors(List<CollectorBlockEntity> collectors, ItemStack stack, boolean simulate) {
        if (this.level == null || stack.isEmpty()) {
            return true;
        }
        try (var tx = Transaction.openRoot()) {
            ItemStack remaining = stack.copy();
            BlockPos depositedPos = null;
            for (CollectorBlockEntity collector : collectors) {
                if (remaining.isEmpty()) {
                    break;
                }
                int before = remaining.getCount();
                for (int slot = 0; slot < collector.output.size() && !remaining.isEmpty(); slot++) {
                    remaining = ItemUtil.insertItemReturnRemaining(collector.output, slot, remaining, false, tx);
                }
                if (remaining.getCount() < before && depositedPos == null) {
                    depositedPos = collector.getBlockPos();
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

    private @Nullable AbstractHeaterBlockEntity heaterOf(IncubationPedestalBlockEntity tower) {
        return tower.level != null && tower.level.getBlockEntity(tower.getBlockPos().below()) instanceof AbstractHeaterBlockEntity heater
                ? heater : null;
    }

    private List<FluxCoilBlockEntity> adjacentFluxCoils(IncubationPedestalBlockEntity tower) {
        List<FluxCoilBlockEntity> coils = new ArrayList<>();
        if (tower.level == null) {
            return coils;
        }
        BlockPos lowerPos = tower.getBlockPos();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = lowerPos.relative(dir);
            if (tower.level.hasChunkAt(neighbor) && tower.level.getBlockEntity(neighbor) instanceof FluxCoilBlockEntity coil
                    && coil.isFacing(lowerPos)) {
                coils.add(coil);
            }
        }
        return coils;
    }

    private @Nullable FluxCoilBlockEntity findFluxCoilWithFlux(IncubationPedestalBlockEntity tower, int needed) {
        for (FluxCoilBlockEntity coil : this.adjacentFluxCoils(tower)) {
            if (coil.hasFlux(needed)) {
                return coil;
            }
        }
        return null;
    }

    private void setFluxCoilsActive(IncubationPedestalBlockEntity tower, boolean active) {
        for (FluxCoilBlockEntity coil : this.adjacentFluxCoils(tower)) {
            coil.setApparatusActive(active);
        }
    }

    private boolean isTowerReadyForTier(IncubationPedestalBlockEntity tower, MercuryTier requiredTier) {
        AbstractHeaterBlockEntity heater = this.heaterOf(tower);
        if (heater == null || !heater.hasHeatSource()) {
            return false;
        }
        return switch (requiredTier) {
            case CRUDE -> true;
            case REFINED -> (heater instanceof MercurialHeaterBlockEntity) || heater.getBellowsPower() > 0.0;
            case SUBLIMATED -> (heater instanceof MercurialHeaterBlockEntity)
                    && this.findFluxCoilWithFlux(tower, IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK) != null;
        };
    }

    private boolean hasEligibleTowerForStart(CachedProfile prof, MercuryTier tier) {
        for (IncubationPedestalBlockEntity tower : prof.towers) {
            if (tower.incubation == null && this.isTowerReadyForTier(tower, tier)) {
                return true;
            }
        }
        return false;
    }

    private @Nullable IncubationPedestalBlockEntity findFreeTower(CachedProfile prof, MercuryTier tier) {
        IncubationPedestalBlockEntity fallback = null;
        for (IncubationPedestalBlockEntity tower : prof.towers) {
            if (tower.incubation == null) {
                if (this.isTowerReadyForTier(tower, tier)) {
                    return tower;
                }
                if (fallback == null) {
                    fallback = tower;
                }
            }
        }
        return fallback;
    }

    private void setChamberActive(boolean active) {
        BlockState state = this.getBlockState();
        if (this.level != null && state.hasProperty(IncubationPedestalBlock.ACTIVE)
                && state.getValue(IncubationPedestalBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(IncubationPedestalBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private void setAllChambersActive(@Nullable ApparatusNetwork scan, boolean active) {
        this.setChamberActive(active);
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.INCUBATION_PEDESTAL)) {
            if (this.level.getBlockEntity(pos) instanceof IncubationPedestalBlockEntity chamber) {
                chamber.setChamberActive(active);
            }
        }
    }

    private void syncChamberVisual(IncubationPedestalBlockEntity chamber, int embryoStage, ItemStack preview, int yieldPercent, boolean recipeMatched) {
        boolean changed = chamber.syncedEmbryoStage != embryoStage
                || chamber.syncedYieldPercent != yieldPercent
                || chamber.syncedRecipeMatched != recipeMatched
                || !ItemStack.isSameItemSameComponents(chamber.syncedPreviewItem, preview);
        if (changed) {
            chamber.syncedEmbryoStage = embryoStage;
            chamber.syncedYieldPercent = yieldPercent;
            chamber.syncedRecipeMatched = recipeMatched;
            chamber.syncedPreviewItem = preview.isEmpty() ? ItemStack.EMPTY : preview.copyWithCount(1);
            chamber.setChanged();
            if (chamber.level != null && !chamber.level.isClientSide()) {
                BlockState state = chamber.getBlockState();
                chamber.level.sendBlockUpdated(chamber.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static int computeEmbryoStage(@Nullable IncubationJob job) {
        if (job == null) {
            return 0;
        }
        if (job.done) {
            return IncubationConstants.MAX_FILL_STAGE;
        }
        if (job.incubationTicks <= 0) {
            return 1;
        }
        double frac = Mth.clamp(job.progress / job.incubationTicks, 0.0, 1.0);
        return Mth.clamp((int) Math.floor(frac * IncubationConstants.MAX_FILL_STAGE) + 1, 1, IncubationConstants.MAX_FILL_STAGE);
    }

    private static int finalMixColorOf(IncubationJob job) {
        var sulfur = job.signature.aspects();
        int[] colors = new int[sulfur.size()];
        int[] weights = new int[sulfur.size()];
        int i = 0;
        for (var entry : sulfur.entrySet()) {
            colors[i] = entry.getKey().color();
            weights[i] = entry.getValue();
            i++;
        }
        return PelicanVisual.mixOklabWeighted(colors, weights);
    }

    private void pushPelicanColorVisual(PelicanVesselBlockEntity pelican, IncubationJob job, double speedPerTick) {
        if (this.level == null) {
            return;
        }
        var sulfur = job.signature.aspects();
        int size = sulfur.size();
        int[] colors = new int[size];
        int[] weights = new int[size];
        StringBuilder sigBuilder = new StringBuilder();
        int i = 0;
        for (var entry : sulfur.entrySet()) {
            colors[i] = entry.getKey().color();
            weights[i] = entry.getValue();
            sigBuilder.append(colors[i]).append(':').append(weights[i]).append(',');
            i++;
        }
        int safeTicks = Math.max(1, job.conjunctionTicks);
        double progressPerTick = job.done ? 0.0 : speedPerTick;
        sigBuilder.append('|').append(safeTicks).append('|').append(job.done)
                .append('|').append(Math.round(progressPerTick * 1000.0));
        String signature = sigBuilder.toString();

        BlockPos pos = pelican.getBlockPos();
        long now = this.level.getGameTime();
        Long lastSyncTick = this.lastPelicanSyncTick.get(pos);
        // Mirror SalAmmoniacAccumulatorBlockEntity.syncPelicans: resync immediately on signature change,
        // unfreeze, or missing bookkeeping, and coarsely every 20 ticks (below MAX_INTERPOLATION_TICKS = 25).
        boolean frozen = !job.done && pelican.hasColorVisual() && pelican.getVisualProgressPerTick() == 0.0;
        if (!frozen && signature.equals(this.lastPelicanSyncSignature.get(pos))
                && lastSyncTick != null && now - lastSyncTick < PELICAN_RESYNC_INTERVAL_TICKS) {
            return;
        }
        pelican.applyColorVisualSnapshot(
                colors,
                weights,
                job.done ? safeTicks : job.progress,
                safeTicks,
                progressPerTick,
                !job.done,
                job.done
        );
        this.lastPelicanSyncSignature.put(pos, signature);
        this.lastPelicanSyncTick.put(pos, now);
    }

    private CachedProfile buildProfile(ApparatusNetwork network) {
        List<IncubationPedestalBlockEntity> towers = new ArrayList<>();
        SaltVesselBlockEntity saltVessel = null;
        int saltCount = 0;
        MercuryVesselBlockEntity mercuryVessel = null;
        int mercuryCount = 0;
        Map<SulfurAspect, List<SulfurVesselBlockEntity>> sulfurVesselsByAspect = new EnumMap<>(SulfurAspect.class);
        List<SulfurRegulatorBlockEntity> regulators = new ArrayList<>();
        List<PelicanVesselBlockEntity> pelicans = new ArrayList<>();
        List<CoagulationMoldBlockEntity> molds = new ArrayList<>();
        List<CollectorBlockEntity> collectors = new ArrayList<>();

        if (this.level != null) {
            List<BlockPos> chamberPositions = new ArrayList<>(network.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of()));
            chamberPositions.sort(Comparator.naturalOrder());
            var heaters = network.getPartsWithRole(ApparatusRole.HEATER);
            var glasses = network.getPartsWithRole(ApparatusRole.INCUBATION_CHAMBER);
            for (BlockPos pos : chamberPositions) {
                // a tower needs a heater below and the glass on top, otherwise its job stays paused on the pedestal
                if (this.level.getBlockEntity(pos) instanceof IncubationPedestalBlockEntity chamber
                        && heaters.contains(pos.below()) && glasses.contains(pos.above())) {
                    towers.add(chamber);
                }
            }

            for (BlockPos pos : network.getPartsWithRole(ApparatusRole.SALT_VESSEL).stream().sorted().toList()) {
                if (this.level.getBlockEntity(pos) instanceof SaltVesselBlockEntity vessel) {
                    saltCount++;
                    if (saltVessel == null) {
                        saltVessel = vessel;
                    }
                }
            }

            for (BlockPos pos : network.getPartsWithRole(ApparatusRole.MERCURY_VESSEL).stream().sorted().toList()) {
                if (this.level.getBlockEntity(pos) instanceof MercuryVesselBlockEntity vessel) {
                    mercuryCount++;
                    if (mercuryVessel == null) {
                        mercuryVessel = vessel;
                    }
                }
            }

            for (BlockPos pos : network.getPartsWithRole(ApparatusRole.SULFUR_VESSEL).stream().sorted().toList()) {
                if (this.level.getBlockEntity(pos) instanceof SulfurVesselBlockEntity vessel) {
                    SulfurAspect locked = vessel.getLocked();
                    if (locked != null) {
                        sulfurVesselsByAspect.computeIfAbsent(locked, ignored -> new ArrayList<>()).add(vessel);
                    }
                }
            }

            for (BlockPos pos : network.getPartsWithRole(ApparatusRole.SULFUR_REGULATOR).stream().sorted().toList()) {
                if (this.level.getBlockEntity(pos) instanceof SulfurRegulatorBlockEntity reg) {
                    regulators.add(reg);
                }
            }

            var siphons = network.getPartsWithRole(ApparatusRole.PELICAN_SIPHON);
            for (BlockPos pos : network.getPartsWithRole(ApparatusRole.PELICAN_VESSEL).stream().sorted().toList()) {
                if (this.level.getBlockEntity(pos) instanceof PelicanVesselBlockEntity vessel
                        && vessel.isPairComplete() && siphons.contains(vessel.getSiphonPos())) {
                    pelicans.add(vessel);
                }
            }

            for (BlockPos pos : network.getPartsWithRole(ApparatusRole.COAGULATION_MOLD).stream().sorted().toList()) {
                if (this.level.getBlockEntity(pos) instanceof CoagulationMoldBlockEntity mold) {
                    molds.add(mold);
                }
            }

            for (BlockPos pos : network.getPartsWithRole(ApparatusRole.COLLECTOR).stream().sorted().toList()) {
                if (this.level.getBlockEntity(pos) instanceof CollectorBlockEntity collector) {
                    collectors.add(collector);
                }
            }
        }

        int yieldPercent = IncubationConstants.computeYieldPercent(!pelicans.isEmpty(), !molds.isEmpty());
        Component configError = null;
        IncubationSignature signature = null;
        RecipeHolder<SignatureIncubationRecipe> recipe = null;

        if (saltCount > 1) {
            configError = Component.translatable("theurgy.apparatus.incubation.blocked.too_many_salt_vessels", saltCount);
        } else if (mercuryCount > 1) {
            configError = Component.translatable("theurgy.apparatus.incubation.blocked.too_many_mercury_vessels", mercuryCount);
        } else if (regulators.size() > IncubationConstants.MAX_REGULATORS) {
            configError = Component.translatable("theurgy.apparatus.incubation.blocked.too_many_regulators",
                    regulators.size(), IncubationConstants.MAX_REGULATORS);
        } else if (saltVessel == null || saltVessel.getLocked() == null) {
            configError = Component.translatable("theurgy.apparatus.incubation.blocked.salt_unset");
        } else if (mercuryVessel == null || mercuryVessel.getLocked() == null) {
            configError = Component.translatable("theurgy.apparatus.incubation.blocked.mercury_unset");
        } else if (regulators.isEmpty()) {
            configError = Component.translatable("theurgy.apparatus.incubation.blocked.no_regulators");
        } else {
            EnumMap<SulfurAspect, Integer> aspects = new EnumMap<>(SulfurAspect.class);
            for (SulfurRegulatorBlockEntity reg : regulators) {
                SulfurAspect aspect = reg.getAspect();
                if (aspect == null) {
                    configError = Component.translatable("theurgy.apparatus.incubation.blocked.regulator_unset");
                    break;
                }
                if (aspects.put(aspect, reg.getDial()) != null) {
                    configError = Component.translatable("theurgy.apparatus.incubation.blocked.duplicate_aspect",
                            Component.translatable(aspect.translationKey()));
                    break;
                }
            }
            if (configError == null && this.level != null) {
                SaltDomain salt = saltVessel.getLocked();
                MercuryTier mercury = mercuryVessel.getLocked();
                signature = new IncubationSignature(salt, mercury, aspects);
                recipe = TheurgyRecipeManager.get().getSignatureIncubationRecipe(signature, this.level).orElse(null);
            }
        }

        return new CachedProfile(towers, saltVessel, mercuryVessel, sulfurVesselsByAspect, regulators, pelicans, molds, collectors,
                yieldPercent, configError, signature, recipe);
    }

    public @Nullable Component getBlockerMessage(ApparatusNetwork network) {
        CachedProfile prof = this.getCachedProfile(network);
        if (prof == null || this.level == null) {
            return null;
        }
        if (prof.configError != null) {
            return prof.configError;
        }
        if (this.hasPedestalWithoutGlass(network)) {
            return Component.translatable("theurgy.apparatus.incubation.blocked.no_glass");
        }
        if (prof.signature == null || prof.recipe == null) {
            return Component.translatable("theurgy.apparatus.incubation.blocked.no_recipe");
        }
        // Full collector stall check
        for (CoagulationMoldBlockEntity mold : prof.molds) {
            IncubationJob job = this.coagulationJobs.get(mold.getBlockPos());
            if (job != null && job.done && !this.canFitOutput(prof, job)) {
                return Component.translatable("theurgy.apparatus.incubation.blocked.collector_full");
            }
        }
        if (prof.molds.isEmpty()) {
            for (IncubationPedestalBlockEntity tower : prof.towers) {
                if (tower.incubation != null && tower.incubation.done && !this.canFitOutput(prof, tower.incubation)) {
                    return Component.translatable("theurgy.apparatus.incubation.blocked.collector_full");
                }
            }
        }
        // Missing ingredient check
        if (prof.saltVessel != null && prof.saltVessel.getStoredCount() < 1) {
            return Component.translatable("theurgy.apparatus.incubation.blocked.not_enough",
                    Component.translatable(prof.signature.salt().translationKey()));
        }
        if (prof.mercuryVessel != null && prof.mercuryVessel.getStoredCount() < 1) {
            return Component.translatable("theurgy.apparatus.incubation.blocked.not_enough",
                    Component.translatable(prof.signature.mercury().translationKey()));
        }
        for (SulfurRegulatorBlockEntity reg : prof.regulators) {
            SulfurAspect aspect = reg.getAspect();
            if (aspect == null) {
                return Component.translatable("theurgy.apparatus.incubation.blocked.regulator_unset");
            }
            List<SulfurVesselBlockEntity> vessels = prof.sulfurVesselsByAspect.getOrDefault(aspect, List.of());
            if (vessels.isEmpty()) {
                return Component.translatable("theurgy.apparatus.incubation.blocked.no_sulfur_vessel",
                        Component.translatable(aspect.translationKey()));
            }
            int available = 0;
            for (SulfurVesselBlockEntity vessel : vessels) {
                available += vessel.getStoredCount();
            }
            if (available < reg.getDial()) {
                return Component.translatable("theurgy.apparatus.incubation.blocked.not_enough",
                        Component.translatable(aspect.translationKey()));
            }
        }
        // Tier gate check on towers
        MercuryTier requiredTier = prof.signature.mercury();
        boolean anyReady = false;
        Component towerError = null;
        for (IncubationPedestalBlockEntity tower : prof.towers) {
            AbstractHeaterBlockEntity heater = this.heaterOf(tower);
            if (heater == null) {
                continue;
            }
            if (!heater.hasHeatSource()) {
                towerError = Component.translatable("theurgy.apparatus.incubation.blocked.cold");
                continue;
            }
            boolean isMercurial = heater instanceof MercurialHeaterBlockEntity;
            if (requiredTier == MercuryTier.REFINED && !isMercurial && heater.getBellowsPower() <= 0.0) {
                towerError = Component.translatable("theurgy.apparatus.incubation.blocked.needs_heat_tier",
                        Component.translatable(requiredTier.translationKey()));
                continue;
            }
            if (requiredTier == MercuryTier.SUBLIMATED) {
                if (!isMercurial) {
                    towerError = Component.translatable("theurgy.apparatus.incubation.blocked.needs_heat_tier",
                            Component.translatable(requiredTier.translationKey()));
                    continue;
                }
                List<FluxCoilBlockEntity> coils = this.adjacentFluxCoils(tower);
                if (coils.isEmpty()) {
                    towerError = Component.translatable("theurgy.apparatus.incubation.blocked.needs_flux_coil");
                    continue;
                }
                if (coils.stream().noneMatch(c -> c.hasFlux(IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK))) {
                    towerError = Component.translatable("theurgy.apparatus.incubation.blocked.needs_flux");
                    continue;
                }
            }
            anyReady = true;
        }
        if (!anyReady && towerError != null) {
            return towerError;
        }
        return null;
    }

    /**
     * @return true if any pedestal of the network has no glass chamber on top of it
     */
    private static boolean hasPedestalWithoutGlass(ApparatusNetwork network) {
        Set<BlockPos> glasses = network.getPartsWithRole(ApparatusRole.INCUBATION_CHAMBER);
        return network.getPartsWithRole(ApparatusRole.INCUBATION_PEDESTAL).stream()
                .anyMatch(pos -> !glasses.contains(pos.above()));
    }

    private boolean canFitOutput(CachedProfile prof, IncubationJob job) {
        Identifier itemId = BuiltInRegistries.ITEM.getKey(job.result.getItem());
        int currentRem = this.yieldRemainders.getOrDefault(itemId, 0);
        int baseCount = Math.max(1, job.result.getCount());
        int wholeItems = (currentRem + job.yieldPercent * baseCount) / 100;
        if (wholeItems <= 0) {
            return true;
        }
        return this.insertIntoCollectors(prof.collectors, job.result.copyWithCount(wholeItems), true);
    }

    @Override
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        List<Component> lines = new ArrayList<>();
        IncubationPedestalBlockEntity master = this.getMasterChamber();
        if (master == null) {
            master = this;
        }
        CachedProfile prof = master.getCachedProfile(network);
        if (prof == null || this.level == null) {
            return lines;
        }

        if (prof.recipe != null) {
            ItemStack result = prof.recipe.value().getResultItem(this.level.registryAccess());
            lines.add(Component.translatable("theurgy.apparatus.incubation.diagnostic.target",
                    result.getHoverName(), prof.yieldPercent).withStyle(ChatFormatting.AQUA));
        } else {
            lines.add(Component.translatable("theurgy.apparatus.incubation.diagnostic.no_recipe_yield",
                    prof.yieldPercent).withStyle(ChatFormatting.GRAY));
        }

        Component blocker = master.getBlockerMessage(network);
        if (blocker != null) {
            lines.add(blocker.copy().withStyle(ChatFormatting.YELLOW));
        }

        if (prof.pelicans.isEmpty()) {
            lines.add(Component.translatable("theurgy.apparatus.incubation.hint.pelican",
                    IncubationConstants.PELICAN_YIELD_BONUS_PERCENT).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (prof.molds.isEmpty()) {
            lines.add(Component.translatable("theurgy.apparatus.incubation.hint.mold",
                    IncubationConstants.MOLD_YIELD_BONUS_PERCENT).withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        IncubationPedestalBlockEntity master = this.getMasterChamber();
        if (master == null) {
            master = this;
        }
        float best = -1.0F;
        for (IncubationJob job : master.conjunctionJobs.values()) {
            float total = Math.max(1, job.conjunctionTicks + job.incubationTicks + job.coagulationTicks);
            best = Math.max(best, Mth.clamp((float) (job.progress / total), 0.0F, 1.0F));
        }
        CachedProfile prof = master.getCachedProfile(network);
        if (prof != null) {
            for (IncubationPedestalBlockEntity tower : prof.towers) {
                IncubationJob job = tower.incubation;
                if (job != null) {
                    float total = Math.max(1, job.conjunctionTicks + job.incubationTicks + job.coagulationTicks);
                    best = Math.max(best, Mth.clamp((float) ((job.conjunctionTicks + job.progress) / total), 0.0F, 1.0F));
                }
            }
        }
        for (IncubationJob job : master.coagulationJobs.values()) {
            float total = Math.max(1, job.conjunctionTicks + job.incubationTicks + job.coagulationTicks);
            best = Math.max(best, Mth.clamp((float) ((job.conjunctionTicks + job.incubationTicks + job.progress) / total), 0.0F, 1.0F));
        }
        return best;
    }

    @Override
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        IncubationPedestalBlockEntity master = this.getMasterChamber();
        if (master == null) {
            master = this;
        }
        return Optional.ofNullable(master.getBlockerMessage(network));
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) {
            return;
        }
        if (this.incubation != null) {
            this.dropJobIngredients(pos, this.incubation);
            this.incubation = null;
        }
        for (IncubationJob job : this.conjunctionJobs.values()) {
            this.dropJobIngredients(pos, job);
        }
        this.conjunctionJobs.clear();
        for (IncubationJob job : this.coagulationJobs.values()) {
            this.dropJobIngredients(pos, job);
        }
        this.coagulationJobs.clear();
    }

    @Override
    public void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        if (this.incubation != null) {
            this.incubation.save(output.child("incubation"));
        } else {
            output.discard("incubation");
        }
        if (!this.conjunctionJobs.isEmpty()) {
            ValueOutput conjOut = output.child("conjunctionJobs");
            int idx = 0;
            for (var entry : this.conjunctionJobs.entrySet()) {
                ValueOutput entryOut = conjOut.child("j" + idx++);
                entryOut.putLong("pos", entry.getKey().asLong());
                entry.getValue().save(entryOut);
            }
        }
        if (!this.coagulationJobs.isEmpty()) {
            ValueOutput coagOut = output.child("coagulationJobs");
            int idx = 0;
            for (var entry : this.coagulationJobs.entrySet()) {
                ValueOutput entryOut = coagOut.child("j" + idx++);
                entryOut.putLong("pos", entry.getKey().asLong());
                entry.getValue().save(entryOut);
            }
        }
        if (!this.yieldRemainders.isEmpty()) {
            output.store("yieldRemainders", Codec.unboundedMap(Identifier.CODEC, Codec.INT), this.yieldRemainders);
        }
        output.putInt("syncedEmbryoStage", this.syncedEmbryoStage);
        output.putInt("syncedYieldPercent", this.syncedYieldPercent);
        output.putBoolean("syncedRecipeMatched", this.syncedRecipeMatched);
        if (!this.syncedPreviewItem.isEmpty()) {
            output.store("syncedPreviewItem", ItemStack.CODEC, this.syncedPreviewItem);
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.incubation = input.child("incubation").map(IncubationJob::load).orElse(null);

        this.conjunctionJobs.clear();
        input.child("conjunctionJobs").ifPresent(conjIn -> {
            for (int i = 0; i < 64; i++) {
                var child = conjIn.child("j" + i);
                if (child.isEmpty()) {
                    break;
                }
                var c = child.get();
                BlockPos pos = BlockPos.of(c.getLongOr("pos", 0L));
                IncubationJob job = IncubationJob.load(c);
                if (job != null) {
                    this.conjunctionJobs.put(pos, job);
                }
            }
        });

        this.coagulationJobs.clear();
        input.child("coagulationJobs").ifPresent(coagIn -> {
            for (int i = 0; i < 64; i++) {
                var child = coagIn.child("j" + i);
                if (child.isEmpty()) {
                    break;
                }
                var c = child.get();
                BlockPos pos = BlockPos.of(c.getLongOr("pos", 0L));
                IncubationJob job = IncubationJob.load(c);
                if (job != null) {
                    this.coagulationJobs.put(pos, job);
                }
            }
        });

        this.yieldRemainders.clear();
        input.read("yieldRemainders", Codec.unboundedMap(Identifier.CODEC, Codec.INT))
                .ifPresent(map -> map.forEach((id, val) -> {
                    if (val != null && val > 0) {
                        this.yieldRemainders.put(id, val);
                    }
                }));

        this.syncedEmbryoStage = input.getIntOr("syncedEmbryoStage", 0);
        this.syncedYieldPercent = input.getIntOr("syncedYieldPercent", IncubationConstants.BASE_YIELD_PERCENT);
        this.syncedRecipeMatched = input.getBooleanOr("syncedRecipeMatched", false);
        this.syncedPreviewItem = input.read("syncedPreviewItem", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.profileDirty = true;
    }

    public record CachedProfile(
            List<IncubationPedestalBlockEntity> towers,
            @Nullable SaltVesselBlockEntity saltVessel,
            @Nullable MercuryVesselBlockEntity mercuryVessel,
            Map<SulfurAspect, List<SulfurVesselBlockEntity>> sulfurVesselsByAspect,
            List<SulfurRegulatorBlockEntity> regulators,
            List<PelicanVesselBlockEntity> pelicans,
            List<CoagulationMoldBlockEntity> molds,
            List<CollectorBlockEntity> collectors,
            int yieldPercent,
            @Nullable Component configError,
            @Nullable IncubationSignature signature,
            @Nullable RecipeHolder<SignatureIncubationRecipe> recipe
    ) {
        public boolean canStartBatch() {
            return this.configError == null && this.signature != null && this.recipe != null
                    && this.saltVessel != null && this.mercuryVessel != null;
        }
    }
}
