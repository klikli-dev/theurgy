// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVisual;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.recipe.SaltDigestionRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventExtractWrapper;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Controller of the digestion multiblock apparatus.
 * <p>
 * Converts salt domains by exactly one hop per job (lateral 2:1, down 1:3, up 4:1) using a boiler as a gentle
 * water bath (balneum Mariae) directly beneath each vessel. Conversions involving tier 3 or 4 salts require at
 * least one Crystallizer in the network.
 */
public class DigestionVesselBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("digestion_vessel"))
            .require(ApparatusRole.DIGESTION_VESSEL, 1)
            .require(ApparatusRole.BOILER, 1)
            .require(ApparatusRole.HEATER, 1)
            .require(ApparatusRole.PELICAN_VESSEL, 1)
            .require(ApparatusRole.PELICAN_SIPHON, 1)
            .require(ApparatusRole.TANK, 1)
            .require(ApparatusRole.COLLECTOR, 1)
            .adjacent(ApparatusRole.DIGESTION_VESSEL, Direction.DOWN, ApparatusRole.BOILER)
            .adjacent(ApparatusRole.BOILER, Direction.DOWN, ApparatusRole.HEATER)
            .adjacentLocal(ApparatusRole.PELICAN_VESSEL, Direction.EAST, ApparatusRole.PELICAN_SIPHON)
            .adjacentLocal(ApparatusRole.PELICAN_SIPHON, Direction.WEST, ApparatusRole.PELICAN_VESSEL)
            .optional(ApparatusRole.CRYSTALLIZER)
            .optional(ApparatusRole.BELLOWS)
            .build();

    private static final int PELICAN_RESYNC_INTERVAL_TICKS = 20;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.IdleWorkingDriver<DigestionVesselBlockEntity> animationDriver =
            new ApparatusAnimationHelper.IdleWorkingDriver<>("digestion_vessel");

    /** Input inventory holding salts to digest. Only the master's slot is used by the network. */
    public final InputSlot input;
    public final PreventExtractWrapper inputInsertOnly;

    /** Selected target salt domain shown on the front plate (persisted and synced). */
    @Nullable
    private SaltDomain targetDomain;

    /** In-flight digestion-stage job on this vessel tower (persisted on every vessel). */
    @Nullable
    private DigestionJob digestion;

    /** Jobs in the pelican circulation stage, keyed by pelican vessel pos (master only). */
    private final Map<BlockPos, DigestionJob> circulationJobs = new HashMap<>();

    /** Jobs waiting for or running in the crystallization stage (master only). */
    private final List<DigestionJob> crystallizationJobs = new ArrayList<>();

    /** Last synced liquid visual state on every vessel so the client never keeps stale colours/fills between back-to-back jobs. */
    private boolean syncedHasJob = false;
    private int syncedLiquidColor = 0x7BA7B8;
    private float syncedLiquidFill = 0.0F;

    /** Last synced pelican visual state per vessel (master only, in-memory). */
    private final Map<BlockPos, Long> lastPelicanSyncTick = new HashMap<>();
    private final Map<BlockPos, Boolean> lastPelicanSyncActive = new HashMap<>();

    public DigestionVesselBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.DIGESTION_VESSEL.get(), pos, state);
        this.input = new InputSlot();
        this.inputInsertOnly = new PreventExtractWrapper(this.input);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.DIGESTION_VESSEL;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<DigestionVesselBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(DigestionVesselBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable DigestionVesselBlockEntity getMasterVessel() {
        return this.getMaster() instanceof DigestionVesselBlockEntity vessel ? vessel : null;
    }

    public @Nullable SaltDomain getTargetDomain() {
        return this.targetDomain;
    }

    public void setTargetDomain(@Nullable SaltDomain domain) {
        if (this.targetDomain != domain) {
            this.targetDomain = domain;
            this.syncedLiquidColor = this.computeLiquidColor();
            this.syncedLiquidFill = this.computeLiquidFill();
            this.syncedHasJob = this.digestion != null && this.digestion.stage != DigestionJob.Stage.DONE;
            this.setChanged();
            this.syncClient();
        }
    }

    /**
     * Sets or clears the target domain from a player click on any tower, propagating to the master and all linked towers.
     * A deliberate clear ({@code null}) clears every tower so nothing re-adopts the old target on the next tick.
     */
    public void setTargetDomainFromPlayer(@Nullable SaltDomain domain) {
        DigestionVesselBlockEntity master = this.getMasterVessel();
        if (master != null) {
            master.setTargetDomain(domain);
            ApparatusNetwork scan = master.getLastScan();
            if (scan != null && this.level != null) {
                for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.DIGESTION_VESSEL)) {
                    if (this.level.getBlockEntity(pos) instanceof DigestionVesselBlockEntity tower) {
                        tower.setTargetDomain(domain);
                    }
                }
            }
        } else {
            this.setTargetDomain(domain);
        }
    }

    /**
     * Returns the list of selectable target domains in tier order. When a salt is waiting in the master's input slot,
     * only domains reachable from it in one hop are included; otherwise all six domains are returned.
     */
    public List<SaltDomain> selectableTargets() {
        DigestionVesselBlockEntity master = this.getMasterVessel();
        if (master == null) {
            master = this;
        }
        ItemStack stack = ItemUtil.getStack(master.input, 0);
        Optional<SaltDomain> inputSalt = stack.isEmpty() ? Optional.empty() : PrincipleLookup.saltOf(stack);
        if (inputSalt.isPresent()) {
            SaltDomain from = inputSalt.get();
            List<SaltDomain> reachable = new ArrayList<>();
            for (SaltDomain candidate : SaltDomain.values()) {
                if (DigestionConstants.isOneHop(from, candidate)) {
                    reachable.add(candidate);
                }
            }
            if (!reachable.isEmpty()) {
                return reachable;
            }
        }
        return List.of(SaltDomain.values());
    }

    /**
     * Cycles to the next selectable target domain (wrapping around, or starting with the first entry if the current
     * target is unset or not in the selectable list) and propagates it to all linked towers.
     */
    public SaltDomain cycleTargetDomainFromPlayer() {
        List<SaltDomain> options = this.selectableTargets();
        DigestionVesselBlockEntity master = this.getMasterVessel();
        SaltDomain current = master != null ? master.getTargetDomain() : this.getTargetDomain();
        int idx = current == null ? -1 : options.indexOf(current);
        SaltDomain next = options.get((idx + 1) % options.size());
        this.setTargetDomainFromPlayer(next);
        return next;
    }

    public @Nullable DigestionJob getDigestionJob() {
        return this.digestion;
    }

    public Map<BlockPos, DigestionJob> getCirculationJobs() {
        return this.circulationJobs;
    }

    public List<DigestionJob> getCrystallizationJobs() {
        return this.crystallizationJobs;
    }

    /**
     * @return visual fill level in {@code [0, 1]} for the tinted {@code liquid} bone.
     * Uses the synced snapshot on client and live job state on server.
     */
    public float getLiquidFill() {
        if (this.level != null && this.level.isClientSide()) {
            return this.syncedLiquidFill;
        }
        return this.computeLiquidFill();
    }

    /**
     * @return RGB tint colour for the {@code liquid} bone based on the active job or target domain.
     */
    public int getLiquidColor() {
        if (this.level != null && this.level.isClientSide()) {
            return this.syncedLiquidColor;
        }
        return this.computeLiquidColor();
    }

    private float computeLiquidFill() {
        if (this.digestion != null) {
            return Mth.clamp(0.35F + 0.65F * this.digestion.overallProgress(), 0.0F, 1.0F);
        }
        if (this.getBlockState().hasProperty(DigestionVesselBlock.ACTIVE)
                && this.getBlockState().getValue(DigestionVesselBlock.ACTIVE)) {
            return 0.85F;
        }
        return this.targetDomain != null ? 0.5F : 0.0F;
    }

    private int computeLiquidColor() {
        if (this.digestion != null) {
            return this.digestion.targetDomain.color();
        }
        return this.targetDomain != null ? this.targetDomain.color() : 0x7BA7B8;
    }

    /**
     * Pushes a client update when job presence, liquid colour, or target domain changes (not every tick).
     */
    private void syncVisualIfChanged(boolean force) {
        boolean hasJob = this.digestion != null && this.digestion.stage != DigestionJob.Stage.DONE;
        int color = this.computeLiquidColor();
        float fill = this.computeLiquidFill();
        if (force || hasJob != this.syncedHasJob || color != this.syncedLiquidColor || Math.abs(fill - this.syncedLiquidFill) > 0.1F) {
            this.syncedHasJob = hasJob;
            this.syncedLiquidColor = color;
            this.syncedLiquidFill = fill;
            this.setChanged();
            this.syncClient();
        }
    }

    public boolean hasActiveJob() {
        return this.digestion != null || !this.circulationJobs.isEmpty() || !this.crystallizationJobs.isEmpty();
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
    }

    public @Nullable BoilerBlockEntity boilerOf(DigestionVesselBlockEntity tower) {
        if (this.level == null || !this.level.hasChunkAt(tower.getBlockPos().below())) {
            return null;
        }
        return this.level.getBlockEntity(tower.getBlockPos().below()) instanceof BoilerBlockEntity boiler ? boiler : null;
    }

    public @Nullable AbstractHeaterBlockEntity heaterOf(DigestionVesselBlockEntity tower) {
        BoilerBlockEntity boiler = this.boilerOf(tower);
        return boiler != null ? boiler.getHeater() : null;
    }

    public List<DigestionVesselBlockEntity> validTowers(ApparatusNetwork scan) {
        List<DigestionVesselBlockEntity> towers = new ArrayList<>();
        if (this.level == null) {
            return towers;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.DIGESTION_VESSEL).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof DigestionVesselBlockEntity tower
                    && this.boilerOf(tower) != null && this.heaterOf(tower) != null) {
                towers.add(tower);
            }
        }
        return towers;
    }

    private List<PelicanVesselBlockEntity> validPelicans(ApparatusNetwork scan) {
        List<PelicanVesselBlockEntity> pelicans = new ArrayList<>();
        if (this.level == null) {
            return pelicans;
        }
        var siphons = scan.getPartsWithRole(ApparatusRole.PELICAN_SIPHON);
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.PELICAN_VESSEL).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof PelicanVesselBlockEntity vessel
                    && vessel.isPairComplete() && siphons.contains(vessel.getSiphonPos())) {
                pelicans.add(vessel);
            }
        }
        return pelicans;
    }

    private List<CrystallizerBlockEntity> crystallizers(ApparatusNetwork scan) {
        List<CrystallizerBlockEntity> list = new ArrayList<>();
        if (this.level == null) {
            return list;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.CRYSTALLIZER).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof CrystallizerBlockEntity cryst) {
                list.add(cryst);
            }
        }
        return list;
    }

    private List<CollectorBlockEntity> collectors(ApparatusNetwork scan) {
        List<CollectorBlockEntity> list = new ArrayList<>();
        if (this.level == null) {
            return list;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.COLLECTOR).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof CollectorBlockEntity collector) {
                list.add(collector);
            }
        }
        return list;
    }

    public void tickServer() {
        this.serverTick();

        DigestionVesselBlockEntity master = this.getMasterVessel();
        if (master == null || master != this) {
            this.handOverToMaster(master);
            return;
        }

        ApparatusNetwork scan = this.getLastScan();
        if (scan == null || this.level == null || !scan.isComplete() || scan.hasMixedMachines()) {
            this.resetAllVisuals(scan);
            return;
        }

        MotionContext context = new MotionContext(this.level, scan);
        List<DigestionVesselBlockEntity> towers = this.validTowers(scan);
        List<PelicanVesselBlockEntity> pelicans = this.validPelicans(scan);
        List<CrystallizerBlockEntity> crystallizers = this.crystallizers(scan);
        List<CollectorBlockEntity> collectors = this.collectors(scan);

        // If a newly elected master (e.g. placed at a lower BlockPos) has no target yet, adopt the first non-null
        // target from the sorted towers deterministically. When merging two configured networks, the lowest-position
        // master keeps its own non-null target. Deliberate player clears clear all towers simultaneously.
        if (this.targetDomain == null) {
            for (DigestionVesselBlockEntity tower : towers) {
                if (tower != this && tower.targetDomain != null) {
                    this.setTargetDomain(tower.targetDomain);
                    break;
                }
            }
        }

        // Mirror master's target domain to all towers so every front plate stays consistent.
        for (DigestionVesselBlockEntity tower : towers) {
            if (tower != this && tower.targetDomain != this.targetDomain) {
                tower.setTargetDomain(this.targetDomain);
            }
        }

        // Reconcile any pelican jobs whose pelican disappeared from the network.
        this.reconcileOrphanedJobs(pelicans);

        boolean valid = this.evaluate(scan).valid();
        if (!valid) {
            this.resetAllVisuals(scan);
            return;
        }

        // 1. Tower digestion stage (heated water bath)
        for (DigestionVesselBlockEntity tower : towers) {
            if (tower.digestion == null) {
                this.startDigestion(tower, scan, context, collectors, crystallizers.size());
            }
            boolean progressed = this.progressDigestion(tower, context);
            tower.setVesselActive(progressed);
            BoilerBlockEntity boiler = this.boilerOf(tower);
            if (boiler != null) {
                boiler.setWaterBathActive(progressed);
            }
        }

        // 2. Hand off finished digestion jobs to idle pelicans
        for (DigestionVesselBlockEntity tower : towers) {
            DigestionJob job = tower.digestion;
            if (job != null && job.stage == DigestionJob.Stage.CIRCULATION) {
                PelicanVesselBlockEntity idle = this.findIdlePelican(pelicans);
                if (idle != null) {
                    job.progress = 0.0;
                    this.circulationJobs.put(idle.getBlockPos(), job);
                    tower.digestion = null;
                    tower.syncVisualIfChanged(true);
                    tower.setChanged();
                    this.setChanged();
                    this.pushPelicanVisual(idle, job, true);
                }
            }
        }

        // 3. Advance circulation stage on pelicans (sped by pelican count via StageSpeed)
        double pelicanSpeed = StageSpeed.speedFactor(pelicans.size());
        for (PelicanVesselBlockEntity pelican : pelicans) {
            BlockPos pos = pelican.getBlockPos();
            DigestionJob job = this.circulationJobs.get(pos);
            if (job == null) {
                pelican.setAssemblyActive(false);
                continue;
            }
            if (job.stage == DigestionJob.Stage.CIRCULATION) {
                if (pelicanSpeed > 0) {
                    job.progress += pelicanSpeed;
                    this.setChanged();
                }
                if (job.progress >= job.circulationTicks) {
                    job.progress = 0.0;
                    if (job.crystallizationTicks > 0) {
                        job.stage = DigestionJob.Stage.CRYSTALLIZATION;
                    } else {
                        job.stage = DigestionJob.Stage.DONE;
                    }
                    this.setChanged();
                }
                pelican.setAssemblyActive(job.stage == DigestionJob.Stage.CIRCULATION);
                this.maybeResyncPelicanVisual(pelican, job, job.stage == DigestionJob.Stage.CIRCULATION);
            }
            if (job.stage == DigestionJob.Stage.CRYSTALLIZATION || job.stage == DigestionJob.Stage.DONE) {
                if (job.stage == DigestionJob.Stage.DONE && this.insertIntoCollectors(collectors, job.result, false)) {
                    this.circulationJobs.remove(pos);
                    pelican.setColorDraining(job.targetDomain.color(), PelicanVisual.END_LEVEL_PX, this.level.getGameTime());
                    pelican.setAssemblyActive(false);
                    this.lastPelicanSyncTick.remove(pos);
                    this.lastPelicanSyncActive.remove(pos);
                    this.setChanged();
                } else if (job.stage == DigestionJob.Stage.CRYSTALLIZATION) {
                    this.circulationJobs.remove(pos);
                    this.crystallizationJobs.add(job);
                    pelican.setColorDraining(job.targetDomain.color(), PelicanVisual.END_LEVEL_PX, this.level.getGameTime());
                    pelican.setAssemblyActive(false);
                    this.lastPelicanSyncTick.remove(pos);
                    this.lastPelicanSyncActive.remove(pos);
                    this.setChanged();
                } else {
                    pelican.setAssemblyActive(false);
                    this.maybeResyncPelicanVisual(pelican, job, false);
                }
            }
        }

        // 4. Advance crystallization stage (only the front job progresses at a time, sped by crystallizer count)
        boolean crystallizing = false;
        int crystalStage = 0;
        if (!this.crystallizationJobs.isEmpty()) {
            DigestionJob front = this.crystallizationJobs.getFirst();
            if (front.stage == DigestionJob.Stage.CRYSTALLIZATION) {
                if (!crystallizers.isEmpty()) {
                    double crystSpeed = StageSpeed.speedFactor(crystallizers.size());
                    front.progress += crystSpeed;
                    crystallizing = true;
                    this.setChanged();
                    if (front.progress >= front.crystallizationTicks) {
                        front.stage = DigestionJob.Stage.DONE;
                    }
                    crystalStage = Mth.clamp(
                            (int) Math.floor((front.progress / Math.max(1, front.crystallizationTicks))
                                    * (CrystallizerBlockEntity.MAX_CRYSTAL_STAGES + 1)),
                            0,
                            CrystallizerBlockEntity.MAX_CRYSTAL_STAGES
                    );
                }
            } else if (front.stage == DigestionJob.Stage.DONE) {
                crystalStage = CrystallizerBlockEntity.MAX_CRYSTAL_STAGES;
            }
            if (front.stage == DigestionJob.Stage.DONE && this.insertIntoCollectors(collectors, front.result, false)) {
                this.crystallizationJobs.removeFirst();
                this.setChanged();
            }
        }
        this.setCrystallizersState(crystallizers, crystallizing, crystalStage);
    }

    private void handOverToMaster(@Nullable DigestionVesselBlockEntity master) {
        if (!this.isDrivenByMaster(master)) {
            this.setVesselActive(false);
            BoilerBlockEntity boiler = this.boilerOf(this);
            if (boiler != null) {
                boiler.setWaterBathActive(false);
            }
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
        }
        // If this vessel previously held master-only queues, hand them over cleanly.
        if (!this.circulationJobs.isEmpty()) {
            master.circulationJobs.putAll(this.circulationJobs);
            this.circulationJobs.clear();
            master.setChanged();
            this.setChanged();
        }
        if (!this.crystallizationJobs.isEmpty()) {
            master.crystallizationJobs.addAll(this.crystallizationJobs);
            this.crystallizationJobs.clear();
            master.setChanged();
            this.setChanged();
        }
    }

    private void reconcileOrphanedJobs(List<PelicanVesselBlockEntity> activePelicans) {
        var validPos = activePelicans.stream().map(PelicanVesselBlockEntity::getBlockPos).toList();
        var it = this.circulationJobs.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (!validPos.contains(entry.getKey())) {
                DigestionJob job = entry.getValue();
                it.remove();
                this.lastPelicanSyncTick.remove(entry.getKey());
                this.lastPelicanSyncActive.remove(entry.getKey());
                if (this.level != null) {
                    Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0,
                            this.worldPosition.getZ() + 0.5, job.ingredient);
                }
                this.setChanged();
            }
        }
    }

    private void startDigestion(
            DigestionVesselBlockEntity tower,
            ApparatusNetwork scan,
            MotionContext context,
            List<CollectorBlockEntity> collectors,
            int crystallizerCount
    ) {
        if (this.level == null || this.targetDomain == null) {
            return;
        }
        BoilerBlockEntity boiler = this.boilerOf(tower);
        AbstractHeaterBlockEntity heater = this.heaterOf(tower);
        if (boiler == null || heater == null) {
            return;
        }
        // Never take items or use water while cold or dry.
        if (!heater.hasHeatSource() || context.availableWater() < 1) {
            return;
        }

        ItemStack stack = ItemUtil.getStack(this.input, 0);
        if (stack.isEmpty()) {
            return;
        }
        Optional<SaltDomain> sourceOpt = PrincipleLookup.saltOf(stack);
        if (sourceOpt.isEmpty()) {
            return;
        }
        SaltDomain source = sourceOpt.get();
        if (!DigestionConstants.isOneHop(source, this.targetDomain)) {
            return;
        }

        Optional<RecipeHolder<SaltDigestionRecipe>> recipeOpt = this.findRecipe(source, this.targetDomain);
        if (recipeOpt.isEmpty()) {
            return;
        }
        SaltDigestionRecipe recipe = recipeOpt.get().value();

        if (recipe.requiresCrystallizer() && crystallizerCount == 0) {
            return;
        }
        if (stack.getCount() < recipe.getIngredientCount()) {
            return;
        }

        ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
        if (!this.insertIntoCollectors(collectors, result, true)) {
            return;
        }

        // Consume input and start job.
        int needed = recipe.getIngredientCount();
        ItemStack ingredient = stack.copyWithCount(needed);
        int remaining = stack.getCount() - needed;
        this.input.set(0, remaining > 0 ? ItemResource.of(stack.copyWithCount(remaining)) : ItemResource.EMPTY, remaining);

        tower.digestion = DigestionJob.create(ingredient, result, source, this.targetDomain, recipe.getTime());
        tower.syncVisualIfChanged(true);
        tower.setChanged();
        this.setChanged();
    }

    private boolean progressDigestion(DigestionVesselBlockEntity tower, MotionContext context) {
        DigestionJob job = tower.digestion;
        if (job == null || job.stage != DigestionJob.Stage.DIGESTION) {
            return false;
        }
        BoilerBlockEntity boiler = this.boilerOf(tower);
        AbstractHeaterBlockEntity heater = this.heaterOf(tower);
        if (boiler == null || heater == null) {
            return false;
        }

        double bellowsPower = heater.getBellowsPower();
        double speed = StageSpeed.speedFactor(1.0 + bellowsPower);
        double heatRate = 1.0 + AbstractHeaterBlockEntity.FUEL_RATE_PER_BELLOWS * bellowsPower;
        double waterRate = DigestionConstants.WATER_BATH_WATER_PER_TICK * speed;

        if (!boiler.consumeWaterBathTick(context, waterRate, heatRate)) {
            // Pause and keep the job intact if heat or water is lost mid-job.
            return false;
        }

        job.progress += speed;
        tower.setChanged();
        if (job.progress >= job.digestionTicks) {
            job.stage = DigestionJob.Stage.CIRCULATION;
            job.progress = 0.0;
        }
        return true;
    }

    public Optional<RecipeHolder<SaltDigestionRecipe>> findRecipe(SaltDomain source, SaltDomain target) {
        if (this.level == null) {
            return Optional.empty();
        }
        for (RecipeHolder<SaltDigestionRecipe> holder : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_DIGESTION.get(), this.level)) {
            SaltDigestionRecipe recipe = holder.value();
            if (recipe.inputDomain().map(d -> d == source).orElse(false)
                    && recipe.outputDomain().map(d -> d == target).orElse(false)) {
                return Optional.of(holder);
            }
        }
        return Optional.empty();
    }

    private @Nullable PelicanVesselBlockEntity findIdlePelican(List<PelicanVesselBlockEntity> pelicans) {
        for (PelicanVesselBlockEntity pelican : pelicans) {
            if (!this.circulationJobs.containsKey(pelican.getBlockPos())) {
                return pelican;
            }
        }
        return null;
    }

    private void pushPelicanVisual(PelicanVesselBlockEntity pelican, DigestionJob job, boolean active) {
        if (this.level == null) {
            return;
        }
        int[] colors = new int[]{job.sourceDomain.color(), job.targetDomain.color()};
        int[] weights = new int[]{1, 1};
        double rate = active ? StageSpeed.speedFactor(this.validPelicans(this.getLastScan()).size()) : 0.0;
        pelican.applyColorVisualSnapshot(colors, weights, job.progress, job.circulationTicks, rate,
                true, job.stage != DigestionJob.Stage.CIRCULATION);
        this.lastPelicanSyncTick.put(pelican.getBlockPos(), this.level.getGameTime());
        this.lastPelicanSyncActive.put(pelican.getBlockPos(), active);
    }

    private void maybeResyncPelicanVisual(PelicanVesselBlockEntity pelican, DigestionJob job, boolean active) {
        if (this.level == null) {
            return;
        }
        BlockPos pos = pelican.getBlockPos();
        Long lastTick = this.lastPelicanSyncTick.get(pos);
        Boolean lastActive = this.lastPelicanSyncActive.get(pos);
        if (lastTick == null || lastActive == null || lastActive != active
                || this.level.getGameTime() - lastTick >= PELICAN_RESYNC_INTERVAL_TICKS) {
            this.pushPelicanVisual(pelican, job, active);
        }
    }

    private boolean insertIntoCollectors(List<CollectorBlockEntity> collectors, ItemStack stack, boolean simulate) {
        ItemStack remaining = stack.copy();
        BlockPos depositedPos = null;
        try (var tx = Transaction.openRoot()) {
            for (CollectorBlockEntity collector : collectors) {
                int before = remaining.getCount();
                for (int slot = 0; slot < collector.output.size() && !remaining.isEmpty(); slot++) {
                    remaining = ItemUtil.insertItemReturnRemaining(collector.output, slot, remaining, false, tx);
                }
                if (remaining.getCount() < before && depositedPos == null) {
                    depositedPos = collector.getBlockPos();
                }
                if (remaining.isEmpty()) {
                    break;
                }
            }
            if (remaining.isEmpty()) {
                if (!simulate) {
                    tx.commit();
                    if (depositedPos != null && this.level != null) {
                        this.level.playSound(null, depositedPos, SoundRegistry.APPARATUS_COLLECTOR_DEPOSIT.get(),
                                SoundSource.BLOCKS, 0.5F, 0.95F + this.level.getRandom().nextFloat() * 0.1F);
                    }
                }
                return true;
            }
            return false;
        }
    }

    private void setVesselActive(boolean active) {
        this.setApparatusActive(active);
        BlockState state = this.getBlockState();
        if (this.level != null && state.getValue(DigestionVesselBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(DigestionVesselBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private void setCrystallizersState(List<CrystallizerBlockEntity> crystallizers, boolean active, int stage) {
        for (CrystallizerBlockEntity cryst : crystallizers) {
            cryst.setApparatusActive(active);
            cryst.setCrystalStage(stage);
        }
    }

    /**
     * Deactivates all towers, boilers, pelicans, and crystallizers in {@code scan} (plus this vessel and its boiler)
     * so no stale running animations or liquid visuals remain when a network becomes incomplete, mixed, or invalid.
     */
    private void resetAllVisuals(@Nullable ApparatusNetwork scan) {
        this.setVesselActive(false);
        BoilerBlockEntity ownBoiler = this.boilerOf(this);
        if (ownBoiler != null) {
            ownBoiler.setWaterBathActive(false);
        }
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.DIGESTION_VESSEL)) {
            if (this.level.getBlockEntity(pos) instanceof DigestionVesselBlockEntity tower) {
                tower.setVesselActive(false);
                BoilerBlockEntity boiler = this.boilerOf(tower);
                if (boiler != null) {
                    boiler.setWaterBathActive(false);
                }
            }
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.PELICAN_VESSEL)) {
            if (this.level.getBlockEntity(pos) instanceof PelicanVesselBlockEntity pelican) {
                pelican.setAssemblyActive(false);
                pelican.freeze();
            }
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.CRYSTALLIZER)) {
            if (this.level.getBlockEntity(pos) instanceof CrystallizerBlockEntity cryst) {
                cryst.setApparatusActive(false);
                cryst.setCrystalStage(0);
            }
        }
    }

    private void syncClient() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Evaluates why digestion cannot currently start or advance, returning an empty optional if ready/running.
     */
    public Optional<Component> computeBlocker(ApparatusNetwork network, @Nullable BlockPos lookedAtPos) {
        if (this.level == null) {
            return Optional.empty();
        }
        List<CollectorBlockEntity> collectors = this.collectors(network);
        boolean hasCrystallizer = !network.getPartsWithRole(ApparatusRole.CRYSTALLIZER).isEmpty();
        MotionContext context = new MotionContext(this.level, network);

        // 1. Check in-flight jobs first so stuck jobs are explained even when the input slot is empty.
        for (DigestionJob job : this.circulationJobs.values()) {
            if (job.stage == DigestionJob.Stage.DONE && !this.insertIntoCollectors(collectors, job.result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.collector_full"));
            }
        }
        for (DigestionJob job : this.crystallizationJobs) {
            if (job.stage == DigestionJob.Stage.DONE && !this.insertIntoCollectors(collectors, job.result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.collector_full"));
            }
            if (job.stage == DigestionJob.Stage.CRYSTALLIZATION && !hasCrystallizer) {
                return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.needs_crystallizer"));
            }
        }
        for (DigestionVesselBlockEntity tower : this.validTowers(network)) {
            DigestionJob job = tower.digestion;
            if (job != null && job.stage == DigestionJob.Stage.DIGESTION) {
                if (context.availableWater() < 1) {
                    return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.no_water"));
                }
                AbstractHeaterBlockEntity heater = this.heaterOf(tower);
                if (heater == null || !heater.hasHeatSource()) {
                    return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.no_heat"));
                }
            }
        }

        // 2. Check target selection and waiting input.
        if (this.targetDomain == null) {
            return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.no_target"));
        }

        ItemStack stack = ItemUtil.getStack(this.input, 0);
        if (!stack.isEmpty()) {
            Optional<SaltDomain> sourceOpt = PrincipleLookup.saltOf(stack);
            if (sourceOpt.isEmpty()) {
                return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.not_a_salt"));
            }
            SaltDomain source = sourceOpt.get();
            if (source == this.targetDomain) {
                return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.same_domain",
                        Component.translatable(this.targetDomain.translationKey())));
            }
            if (!DigestionConstants.isOneHop(source, this.targetDomain)) {
                return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.multi_hop",
                        Component.translatable(source.translationKey()),
                        Component.translatable(this.targetDomain.translationKey())));
            }
            Optional<RecipeHolder<SaltDigestionRecipe>> recipeOpt = this.findRecipe(source, this.targetDomain);
            if (recipeOpt.isPresent()) {
                SaltDigestionRecipe recipe = recipeOpt.get().value();
                if (recipe.requiresCrystallizer() && !hasCrystallizer) {
                    return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.needs_crystallizer"));
                }
                if (stack.getCount() < recipe.getIngredientCount()) {
                    return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.not_enough_input",
                            recipe.getIngredientCount(), stack.getCount()));
                }
                ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
                if (!this.insertIntoCollectors(collectors, result, true)) {
                    return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.collector_full"));
                }
            }
        }

        if (context.availableWater() < 1) {
            return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.no_water"));
        }

        if (lookedAtPos != null && this.level.getBlockEntity(lookedAtPos) instanceof AbstractHeaterBlockEntity heater) {
            if (!heater.hasHeatSource()) {
                return Optional.of(Component.translatable(heater instanceof MercurialHeaterBlockEntity
                        ? "theurgy.apparatus.hud.error.heater.no_flux"
                        : "theurgy.apparatus.hud.error.heater.no_fuel"));
            }
        }

        boolean anyHeated = false;
        for (DigestionVesselBlockEntity tower : this.validTowers(network)) {
            AbstractHeaterBlockEntity heater = this.heaterOf(tower);
            if (heater != null && heater.hasHeatSource()) {
                anyHeated = true;
                break;
            }
        }
        if (!anyHeated) {
            return Optional.of(Component.translatable("theurgy.apparatus.digestion.blocked.no_heat"));
        }

        return Optional.empty();
    }

    @Override
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        DigestionVesselBlockEntity master = this.getMasterVessel();
        if (master == null || this.level == null) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        if (master.targetDomain != null) {
            lines.add(Component.translatable("theurgy.apparatus.digestion.status.target",
                    Component.translatable(master.targetDomain.translationKey())).withStyle(ChatFormatting.AQUA));
        } else {
            lines.add(Component.translatable("theurgy.apparatus.digestion.blocked.no_target").withStyle(ChatFormatting.YELLOW));
        }
        master.computeBlocker(network, null).ifPresent(line -> {
            if (master.targetDomain != null) {
                lines.add(line.copy().withStyle(ChatFormatting.YELLOW));
            }
        });
        int towers = master.validTowers(network).size();
        int pelicans = master.validPelicans(network).size();
        int crystallizers = network.getPartsWithRole(ApparatusRole.CRYSTALLIZER).size();
        lines.add(Component.translatable("theurgy.apparatus.digestion.status.parts", towers, pelicans, crystallizers)
                .withStyle(ChatFormatting.GRAY));
        return lines;
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        DigestionVesselBlockEntity master = this.getMasterVessel();
        if (master == null) {
            return -1.0F;
        }
        if (this.digestion != null) {
            return this.digestion.overallProgress();
        }
        if (!master.circulationJobs.isEmpty()) {
            return master.circulationJobs.values().iterator().next().overallProgress();
        }
        if (!master.crystallizationJobs.isEmpty()) {
            return master.crystallizationJobs.getFirst().overallProgress();
        }
        return -1.0F;
    }

    @Override
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        DigestionVesselBlockEntity master = this.getMasterVessel();
        if (master == null) {
            return Optional.empty();
        }
        return master.computeBlocker(network, lookedAtPos);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) {
            return;
        }
        for (int i = 0; i < this.input.size(); i++) {
            ItemStack stack = ItemUtil.getStack(this.input, i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stack);
                this.input.set(i, ItemResource.EMPTY, 0);
            }
        }
        if (this.digestion != null) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.digestion.ingredient);
            this.digestion = null;
        }
        for (Map.Entry<BlockPos, DigestionJob> entry : this.circulationJobs.entrySet()) {
            if (this.level.hasChunkAt(entry.getKey())
                    && this.level.getBlockEntity(entry.getKey()) instanceof PelicanVesselBlockEntity pelican) {
                pelican.setAssemblyActive(false);
                pelican.freeze();
            }
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), entry.getValue().ingredient);
        }
        this.circulationJobs.clear();
        for (DigestionJob job : this.crystallizationJobs) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), job.ingredient);
        }
        this.crystallizationJobs.clear();
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        if (this.targetDomain != null) {
            output.store("targetDomain", SaltDomain.CODEC, this.targetDomain);
        } else {
            output.discard("targetDomain");
        }
        ValueOutput inputOutput = output.child("input");
        this.input.serialize(inputOutput);
        if (inputOutput.isEmpty()) {
            output.discard("input");
        }
        if (this.digestion != null && this.digestion.stage != DigestionJob.Stage.DONE) {
            output.store("digestion", DigestionJob.CODEC, this.digestion);
        } else {
            output.discard("digestion");
        }
        output.putBoolean("syncedHasJob", this.digestion != null && this.digestion.stage != DigestionJob.Stage.DONE);
        output.putInt("syncedLiquidColor", this.computeLiquidColor());
        output.putFloat("syncedLiquidFill", this.computeLiquidFill());
        if (!this.circulationJobs.isEmpty()) {
            List<DigestionJob> circList = this.circulationJobs.entrySet().stream()
                    .sorted(Comparator.comparing(Map.Entry::getKey))
                    .map(Map.Entry::getValue)
                    .toList();
            output.store("circulationJobs", DigestionJob.CODEC.listOf(), circList);
        } else {
            output.discard("circulationJobs");
        }
        if (!this.crystallizationJobs.isEmpty()) {
            output.store("crystallizationJobs", DigestionJob.CODEC.listOf(), this.crystallizationJobs);
        } else {
            output.discard("crystallizationJobs");
        }
        // Keep a simple string list of circulation positions so restore pairs jobs deterministically.
        if (!this.circulationJobs.isEmpty()) {
            List<Long> circPos = this.circulationJobs.keySet().stream()
                    .sorted()
                    .map(BlockPos::asLong)
                    .toList();
            output.store("circulationPos", Codec.LONG.listOf(), circPos);
        } else {
            output.discard("circulationPos");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.targetDomain = input.read("targetDomain", SaltDomain.CODEC).orElse(null);
        input.child("input").ifPresentOrElse(
                this.input::deserialize,
                () -> this.input.set(0, ItemResource.EMPTY, 0)
        );
        this.digestion = input.read("digestion", DigestionJob.CODEC).orElse(null);
        this.syncedHasJob = input.getBooleanOr("syncedHasJob", this.digestion != null && this.digestion.stage != DigestionJob.Stage.DONE);
        this.syncedLiquidColor = input.getIntOr("syncedLiquidColor", this.computeLiquidColor());
        this.syncedLiquidFill = input.getFloatOr("syncedLiquidFill", this.computeLiquidFill());

        this.circulationJobs.clear();
        List<DigestionJob> circList = input.read("circulationJobs", DigestionJob.CODEC.listOf()).orElse(List.of());
        List<Long> circPos = input.read("circulationPos", Codec.LONG.listOf()).orElse(List.of());
        for (int i = 0; i < circList.size(); i++) {
            BlockPos pos = i < circPos.size() ? BlockPos.of(circPos.get(i)) : this.worldPosition.offset(i, 0, 0);
            this.circulationJobs.put(pos, circList.get(i));
        }

        this.crystallizationJobs.clear();
        this.crystallizationJobs.addAll(input.read("crystallizationJobs", DigestionJob.CODEC.listOf()).orElse(List.of()));
    }

    /**
     * Single-slot input inventory accepting only principle salt items.
     */
    public class InputSlot extends MonitoredItemStackHandler {

        public InputSlot() {
            super(1);
        }

        @Override
        public boolean isValid(int slot, ItemResource resource) {
            return PrincipleLookup.saltOf(resource).isPresent();
        }

        @Override
        protected void onContentTypeChanged(int slot, ItemStack oldStack, ItemStack newStack) {
            DigestionVesselBlockEntity.this.setChanged();
        }

        @Override
        protected void onContentsChanged(int slot, ItemStack previousContents) {
            DigestionVesselBlockEntity.this.setChanged();
        }
    }
}
