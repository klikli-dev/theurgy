// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.reformation;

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
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorOutputHelper;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.SulfurReformationRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventExtractWrapper;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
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
import java.util.List;
import java.util.Optional;

/**
 * Controller of the Reformation multiblock apparatus: the reformation still.
 * <p>
 * Each valid still (a still on a flux coil) runs its own 1:1 sulfur aspect conversion in parallel. A job fixes its
 * source and target aspect when it starts, travels the shorter way around the six-aspect wheel and consumes mercury
 * flux from the coil below per working tick. Missing flux or a full collector pauses/blocks without losing the batch.
 */
public class ReformationStillBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("reformation"))
            .require(ApparatusRole.REFORMATION_STILL, 1)
            .require(ApparatusRole.FLUX_COIL, 1)
            .require(ApparatusRole.CRYSTALLIZER, 1)
            .require(ApparatusRole.COLLECTOR, 1)
            .adjacent(ApparatusRole.REFORMATION_STILL, Direction.DOWN, ApparatusRole.FLUX_COIL)
            .build();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<ReformationStillBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("reformation_still", true);

    /** Input inventory holding sulfurs to reform. Only the master's slot is used by the network. */
    public final InputSlot input;
    public final PreventExtractWrapper inputInsertOnly;

    /** Target aspect selected on the crystallizer, mirrored across the network (persisted on every still). */
    @Nullable
    private SulfurAspect targetAspect;

    /** In-flight reformation job held by this still tower (persisted on every still). */
    @Nullable
    private ReformationJob job;

    /** Last synced visual state on every still so the client never keeps stale colours/fills between jobs. */
    private float syncedLiquidFill = 0.0F;
    private int syncedLiquidColor = 0xFFFFFF;
    private int syncedSourceAspect = -1;
    private int syncedTargetAspect = -1;

    public ReformationStillBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.REFORMATION_STILL.get(), pos, state);
        this.input = new InputSlot();
        this.inputInsertOnly = new PreventExtractWrapper(this.input);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.REFORMATION_STILL;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<ReformationStillBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(ReformationStillBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable ReformationStillBlockEntity getMasterStill() {
        return this.getMaster() instanceof ReformationStillBlockEntity still ? still : null;
    }

    public @Nullable ReformationJob getJob() {
        return this.job;
    }

    public @Nullable SulfurAspect getTargetAspect() {
        return this.targetAspect;
    }

    public void setTargetAspect(@Nullable SulfurAspect aspect) {
        if (this.targetAspect != aspect) {
            this.targetAspect = aspect;
            this.setChanged();
            this.syncClient();
        }
    }

    /**
     * Sets or clears the target aspect from a player click, propagating to the master and all stills and crystallizers
     * of the network.
     */
    public void setTargetAspectFromPlayer(@Nullable SulfurAspect aspect) {
        this.applyTargetAspectToNetwork(aspect);
    }

    /**
     * Applies {@code aspect} to every still and crystallizer in this network (or to this still alone when the network
     * cannot be scanned).
     */
    public void applyTargetAspectToNetwork(@Nullable SulfurAspect aspect) {
        if (this.level == null) {
            this.setTargetAspect(aspect);
            return;
        }
        ApparatusNetwork scan = ApparatusNetwork.scan(this.level, this.getBlockPos());
        if (!scan.isComplete() || scan.hasMixedMachines() || scan.getMachineType(MACHINE_TYPE.id()).isEmpty()) {
            this.setTargetAspect(aspect);
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.REFORMATION_STILL)) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof ReformationStillBlockEntity still) {
                still.setTargetAspect(aspect);
            }
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.CRYSTALLIZER)) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof CrystallizerBlockEntity crystallizer) {
                crystallizer.setTargetAspect(aspect);
            }
        }
    }

    /**
     * @return the master reformation still of the network {@code pos} belongs to, or null if it is not a reformation
     * network (no reformation still controller, mixed machines, or unloaded)
     */
    public static @Nullable ReformationStillBlockEntity findReformationMaster(LevelReader level, BlockPos pos) {
        BlockPos node = ApparatusNetwork.resolveNodePos(level, pos);
        ApparatusNetwork scan = ApparatusNetwork.scan(level, node);
        if (!scan.isComplete() || scan.hasMixedMachines() || scan.getMachineType(MACHINE_TYPE.id()).isEmpty()) {
            return null;
        }
        Optional<BlockPos> masterPos = scan.getMasterController(MACHINE_TYPE.id());
        if (masterPos.isPresent() && level.hasChunkAt(masterPos.get())
                && level.getBlockEntity(masterPos.get()) instanceof ReformationStillBlockEntity master) {
            return master;
        }
        return null;
    }

    /**
     * @return the flux coil directly below this still, or null if missing or not loaded
     */
    public @Nullable FluxCoilBlockEntity fluxCoil() {
        if (this.level == null || !this.level.hasChunkAt(this.getBlockPos().below())) {
            return null;
        }
        return this.level.getBlockEntity(this.getBlockPos().below()) instanceof FluxCoilBlockEntity coil ? coil : null;
    }

    /**
     * @return visual fill level in {@code [0, 1]} for the tinted {@code liquid} bone. Zero hides it.
     */
    public float getLiquidFill() {
        if (this.level != null && this.level.isClientSide()) {
            return this.syncedLiquidFill;
        }
        return this.computeLiquidFill();
    }

    /**
     * @return RGB tint colour for the {@code liquid} bone, blended from the source aspect colour to the target aspect
     * colour with job progress.
     */
    public int getLiquidColor() {
        if (this.level != null && this.level.isClientSide()) {
            return this.syncedLiquidColor;
        }
        return this.computeLiquidColor();
    }

    public int getSourceAspectOrdinal() {
        if (this.level != null && this.level.isClientSide()) {
            return this.syncedSourceAspect;
        }
        return this.computeSourceAspectOrdinal();
    }

    public int getTargetAspectOrdinal() {
        if (this.level != null && this.level.isClientSide()) {
            return this.syncedTargetAspect;
        }
        return this.computeTargetAspectOrdinal();
    }

    private float computeLiquidFill() {
        if (this.job != null) {
            return Mth.clamp(0.35F + 0.65F * this.job.overallProgress(), 0.0F, 1.0F);
        }
        return 0.0F;
    }

    private int computeLiquidColor() {
        if (this.job == null) {
            return 0xFFFFFF;
        }
        return mixColor(this.job.source.color(), this.job.target.color(), this.job.overallProgress());
    }

    private int computeSourceAspectOrdinal() {
        return this.job != null ? this.job.source.ordinal() : -1;
    }

    private int computeTargetAspectOrdinal() {
        return this.job != null ? this.job.target.ordinal() : -1;
    }

    private static int mixColor(int from, int to, float t) {
        float clamped = Mth.clamp(t, 0.0F, 1.0F);
        int r = (int) Mth.lerp(clamped, (from >> 16) & 0xFF, (to >> 16) & 0xFF);
        int g = (int) Mth.lerp(clamped, (from >> 8) & 0xFF, (to >> 8) & 0xFF);
        int b = (int) Mth.lerp(clamped, from & 0xFF, to & 0xFF);
        return (r << 16) | (g << 8) | b;
    }

    private static int colorDistance(int first, int second) {
        return Math.abs(((first >> 16) & 0xFF) - ((second >> 16) & 0xFF))
                + Math.abs(((first >> 8) & 0xFF) - ((second >> 8) & 0xFF))
                + Math.abs((first & 0xFF) - (second & 0xFF));
    }

    private void syncVisualIfChanged(boolean force) {
        float fill = this.computeLiquidFill();
        int color = this.computeLiquidColor();
        int source = this.computeSourceAspectOrdinal();
        int target = this.computeTargetAspectOrdinal();
        boolean changed = force
                || source != this.syncedSourceAspect
                || target != this.syncedTargetAspect
                || Math.abs(fill - this.syncedLiquidFill) > 0.04F
                || colorDistance(color, this.syncedLiquidColor) >= 8;
        if (changed) {
            this.syncedLiquidFill = fill;
            this.syncedLiquidColor = color;
            this.syncedSourceAspect = source;
            this.syncedTargetAspect = target;
            this.setChanged();
            this.syncClient();
        }
    }

    private void syncClient() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static Optional<RecipeHolder<SulfurReformationRecipe>> findRecipe(Level level, SulfurAspect source, SulfurAspect target) {
        if (level == null || source == null || target == null) {
            return Optional.empty();
        }
        for (RecipeHolder<SulfurReformationRecipe> holder : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_REFORMATION.get(), level)) {
            SulfurReformationRecipe recipe = holder.value();
            if (recipe.source() == source && recipe.target() == target) {
                return Optional.of(holder);
            }
        }
        return Optional.empty();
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

    private List<ReformationStillBlockEntity> validStills(ApparatusNetwork scan) {
        List<ReformationStillBlockEntity> stills = new ArrayList<>();
        if (this.level == null) {
            return stills;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.REFORMATION_STILL).stream().sorted(Comparator.naturalOrder()).toList()) {
            if (this.level.hasChunkAt(pos)
                    && this.level.getBlockEntity(pos) instanceof ReformationStillBlockEntity still
                    && still.fluxCoil() != null) {
                stills.add(still);
            }
        }
        return stills;
    }

    private List<CrystallizerBlockEntity> crystallizers(ApparatusNetwork scan) {
        List<CrystallizerBlockEntity> list = new ArrayList<>();
        if (this.level == null) {
            return list;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.CRYSTALLIZER).stream().sorted(Comparator.naturalOrder()).toList()) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof CrystallizerBlockEntity crystallizer) {
                list.add(crystallizer);
            }
        }
        return list;
    }

    private List<CollectorBlockEntity> collectors(ApparatusNetwork scan) {
        return CollectorOutputHelper.collectors(this.level, scan);
    }

    public void tickServer() {
        this.serverTick();

        ReformationStillBlockEntity master = this.getMasterStill();
        if (master == null || master != this) {
            this.handOverToMaster(master);
            return;
        }

        ApparatusNetwork scan = this.getLastScan();
        if (scan == null || this.level == null || !scan.isComplete() || scan.hasMixedMachines()) {
            this.resetAllVisuals(scan);
            return;
        }

        List<ReformationStillBlockEntity> stills = this.validStills(scan);
        List<CrystallizerBlockEntity> crystallizers = this.crystallizers(scan);

        // Elect a target deterministically from the sorted stills then crystallizers when a new master has none.
        // A deliberate player clear clears every still and crystallizer simultaneously, so nothing re-adopts it.
        if (this.targetAspect == null) {
            for (ReformationStillBlockEntity still : stills) {
                if (still != this && still.targetAspect != null) {
                    this.setTargetAspect(still.targetAspect);
                    break;
                }
            }
            if (this.targetAspect == null) {
                for (CrystallizerBlockEntity crystallizer : crystallizers) {
                    if (crystallizer.getTargetAspect() != null) {
                        this.setTargetAspect(crystallizer.getTargetAspect());
                        break;
                    }
                }
            }
        }

        // Mirror the master's target to every still and crystallizer so the shared selection stays consistent.
        for (ReformationStillBlockEntity still : stills) {
            if (still != this && still.targetAspect != this.targetAspect) {
                still.setTargetAspect(this.targetAspect);
            }
        }
        for (CrystallizerBlockEntity crystallizer : crystallizers) {
            if (crystallizer.getTargetAspect() != this.targetAspect) {
                crystallizer.setTargetAspect(this.targetAspect);
            }
        }

        if (!this.evaluate(scan).valid()) {
            this.resetAllVisuals(scan);
            this.setCrystallizersIdle(crystallizers);
            return;
        }

        this.setCrystallizersIdle(crystallizers);
        List<CollectorBlockEntity> collectors = this.collectors(scan);

        for (ReformationStillBlockEntity still : stills) {
            if (still.job == null) {
                this.tryStartJob(still, collectors);
            }
            boolean progressed = this.progressJob(still, collectors);
            still.setStillActive(progressed);
            still.syncVisualIfChanged(false);
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.REFORMATION_STILL)) {
            if (this.level.hasChunkAt(pos)
                    && this.level.getBlockEntity(pos) instanceof ReformationStillBlockEntity still
                    && !stills.contains(still)) {
                still.setStillActive(false);
                FluxCoilBlockEntity coil = still.fluxCoil();
                if (coil != null) {
                    coil.setApparatusActive(false);
                }
                still.syncVisualIfChanged(false);
            }
        }
    }

    private void setCrystallizersIdle(List<CrystallizerBlockEntity> crystallizers) {
        for (CrystallizerBlockEntity crystallizer : crystallizers) {
            crystallizer.setApparatusActive(false);
            crystallizer.setCrystalStage(0);
        }
    }

    private void tryStartJob(ReformationStillBlockEntity still, List<CollectorBlockEntity> collectors) {
        if (this.level == null || still.job != null) {
            return;
        }
        ItemStack stack = ItemUtil.getStack(this.input, 0);
        if (stack.isEmpty()) {
            return;
        }
        Optional<SulfurAspect> sourceOpt = PrincipleLookup.sulfurOf(stack);
        if (sourceOpt.isEmpty()) {
            return;
        }
        SulfurAspect source = sourceOpt.get();
        SulfurAspect target = this.targetAspect;
        if (target == null || source == target) {
            return;
        }
        Optional<RecipeHolder<SulfurReformationRecipe>> recipeOpt = findRecipe(this.level, source, target);
        if (recipeOpt.isEmpty()) {
            return;
        }
        SulfurReformationRecipe recipe = recipeOpt.get().value();
        int needed = ReformationConstants.INPUT_COUNT;
        if (stack.getCount() < needed) {
            return;
        }
        FluxCoilBlockEntity coil = still.fluxCoil();
        if (coil == null) {
            return;
        }
        int fluxPerTick = recipe.getFluxPerTick();
        if (fluxPerTick <= 0 || !coil.hasFlux(fluxPerTick)) {
            return;
        }
        ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
        if (!CollectorOutputHelper.insert(this.level, collectors, result, true)) {
            return;
        }

        ItemStack ingredient = stack.copyWithCount(needed);
        int remaining = stack.getCount() - needed;
        this.input.set(0, remaining > 0 ? ItemResource.of(stack.copyWithCount(remaining)) : ItemResource.EMPTY, remaining);
        still.job = ReformationJob.create(ingredient, result, source, target, recipe.getTime(), recipe.getFlux());
        still.syncVisualIfChanged(true);
        still.setChanged();
        this.setChanged();
    }

    private boolean progressJob(ReformationStillBlockEntity still, List<CollectorBlockEntity> collectors) {
        ReformationJob job = still.job;
        if (job == null) {
            FluxCoilBlockEntity coil = still.fluxCoil();
            if (coil != null) {
                coil.setApparatusActive(false);
            }
            return false;
        }
        FluxCoilBlockEntity coil = still.fluxCoil();
        if (job.isDone()) {
            if (coil != null) {
                coil.setApparatusActive(false);
            }
            if (CollectorOutputHelper.insert(this.level, collectors, job.result, false)) {
                still.job = null;
                still.syncVisualIfChanged(true);
                still.setChanged();
                this.setChanged();
            }
            return false;
        }
        if (this.level == null || coil == null) {
            if (coil != null) {
                coil.setApparatusActive(false);
            }
            return false;
        }
        if (!coil.tryConsumeFlux(job.fluxPerTick())) {
            coil.setApparatusActive(false);
            return false;
        }
        coil.setApparatusActive(true);
        job.progress = Math.min(job.totalTicks, job.progress + 1.0);
        still.setChanged();
        this.setChanged();
        if (job.isDone()) {
            if (CollectorOutputHelper.insert(this.level, collectors, job.result, false)) {
                still.job = null;
                still.syncVisualIfChanged(true);
                still.setChanged();
                this.setChanged();
                // Stay active for this tick, so consecutive batches do not make the still and its coil flicker.
                return true;
            }
            coil.setApparatusActive(false);
            return false;
        }
        return true;
    }

    private void handOverToMaster(@Nullable ReformationStillBlockEntity master) {
        if (!this.isDrivenByMaster(master)) {
            this.setStillActive(false);
            if (this.level != null) {
                FluxCoilBlockEntity coil = this.fluxCoil();
                if (coil != null) {
                    coil.setApparatusActive(false);
                }
            }
            this.syncVisualIfChanged(false);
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
        }
    }

    private void setStillActive(boolean active) {
        this.setApparatusActive(active);
        BlockState state = this.getBlockState();
        if (this.level != null && state.hasProperty(ReformationStillBlock.ACTIVE) && state.getValue(ReformationStillBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(ReformationStillBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private void resetAllVisuals(@Nullable ApparatusNetwork scan) {
        this.setStillActive(false);
        if (this.level != null) {
            FluxCoilBlockEntity coil = this.fluxCoil();
            if (coil != null) {
                coil.setApparatusActive(false);
            }
        }
        this.syncVisualIfChanged(false);
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.REFORMATION_STILL)) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof ReformationStillBlockEntity still) {
                still.setStillActive(false);
                FluxCoilBlockEntity coil = still.fluxCoil();
                if (coil != null) {
                    coil.setApparatusActive(false);
                }
                still.syncVisualIfChanged(false);
            }
        }
        if (scan.isComplete() && !scan.hasMixedMachines()) {
            for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.CRYSTALLIZER)) {
                if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof CrystallizerBlockEntity crystallizer) {
                    crystallizer.setApparatusActive(false);
                    crystallizer.setCrystalStage(0);
                }
            }
        }
    }

    public static Component targetLabel(@Nullable SulfurAspect target) {
        return target != null
                ? Component.translatable("theurgy.apparatus.reformation.status.target", Component.translatable(target.translationKey()))
                : Component.translatable("theurgy.apparatus.reformation.status.no_target");
    }

    /**
     * Evaluates why the reformation machine cannot currently start or advance, returning empty if ready/running.
     */
    public Optional<Component> computeBlocker(ApparatusNetwork network, @Nullable BlockPos lookedAtPos) {
        if (this.level == null) {
            return Optional.empty();
        }
        List<ReformationStillBlockEntity> stills = this.validStills(network);
        List<CollectorBlockEntity> collectors = this.collectors(network);

        for (ReformationStillBlockEntity still : stills) {
            ReformationJob job = still.job;
            if (job != null && job.isDone()
                    && !CollectorOutputHelper.insert(this.level, collectors, job.result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.reformation.blocked.collector_full"));
            }
        }

        boolean anyRunningJob = false;
        for (ReformationStillBlockEntity still : stills) {
            ReformationJob job = still.job;
            if (job != null && !job.isDone()) {
                anyRunningJob = true;
                FluxCoilBlockEntity coil = still.fluxCoil();
                if (coil == null) {
                    return Optional.of(Component.translatable("theurgy.apparatus.reformation.blocked.needs_flux_coil"));
                }
                if (!coil.hasFlux(job.fluxPerTick())) {
                    return Optional.of(Component.translatable("theurgy.apparatus.reformation.blocked.needs_flux"));
                }
            }
        }

        if (this.targetAspect == null && !anyRunningJob) {
            return Optional.of(Component.translatable("theurgy.apparatus.reformation.blocked.no_target"));
        }

        ItemStack stack = ItemUtil.getStack(this.input, 0);
        if (!stack.isEmpty()) {
            if (this.targetAspect == null) {
                return Optional.of(Component.translatable("theurgy.apparatus.reformation.blocked.no_target"));
            }
            Optional<SulfurAspect> sourceOpt = PrincipleLookup.sulfurOf(stack);
            if (sourceOpt.isEmpty()) {
                return Optional.of(Component.translatable("theurgy.apparatus.reformation.blocked.unknown_item"));
            }
            SulfurAspect source = sourceOpt.get();
            if (source == this.targetAspect) {
                return Optional.of(Component.translatable("theurgy.apparatus.reformation.blocked.same_aspect",
                        Component.translatable(this.targetAspect.translationKey())));
            }
            Optional<RecipeHolder<SulfurReformationRecipe>> recipeOpt = findRecipe(this.level, source, this.targetAspect);
            if (recipeOpt.isEmpty()) {
                return Optional.of(Component.translatable("theurgy.apparatus.reformation.blocked.unknown_item"));
            }
            SulfurReformationRecipe recipe = recipeOpt.get().value();
            ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
            if (!CollectorOutputHelper.insert(this.level, collectors, result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.reformation.blocked.collector_full"));
            }
            if (!stills.isEmpty()) {
                boolean anyCoil = false;
                boolean anyFlux = false;
                int fluxPerTick = Math.max(1, recipe.getFluxPerTick());
                for (ReformationStillBlockEntity still : stills) {
                    FluxCoilBlockEntity coil = still.fluxCoil();
                    if (coil != null) {
                        anyCoil = true;
                        if (coil.hasFlux(fluxPerTick)) {
                            anyFlux = true;
                        }
                    }
                }
                if (!anyCoil) {
                    return Optional.of(Component.translatable("theurgy.apparatus.reformation.blocked.needs_flux_coil"));
                }
                if (!anyFlux) {
                    return Optional.of(Component.translatable("theurgy.apparatus.reformation.blocked.needs_flux"));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        ReformationStillBlockEntity master = this.getMasterStill();
        if (master == null) {
            master = this;
        }
        final ReformationStillBlockEntity runtimeMaster = master;
        if (runtimeMaster.level == null) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        if (runtimeMaster.targetAspect != null) {
            lines.add(targetLabel(runtimeMaster.targetAspect).copy().withStyle(ChatFormatting.AQUA));
        } else {
            lines.add(targetLabel(null).copy().withStyle(ChatFormatting.YELLOW));
        }
        runtimeMaster.computeBlocker(network, null).ifPresent(line -> {
            if (runtimeMaster.targetAspect != null) {
                lines.add(line.copy().withStyle(ChatFormatting.YELLOW));
            }
        });
        lines.add(Component.translatable("theurgy.apparatus.reformation.hint.crystallizer").withStyle(ChatFormatting.GRAY));
        int stillCount = runtimeMaster.validStills(network).size();
        int crystallizerCount = network.getPartsWithRole(ApparatusRole.CRYSTALLIZER).size();
        int activeJobs = 0;
        for (ReformationStillBlockEntity still : runtimeMaster.validStills(network)) {
            if (still.job != null) {
                activeJobs++;
            }
        }
        lines.add(Component.translatable("theurgy.apparatus.reformation.status.parts",
                stillCount, crystallizerCount, activeJobs).withStyle(ChatFormatting.GRAY));
        return lines;
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        ReformationStillBlockEntity master = this.getMasterStill();
        if (master == null) {
            master = this;
        }
        float best = -1.0F;
        for (ReformationStillBlockEntity still : master.validStills(network)) {
            ReformationJob job = still.job;
            if (job != null) {
                best = Math.max(best, job.overallProgress());
            }
        }
        return best;
    }

    @Override
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        ReformationStillBlockEntity master = this.getMasterStill();
        if (master == null) {
            master = this;
        }
        return master.computeBlocker(network, lookedAtPos);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) {
            return;
        }
        FluxCoilBlockEntity coil = this.fluxCoil();
        if (coil != null) {
            coil.setApparatusActive(false);
        }
        for (int i = 0; i < this.input.size(); i++) {
            ItemStack stack = ItemUtil.getStack(this.input, i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stack);
                this.input.set(i, ItemResource.EMPTY, 0);
            }
        }
        if (this.job != null) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.job.ingredient);
            this.job = null;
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
        if (this.targetAspect != null) {
            output.store("targetAspect", SulfurAspect.CODEC, this.targetAspect);
        } else {
            output.discard("targetAspect");
        }
        if (this.job != null) {
            output.store("job", ReformationJob.CODEC, this.job);
        } else {
            output.discard("job");
        }
        output.putFloat("syncedLiquidFill", this.computeLiquidFill());
        output.putInt("syncedLiquidColor", this.computeLiquidColor());
        output.putInt("syncedSourceAspect", this.computeSourceAspectOrdinal());
        output.putInt("syncedTargetAspect", this.computeTargetAspectOrdinal());
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("input").ifPresentOrElse(
                this.input::deserialize,
                () -> this.input.set(0, ItemResource.EMPTY, 0)
        );
        this.targetAspect = input.read("targetAspect", SulfurAspect.CODEC).orElse(null);
        this.job = input.read("job", ReformationJob.CODEC).orElse(null);
        this.syncedLiquidFill = input.getFloatOr("syncedLiquidFill", this.computeLiquidFill());
        this.syncedLiquidColor = input.getIntOr("syncedLiquidColor", this.computeLiquidColor());
        this.syncedSourceAspect = input.getIntOr("syncedSourceAspect", this.computeSourceAspectOrdinal());
        this.syncedTargetAspect = input.getIntOr("syncedTargetAspect", this.computeTargetAspectOrdinal());
    }

    /**
     * Single-slot input inventory accepting only principle sulfur items.
     */
    public class InputSlot extends MonitoredItemStackHandler {

        public InputSlot() {
            super(1);
        }

        @Override
        public boolean isValid(int slot, ItemResource resource) {
            return PrincipleLookup.sulfurOf(resource).isPresent();
        }

        @Override
        protected void onContentTypeChanged(int slot, ItemStack oldStack, ItemStack newStack) {
            ReformationStillBlockEntity.this.setChanged();
        }

        @Override
        protected void onContentsChanged(int slot, ItemStack previousContents) {
            ReformationStillBlockEntity.this.setChanged();
        }
    }
}
