// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeCapBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeChamberBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeController;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanSiphonBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVisual;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.recipe.AccumulationRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredFluidTank;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Output accumulator and controller of the Sal Ammoniac apparatus multiblock.
 * <p>
 * Runs in two pipeline stages:
 * <ul>
 *     <li><b>Circulation</b>: parallel across valid side-by-side 2-block Pelican assemblies ({@link PelicanVesselBlockEntity}
 *     + {@link PelicanSiphonBlockEntity}), pulling solutes and/or evaporant fluids from network {@link TankBlockEntity}s
 *     without requiring a heater.</li>
 *     <li><b>Phase Separation</b>: a single shared slot, sped up by complete 3-block centrifuge stacks
 *     ({@link StageSpeed}) and scaled by centrifuge motor motion ratio.</li>
 * </ul>
 * Finished fluids are deposited atomically across all valid {@link SalAmmoniacAccumulatorBlockEntity} stacks
 * (4000 mB per 4-ampoule accumulator).
 */
public class SalAmmoniacAccumulatorBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity, CentrifugeController {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("sal_ammoniac_accumulator"))
            .require(ApparatusRole.SAL_AMMONIAC_ACCUMULATOR, 1)
            .require(ApparatusRole.SAL_AMMONIAC_CONDENSER, 1)
            .require(ApparatusRole.PELICAN_VESSEL, 1)
            .require(ApparatusRole.PELICAN_SIPHON, 1)
            .require(ApparatusRole.CENTRIFUGE_MOTOR, 1)
            .require(ApparatusRole.CENTRIFUGE_CHAMBER, 1)
            .require(ApparatusRole.CENTRIFUGE_CAP, 1)
            .adjacent(ApparatusRole.SAL_AMMONIAC_ACCUMULATOR, Direction.UP, ApparatusRole.SAL_AMMONIAC_CONDENSER)
            .adjacent(ApparatusRole.SAL_AMMONIAC_CONDENSER, Direction.DOWN, ApparatusRole.SAL_AMMONIAC_ACCUMULATOR)
            .adjacentLocal(ApparatusRole.PELICAN_VESSEL, Direction.EAST, ApparatusRole.PELICAN_SIPHON)
            .adjacentLocal(ApparatusRole.PELICAN_SIPHON, Direction.WEST, ApparatusRole.PELICAN_VESSEL)
            .adjacent(ApparatusRole.CENTRIFUGE_MOTOR, Direction.UP, ApparatusRole.CENTRIFUGE_CHAMBER)
            .adjacent(ApparatusRole.CENTRIFUGE_CHAMBER, Direction.DOWN, ApparatusRole.CENTRIFUGE_MOTOR)
            .adjacent(ApparatusRole.CENTRIFUGE_CHAMBER, Direction.UP, ApparatusRole.CENTRIFUGE_CAP)
            .adjacent(ApparatusRole.CENTRIFUGE_CAP, Direction.DOWN, ApparatusRole.CENTRIFUGE_CHAMBER)
            .optional(ApparatusRole.TANK)
            .optional(ApparatusRole.PUMP)
            .build();

    public static final int CAPACITY = FluidType.BUCKET_VOLUME * 4;
    public static final double CIRCULATION_SHARE = 0.6;

    protected final AnimatableInstanceCache animatableInstanceCache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<SalAmmoniacAccumulatorBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("sal_ammoniac_accumulator", true);

    public final Tank tank;

    @Nullable
    private SeparationJob separation;

    /** Ticks since the condensers were last synced with the current separation job, for coarse corrections. */
    private int ticksSinceCondenserSync = 0;
    @Nullable
    private String lastCondenserSyncSignature;

    /** Last pelican circulation snapshot signature and game tick it was sent, per vessel, for coarse corrections. */
    private final Map<BlockPos, String> lastPelicanSyncSignature = new HashMap<>();
    private final Map<BlockPos, Long> lastPelicanSyncTick = new HashMap<>();

    public SalAmmoniacAccumulatorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.SAL_AMMONIAC_ACCUMULATOR.get(), pos, state);
        this.tank = new Tank(CAPACITY, e -> true);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.SAL_AMMONIAC_ACCUMULATOR;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    public @Nullable SalAmmoniacAccumulatorBlockEntity getMasterAccumulator() {
        return this.getMaster() instanceof SalAmmoniacAccumulatorBlockEntity masterAcc ? masterAcc : null;
    }

    public boolean hasSeparatingFluid() {
        SalAmmoniacAccumulatorBlockEntity master = this.getMasterAccumulator();
        return master != null && master.separation != null;
    }

    /** The current separation job of the master, or null. Exposed for gametests to inject progress. */
    public @Nullable SeparationJob getSeparationJob() {
        SalAmmoniacAccumulatorBlockEntity master = this.getMasterAccumulator();
        return master == null ? null : master.separation;
    }

    @Override
    public boolean hasSeparationWork() {
        SalAmmoniacAccumulatorBlockEntity master = this.getMasterAccumulator();
        return master != null && master.separation != null && !master.separation.separated;
    }

    @Override
    public boolean isApparatusOperating(ApparatusNetwork network) {
        SalAmmoniacAccumulatorBlockEntity master = this.getMasterAccumulator();
        if (master == null) {
            master = this;
        }
        if (master.level == null || !master.isRunning(network)) {
            return false;
        }
        for (BlockPos pos : network.getPartsWithRole(ApparatusRole.PELICAN_VESSEL)) {
            if (master.level.hasChunkAt(pos)) {
                BlockState state = master.level.getBlockState(pos);
                if (state.hasProperty(PelicanVesselBlock.ACTIVE) && state.getValue(PelicanVesselBlock.ACTIVE)) {
                    return true;
                }
            }
        }
        return master.hasSeparationWork();
    }

    public static List<RecipeHolder<AccumulationRecipe>> findSoluteRecipes(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return List.of();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.ACCUMULATION.get(), level).stream()
                .filter(holder -> holder.value().hasSolute() && holder.value().solute().test(stack))
                .toList();
    }

    public static List<RecipeHolder<AccumulationRecipe>> findEvaporantOnlyRecipes(Level level) {
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.ACCUMULATION.get(), level).stream()
                .filter(holder -> !holder.value().hasSolute() && holder.value().hasEvaporant())
                .toList();
    }

    public void tickServer() {
        this.serverTick();

        SalAmmoniacAccumulatorBlockEntity master = this.getMasterAccumulator();
        if (master == null || master != this) {
            if (master == null) {
                this.freezeCondenserAbove();
            }
            this.handOverToMaster(master);
            return;
        }

        ApparatusNetwork scan = this.getLastScan();
        if (!this.isRunning(scan)) {
            this.setPelicansActive(scan, false);
            this.setAccumulatorsActive(scan, false);
            this.stopCentrifuges(scan);
            if (scan != null) {
                this.syncPelicans(this.validPelicans(scan), false);
            }
            this.syncCondensers(scan, 0.0, false);
            return;
        }

        List<PelicanVesselBlockEntity> pelicans = this.validPelicans(scan);
        List<CentrifugeMotorBlockEntity> centrifuges = this.validCentrifuges(scan);

        for (PelicanVesselBlockEntity pelican : pelicans) {
            if (!pelican.hasCirculationJob()) {
                this.startCirculation(pelican, pelicans, scan);
            }
            PelicanVesselBlockEntity.CirculationJob job = pelican.getCirculationJob();
            boolean progressed = false;
            if (job != null && !job.circulated) {
                job.progress += 1.0;
                if (job.progress >= job.circulationTicks) {
                    job.circulated = true;
                }
                pelican.setChanged();
                progressed = true;
            }
            pelican.setAssemblyActive(progressed);
        }

        this.syncPelicans(pelicans, true);

        if (this.separation == null) {
            for (PelicanVesselBlockEntity pelican : pelicans) {
                PelicanVesselBlockEntity.CirculationJob job = pelican.getCirculationJob();
                if (job != null && job.circulated) {
                    this.separation = new SeparationJob(job.solute, job.evaporant, job.result, job.circulationTicks, job.separationTicks);
                    if (this.level != null) {
                        pelican.setDraining(job.result,
                                PelicanVisual.vesselLevelPx(job.progress, job.circulationTicks, !job.evaporant.isEmpty()),
                                this.level.getGameTime());
                    }
                    pelican.setCirculationJob(null);
                    this.setChanged();
                    break;
                }
            }
        }

        boolean separatingActive = false;
        double separationSpeed = 0.0;
        SeparationJob sep = this.separation;
        if (sep != null) {
            if (!sep.separated) {
                separationSpeed = MotionWork.speed(this.level, centrifuges, centrifuge -> true);
                if (separationSpeed > 0) {
                    sep.progress += separationSpeed;
                    this.setChanged();
                    separatingActive = true;
                }
                if (sep.progress >= sep.separationTicks) {
                    sep.separated = true;
                }
            }
            if (sep.separated && this.insertIntoAccumulators(scan, sep.result, false)) {
                this.startCondenserDrain(scan, sep);
                this.separation = null;
                this.setChanged();
            }
        }
        this.setAccumulatorsActive(scan, separatingActive);
        this.syncCondensers(scan, separationSpeed, true);
    }

    private void handOverToMaster(@Nullable SalAmmoniacAccumulatorBlockEntity master) {
        if (master == null || this.level == null) {
            return;
        }
        if (this.separation != null && master.separation == null) {
            master.separation = this.separation;
            this.separation = null;
            master.ticksSinceCondenserSync = 0;
            master.lastCondenserSyncSignature = null;
            master.setChanged();
            this.setChanged();
        }
        this.ticksSinceCondenserSync = 0;
        this.lastCondenserSyncSignature = null;
    }

    private boolean isRunning(@Nullable ApparatusNetwork scan) {
        if (scan == null || this.level == null || !scan.isComplete() || scan.hasMixedMachines()) {
            return false;
        }
        for (var required : MACHINE_TYPE.requiredRoles().entrySet()) {
            if (scan.getPartsWithRole(required.getKey()).size() < required.getValue()) {
                return false;
            }
        }
        return !this.validAccumulators(scan).isEmpty()
                && !this.validPelicans(scan).isEmpty()
                && !this.validCentrifuges(scan).isEmpty();
    }

    private List<SalAmmoniacAccumulatorBlockEntity> validAccumulators(ApparatusNetwork scan) {
        List<SalAmmoniacAccumulatorBlockEntity> result = new ArrayList<>();
        if (this.level == null) {
            return result;
        }
        List<BlockPos> positions = new ArrayList<>(scan.getPartsWithRole(ApparatusRole.SAL_AMMONIAC_ACCUMULATOR));
        positions.sort(Comparator.naturalOrder());
        var condensers = scan.getPartsWithRole(ApparatusRole.SAL_AMMONIAC_CONDENSER);
        for (BlockPos pos : positions) {
            if (this.level.getBlockEntity(pos) instanceof SalAmmoniacAccumulatorBlockEntity acc
                    && condensers.contains(pos.above())
                    && this.level.getBlockEntity(pos.above()) instanceof SalAmmoniacCondenserBlockEntity) {
                result.add(acc);
            }
        }
        return result;
    }

    private List<PelicanVesselBlockEntity> validPelicans(ApparatusNetwork scan) {
        List<PelicanVesselBlockEntity> pelicans = new ArrayList<>();
        if (this.level == null) {
            return pelicans;
        }
        List<BlockPos> positions = new ArrayList<>(scan.getPartsWithRole(ApparatusRole.PELICAN_VESSEL));
        positions.sort(Comparator.naturalOrder());
        var siphons = scan.getPartsWithRole(ApparatusRole.PELICAN_SIPHON);
        for (BlockPos pos : positions) {
            if (this.level.getBlockEntity(pos) instanceof PelicanVesselBlockEntity vessel
                    && vessel.isPairComplete()
                    && siphons.contains(vessel.getSiphonPos())) {
                pelicans.add(vessel);
            }
        }
        return pelicans;
    }

    private List<CentrifugeMotorBlockEntity> validCentrifuges(ApparatusNetwork scan) {
        List<CentrifugeMotorBlockEntity> centrifuges = new ArrayList<>();
        if (this.level == null) {
            return centrifuges;
        }
        List<BlockPos> positions = new ArrayList<>(scan.getPartsWithRole(ApparatusRole.CENTRIFUGE_MOTOR));
        positions.sort(Comparator.naturalOrder());
        var chambers = scan.getPartsWithRole(ApparatusRole.CENTRIFUGE_CHAMBER);
        var caps = scan.getPartsWithRole(ApparatusRole.CENTRIFUGE_CAP);
        for (BlockPos pos : positions) {
            if (this.level.getBlockEntity(pos) instanceof CentrifugeMotorBlockEntity motor
                    && motor.isStackComplete()
                    && chambers.contains(pos.above())
                    && caps.contains(pos.above(2))) {
                centrifuges.add(motor);
            }
        }
        return centrifuges;
    }

    private void startCirculation(PelicanVesselBlockEntity target, List<PelicanVesselBlockEntity> pelicans, ApparatusNetwork scan) {
        if (this.level == null) {
            return;
        }

        List<PelicanVesselBlockEntity> ordered = new ArrayList<>(pelicans.size());
        ordered.add(target);
        for (PelicanVesselBlockEntity p : pelicans) {
            if (p != target) {
                ordered.add(p);
            }
        }

        boolean anySoluteWaiting = false;
        for (PelicanVesselBlockEntity source : ordered) {
            ItemStack solute = source.getInputSolute();
            if (solute.isEmpty()) {
                continue;
            }
            anySoluteWaiting = true;
            for (RecipeHolder<AccumulationRecipe> holder : findSoluteRecipes(this.level, solute)) {
                AccumulationRecipe recipe = holder.value();
                if (!recipe.hasEvaporant() || this.drainEvaporant(scan, recipe.evaporant())) {
                    target.setCirculationJob(this.createCirculationJob(solute.copyWithCount(1), recipe));
                    source.takeInputSolute(1);
                    return;
                }
            }
        }

        if (!anySoluteWaiting) {
            for (RecipeHolder<AccumulationRecipe> holder : findEvaporantOnlyRecipes(this.level)) {
                AccumulationRecipe recipe = holder.value();
                if (recipe.hasEvaporant() && this.drainEvaporant(scan, recipe.evaporant())) {
                    target.setCirculationJob(this.createCirculationJob(ItemStack.EMPTY, recipe));
                    return;
                }
            }
        }
    }

    private PelicanVesselBlockEntity.CirculationJob createCirculationJob(ItemStack solute, AccumulationRecipe recipe) {
        int circulationTicks = Math.max(1, (int) Math.round(recipe.time() * CIRCULATION_SHARE));
        int separationTicks = Math.max(1, recipe.time() - circulationTicks);
        FluidStack result = recipe.result().create();
        // A representative evaporant stack (first fluid of the ingredient) for the condenser visual;
        // the actual fluid has already been drained by the caller. Empty when the recipe has none.
        FluidStack evaporant = FluidStack.EMPTY;
        if (recipe.hasEvaporant()) {
            evaporant = recipe.evaporant().ingredient().fluids().stream().findFirst()
                    .map(holder -> new FluidStack(holder.value(), recipe.evaporant().amount()))
                    .orElse(FluidStack.EMPTY);
        }
        return new PelicanVesselBlockEntity.CirculationJob(solute, evaporant, result, circulationTicks, separationTicks);
    }

    /**
     * Pushes the current separation state to every condenser in the network. Sent on job start,
     * when the speed changes, when the job finishes or stalls, and as a coarse correction every
     * 20 ticks while a job runs; the client interpolates between syncs. Draining pools are tracked
     * separately on the condenser so new jobs show immediately while the old pool fades out.
     * When {@code running} is false or {@code scan} is null, condensers without a job are frozen
     * instead of cleared so incomplete or broken networks do not keep extrapolating.
     */
    private void syncCondensers(@Nullable ApparatusNetwork scan, double separationSpeed, boolean running) {
        if (this.level == null) {
            return;
        }
        if (scan == null) {
            this.ticksSinceCondenserSync = 0;
            this.lastCondenserSyncSignature = null;
            this.freezeCondenserAbove();
            return;
        }
        if (this.separation == null) {
            this.ticksSinceCondenserSync = 0;
            this.lastCondenserSyncSignature = null;
            for (SalAmmoniacCondenserBlockEntity condenser : condensers(scan)) {
                if (running) {
                    condenser.clearSeparation();
                } else {
                    condenser.freeze();
                }
            }
            return;
        }
        SeparationJob job = this.separation;
        String signature = BuiltInRegistries.FLUID.getKey(job.evaporant.getFluid()) + "|" + BuiltInRegistries.FLUID.getKey(job.result.getFluid())
                + "|" + job.separationTicks + "|" + job.cycleCount + "|" + job.separated
                + "|" + Math.round(separationSpeed * 1000.0);
        this.ticksSinceCondenserSync++;
        if (signature.equals(this.lastCondenserSyncSignature) && this.ticksSinceCondenserSync < 20) {
            return;
        }
        this.lastCondenserSyncSignature = signature;
        this.ticksSinceCondenserSync = 0;
        for (SalAmmoniacCondenserBlockEntity condenser : condensers(scan)) {
            condenser.applySeparationSnapshot(job.evaporant, job.result, job.progress, job.separationTicks,
                    job.cycleCount, job.separated ? 0.0 : separationSpeed, !job.separated, true);
        }
    }

    /**
     * Pushes the current circulation state to every valid pelican vessel. Sent on job start,
     * when a job circulates (progress stops), and as a coarse correction every 20 ticks while a
     * job runs; the client interpolates between syncs. When {@code running} is false the vessels
     * are frozen instead of cleared so a broken or incomplete network does not keep extrapolating.
     * Draining handed-over jobs are tracked separately on the vessel (see the hand-over loop in
     * {@link #tickServer}), so a new job starting during a drain shows immediately.
     */
    private void syncPelicans(List<PelicanVesselBlockEntity> pelicans, boolean running) {
        if (this.level == null) {
            return;
        }
        if (!running) {
            for (PelicanVesselBlockEntity pelican : pelicans) {
                pelican.freeze();
                // Drop the sync bookkeeping so resuming sends a fresh snapshot at once instead of
                // skipping it on a still-fresh signature and leaving the client frozen.
                this.lastPelicanSyncSignature.remove(pelican.getBlockPos());
                this.lastPelicanSyncTick.remove(pelican.getBlockPos());
            }
            return;
        }
        long now = this.level.getGameTime();
        for (PelicanVesselBlockEntity pelican : pelicans) {
            PelicanVesselBlockEntity.CirculationJob job = pelican.getCirculationJob();
            if (job == null) {
                pelican.clearCirculation();
                this.lastPelicanSyncSignature.remove(pelican.getBlockPos());
                this.lastPelicanSyncTick.remove(pelican.getBlockPos());
                continue;
            }
            double progressPerTick = job.circulated ? 0.0 : 1.0;
            String signature = fluidKey(job.evaporant) + "|" + fluidKey(job.result)
                    + "|" + job.circulationTicks + "|" + job.circulated
                    + "|" + Math.round(progressPerTick * 1000.0);
            Long lastSyncTick = this.lastPelicanSyncTick.get(pelican.getBlockPos());
            // A circulating job whose vessel is frozen (e.g. by the vessel's own ticker after a pipe
            // break dropped it out of the scan) must sync at once, not on the 20-tick coarse timer.
            boolean frozen = !job.circulated && pelican.hasVisualJob() && pelican.getVisualProgressPerTick() == 0.0;
            if (!frozen && signature.equals(this.lastPelicanSyncSignature.get(pelican.getBlockPos()))
                    && lastSyncTick != null && now - lastSyncTick < 20) {
                continue;
            }
            pelican.applyCirculationSnapshot(job.evaporant, job.result, job.progress, job.circulationTicks,
                    progressPerTick, !job.circulated, job.circulated);
            this.lastPelicanSyncSignature.put(pelican.getBlockPos(), signature);
            this.lastPelicanSyncTick.put(pelican.getBlockPos(), now);
        }
    }

    private static String fluidKey(FluidStack stack) {
        return stack.isEmpty() ? "empty" : BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString();
    }

    private void freezeCondenserAbove() {
        if (this.level != null && this.level.hasChunkAt(this.getBlockPos().above())
                && this.level.getBlockEntity(this.getBlockPos().above()) instanceof SalAmmoniacCondenserBlockEntity condenser) {
            condenser.freeze();
        }
    }

    private List<SalAmmoniacCondenserBlockEntity> condensers(ApparatusNetwork scan) {
        List<SalAmmoniacCondenserBlockEntity> result = new ArrayList<>();
        for (SalAmmoniacAccumulatorBlockEntity accumulator : this.validAccumulators(scan)) {
            if (this.level != null && this.level.getBlockEntity(accumulator.getBlockPos().above())
                    instanceof SalAmmoniacCondenserBlockEntity condenser) {
                result.add(condenser);
            }
        }
        return result;
    }

    private void startCondenserDrain(ApparatusNetwork scan, SeparationJob job) {
        if (this.level == null) {
            return;
        }
        for (SalAmmoniacCondenserBlockEntity condenser : condensers(scan)) {
            condenser.setDraining(job.result, job.separationTicks, job.cycleCount, this.level.getGameTime());
        }
    }

    private boolean hasEvaporant(ApparatusNetwork scan, SizedFluidIngredient evaporant) {
        if (this.level == null) {
            return false;
        }
        int available = 0;
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.TANK).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof TankBlockEntity tankBlockEntity) {
                FluidStack fluid = tankBlockEntity.tank.getFluid();
                if (!fluid.isEmpty() && evaporant.ingredient().test(fluid)) {
                    available += tankBlockEntity.tank.getFluidAmount();
                }
            }
        }
        return available >= evaporant.amount();
    }

    private boolean drainEvaporant(ApparatusNetwork scan, SizedFluidIngredient evaporant) {
        if (this.level == null) {
            return false;
        }
        List<TankBlockEntity.Tank> tanks = new ArrayList<>();
        int available = 0;
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.TANK).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof TankBlockEntity tankBlockEntity) {
                TankBlockEntity.Tank tank = tankBlockEntity.tank;
                FluidStack fluid = tank.getFluid();
                if (!fluid.isEmpty() && evaporant.ingredient().test(fluid)) {
                    tanks.add(tank);
                    available += tank.getFluidAmount();
                }
            }
        }
        int required = evaporant.amount();
        if (available < required) {
            return false;
        }

        int remaining = required;
        for (TankBlockEntity.Tank tank : tanks) {
            if (remaining <= 0) {
                break;
            }
            int take = Math.min(remaining, tank.getFluidAmount());
            tank.drain(take, false);
            remaining -= take;
        }
        return true;
    }

    private boolean insertIntoAccumulators(ApparatusNetwork scan, FluidStack stack, boolean simulate) {
        if (this.level == null || stack.isEmpty()) {
            return false;
        }
        List<SalAmmoniacAccumulatorBlockEntity> targets = this.validAccumulators(scan);

        int simulatedTotal = 0;
        int remaining = stack.getAmount();
        for (SalAmmoniacAccumulatorBlockEntity target : targets) {
            if (remaining <= 0) {
                break;
            }
            int accepted = target.tank.fill(stack.copyWithAmount(remaining), true);
            simulatedTotal += accepted;
            remaining -= accepted;
        }
        if (simulatedTotal < stack.getAmount()) {
            return false;
        }
        if (simulate) {
            return true;
        }

        int toFill = stack.getAmount();
        BlockPos filledPos = null;
        for (SalAmmoniacAccumulatorBlockEntity target : targets) {
            if (toFill <= 0) {
                break;
            }
            int accepted = target.tank.fill(stack.copyWithAmount(toFill), false);
            if (accepted > 0 && filledPos == null) {
                filledPos = target.getBlockPos();
            }
            toFill -= accepted;
        }
        if (filledPos != null) {
            this.level.playSound(null, filledPos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS,
                    0.45F, 0.95F + this.level.getRandom().nextFloat() * 0.1F);
        }
        return true;
    }

    private Optional<SizedFluidIngredient> missingWaitingEvaporant(ApparatusNetwork scan, List<PelicanVesselBlockEntity> pelicans) {
        if (this.level == null) {
            return Optional.empty();
        }
        for (PelicanVesselBlockEntity pelican : pelicans) {
            ItemStack solute = pelican.getInputSolute();
            if (!solute.isEmpty()) {
                List<RecipeHolder<AccumulationRecipe>> matches = findSoluteRecipes(this.level, solute);
                if (!matches.isEmpty() && matches.stream().noneMatch(h -> !h.value().hasEvaporant() || this.hasEvaporant(scan, h.value().evaporant()))) {
                    return matches.stream()
                            .map(h -> h.value().evaporant())
                            .filter(e -> e != null)
                            .findFirst();
                }
            }
        }
        return Optional.empty();
    }

    private static Component evaporantDisplayName(SizedFluidIngredient evaporant) {
        return evaporant.ingredient().fluids().stream()
                .findFirst()
                .map(holder -> holder.value().getFluidType().getDescription())
                .orElseGet(() -> Component.translatable("theurgy.apparatus.sal_ammoniac.evaporant_fallback"));
    }

    private void setPelicansActive(@Nullable ApparatusNetwork scan, boolean active) {
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.PELICAN_VESSEL)) {
            if (this.level.getBlockEntity(pos) instanceof PelicanVesselBlockEntity pelican) {
                pelican.setAssemblyActive(active);
            }
        }
    }

    private void setAccumulatorsActive(@Nullable ApparatusNetwork scan, boolean active) {
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.SAL_AMMONIAC_ACCUMULATOR)) {
            if (!this.level.hasChunkAt(pos)) {
                continue;
            }
            BlockState accState = this.level.getBlockState(pos);
            if (accState.getBlock() instanceof SalAmmoniacAccumulatorBlock && accState.getValue(SalAmmoniacAccumulatorBlock.ACTIVE) != active) {
                this.level.setBlock(pos, accState.setValue(SalAmmoniacAccumulatorBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
            }
            BlockPos condenserPos = pos.above();
            if (this.level.hasChunkAt(condenserPos)) {
                BlockState condState = this.level.getBlockState(condenserPos);
                if (condState.getBlock() instanceof SalAmmoniacCondenserBlock && condState.getValue(SalAmmoniacCondenserBlock.ACTIVE) != active) {
                    this.level.setBlock(condenserPos, condState.setValue(SalAmmoniacCondenserBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private void stopCentrifuges(@Nullable ApparatusNetwork scan) {
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.CENTRIFUGE_MOTOR)) {
            if (this.level.getBlockEntity(pos) instanceof CentrifugeMotorBlockEntity motor) {
                motor.stop();
            }
        }
    }

    @Override
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        List<Component> lines = new ArrayList<>();
        SalAmmoniacAccumulatorBlockEntity master = this.getMasterAccumulator();
        if (master == null) {
            master = this;
        }
        if (this.level == null) {
            return lines;
        }

        List<PelicanVesselBlockEntity> pelicans = this.validPelicans(network);
        List<CentrifugeMotorBlockEntity> centrifuges = this.validCentrifuges(network);

        int recipeTime = AccumulationRecipe.DEFAULT_TIME;
        for (PelicanVesselBlockEntity pelican : pelicans) {
            ItemStack solute = pelican.getInputSolute();
            if (!solute.isEmpty()) {
                List<RecipeHolder<AccumulationRecipe>> matches = findSoluteRecipes(this.level, solute);
                if (!matches.isEmpty()) {
                    recipeTime = matches.get(0).value().time();
                    break;
                }
            }
        }

        int circulationBase = Math.max(1, (int) Math.round(recipeTime * CIRCULATION_SHARE));
        int separationBase = Math.max(1, recipeTime - circulationBase);

        int circulationPerItem = pelicans.isEmpty() ? StageSpeed.NEVER : (int) Math.ceil(circulationBase / (double) pelicans.size());
        int separationPerItem = StageSpeed.effectiveTicks(separationBase, centrifuges.size());

        lines.add(Component.translatable("theurgy.apparatus.sal_ammoniac.stage_circulation", circulationPerItem, pelicans.size()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("theurgy.apparatus.sal_ammoniac.stage_separation", separationPerItem, centrifuges.size()).withStyle(ChatFormatting.GRAY));

        String bottleneck = separationPerItem > circulationPerItem
                ? "theurgy.apparatus.sal_ammoniac.stage.separation"
                : "theurgy.apparatus.sal_ammoniac.stage.circulation";
        lines.add(Component.translatable("theurgy.apparatus.sal_ammoniac.bottleneck", Component.translatable(bottleneck)).withStyle(ChatFormatting.AQUA));

        if (!this.isRunning(network)) {
            lines.add(Component.translatable("theurgy.apparatus.sal_ammoniac.blocked.not_running").withStyle(ChatFormatting.YELLOW));
            return lines;
        }

        if (pelicans.stream().anyMatch(p -> !p.hasCirculationJob())) {
            Optional<SizedFluidIngredient> missingEvaporant = master.missingWaitingEvaporant(network, pelicans);
            if (missingEvaporant.isPresent()) {
                lines.add(Component.translatable("theurgy.apparatus.sal_ammoniac.blocked.no_evaporant",
                        evaporantDisplayName(missingEvaporant.get()), missingEvaporant.get().amount()).withStyle(ChatFormatting.RED));
            }
        }

        if (master.separation != null && master.separation.separated
                && !master.insertIntoAccumulators(network, master.separation.result, true)) {
            lines.add(Component.translatable("theurgy.apparatus.sal_ammoniac.blocked.tank_full").withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        SalAmmoniacAccumulatorBlockEntity master = this.getMasterAccumulator();
        if (master == null || !this.isRunning(network)) {
            return -1.0F;
        }

        SeparationJob sep = master.separation;
        if (sep != null) {
            if (sep.separated) {
                return 1.0F;
            }
            float total = Math.max(1, sep.circulationTicks + sep.separationTicks);
            return Mth.clamp((float) ((sep.circulationTicks + sep.progress) / total), 0.0F, 1.0F);
        }

        float best = -1.0F;
        for (PelicanVesselBlockEntity pelican : this.validPelicans(network)) {
            PelicanVesselBlockEntity.CirculationJob job = pelican.getCirculationJob();
            if (job != null) {
                float total = Math.max(1, job.circulationTicks + job.separationTicks);
                float p = Mth.clamp((float) (job.progress / total), 0.0F, 1.0F);
                best = Math.max(best, p);
            }
        }
        return best;
    }

    @Override
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        SalAmmoniacAccumulatorBlockEntity master = this.getMasterAccumulator();
        if (master == null || this.level == null) {
            return Optional.empty();
        }
        BlockEntity lookedAtBe = this.level.getBlockEntity(lookedAtPos);
        if (lookedAtBe instanceof PelicanVesselBlockEntity pelican) {
            List<PelicanVesselBlockEntity> list = List.of(pelican);
            Optional<SizedFluidIngredient> missing = master.missingWaitingEvaporant(network, list);
            if (missing.isPresent()) {
                return Optional.of(Component.translatable("theurgy.apparatus.sal_ammoniac.blocked.no_evaporant",
                        evaporantDisplayName(missing.get()), missing.get().amount()));
            }
            return Optional.empty();
        }
        if (lookedAtBe instanceof SalAmmoniacAccumulatorBlockEntity || lookedAtBe instanceof SalAmmoniacCondenserBlockEntity) {
            if (master.separation != null && master.separation.separated
                    && !master.insertIntoAccumulators(network, master.separation.result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.sal_ammoniac.blocked.tank_full"));
            }
            return Optional.empty();
        }
        if (lookedAtBe instanceof CentrifugeMotorBlockEntity
                || lookedAtBe instanceof CentrifugeChamberBlockEntity
                || lookedAtBe instanceof CentrifugeCapBlockEntity) {
            if (master.separation != null && !master.separation.separated
                    && master.validCentrifuges(network).stream().allMatch(c -> c.getMotionRatio() <= 0)) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.error.centrifuge_motor.no_motion"));
            }
        }
        return Optional.empty();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) {
            return;
        }
        if (this.separation != null && !this.separation.solute.isEmpty()) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.separation.solute);
        }
    }

    public void sendBlockUpdated() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput tankOutput = output.child("tank");
        this.tank.serialize(tankOutput);
        if (tankOutput.isEmpty()) {
            output.discard("tank");
        }
        saveSeparation(output, "separation", this.separation);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("tank").ifPresentOrElse(this.tank::deserialize, () -> this.tank.setFluid(FluidStack.EMPTY));
        this.separation = loadSeparation(input, "separation");
    }

    private static void saveSeparation(ValueOutput output, String key, @Nullable SeparationJob job) {
        if (job == null) {
            output.discard(key);
            return;
        }
        ValueOutput jobOutput = output.child(key);
        if (!job.solute.isEmpty()) {
            jobOutput.store("solute", ItemStack.CODEC, job.solute);
        }
        if (!job.evaporant.isEmpty()) {
            jobOutput.store("evaporant", FluidStack.CODEC, job.evaporant);
        }
        jobOutput.store("result", FluidStack.CODEC, job.result);
        jobOutput.putInt("circulationTicks", job.circulationTicks);
        jobOutput.putInt("separationTicks", job.separationTicks);
        jobOutput.putInt("cycleCount", job.cycleCount);
        jobOutput.putDouble("progress", job.progress);
        jobOutput.putBoolean("separated", job.separated);
    }

    private static @Nullable SeparationJob loadSeparation(ValueInput input, String key) {
        return input.child(key).flatMap(jobInput -> {
            Optional<FluidStack> result = jobInput.read("result", FluidStack.CODEC);
            if (result.isEmpty()) {
                return Optional.empty();
            }
            ItemStack solute = jobInput.read("solute", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            FluidStack evaporant = jobInput.read("evaporant", FluidStack.CODEC).orElse(FluidStack.EMPTY);
            SeparationJob job = new SeparationJob(
                    solute,
                    evaporant,
                    result.get(),
                    jobInput.getIntOr("circulationTicks", 1),
                    jobInput.getIntOr("separationTicks", 1)
            );
            // Old saves have no cycle count: derive it the same way a fresh job would.
            int storedCycleCount = jobInput.getIntOr("cycleCount", -1);
            if (storedCycleCount > 0) {
                job.cycleCount = storedCycleCount;
            }
            job.progress = jobInput.getDoubleOr("progress", 0);
            job.separated = jobInput.getBooleanOr("separated", false);
            return Optional.of(job);
        }).orElse(null);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<SalAmmoniacAccumulatorBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(SalAmmoniacAccumulatorBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animatableInstanceCache;
    }

    /** The shared separation stage of one circulation job. Exposed for gametests to inject progress. */
    public static class SeparationJob {
        public final ItemStack solute;
        public final FluidStack evaporant;
        public final FluidStack result;
        public final int circulationTicks;
        public final int separationTicks;
        /** Condensation cycles for this job, fixed at job start; see {@link CondensationVisual}. */
        public int cycleCount;
        public double progress = 0;
        public boolean separated = false;

        SeparationJob(ItemStack solute, FluidStack evaporant, FluidStack result, int circulationTicks, int separationTicks) {
            this.solute = solute;
            this.evaporant = evaporant;
            this.result = result;
            this.circulationTicks = circulationTicks;
            this.separationTicks = separationTicks;
            this.cycleCount = CondensationVisual.cycleCountForSeparationTicks(separationTicks);
        }
    }

    public class Tank extends MonitoredFluidTank {

        public Tank(int capacity, Predicate<FluidStack> validator) {
            super(capacity, validator);
        }

        @Override
        protected void onContentsChanged() {
            SalAmmoniacAccumulatorBlockEntity.this.setChanged();
            SalAmmoniacAccumulatorBlockEntity.this.sendBlockUpdated();
        }
    }
}
