// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation;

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
import com.klikli_dev.theurgy.content.apparatus.multiblock.MercuryTierHeating;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeController;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeStack;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorOutputHelper;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.recipe.MercuryExaltationRecipe;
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
 * Controller of the Exaltation multiblock apparatus: the aludel.
 * <p>
 * Each valid aludel tower (an aludel on a heater) runs its own exaltation batch in parallel. A batch consumes its
 * mercury input only when the required heat tier, centrifuge motion and collector space are all available. Missing
 * heat, motion or flux pauses the running batch without losing progress.
 */
public class AludelBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity, CentrifugeController {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("exaltation"))
            .require(ApparatusRole.ALUDEL, 1)
            .require(ApparatusRole.HEATER, 1)
            .require(ApparatusRole.CENTRIFUGE_MOTOR, 1)
            .require(ApparatusRole.CENTRIFUGE_CHAMBER, 1)
            .require(ApparatusRole.CENTRIFUGE_CAP, 1)
            .require(ApparatusRole.COLLECTOR, 1)
            .adjacent(ApparatusRole.ALUDEL, Direction.DOWN, ApparatusRole.HEATER)
            .adjacent(ApparatusRole.CENTRIFUGE_MOTOR, Direction.UP, ApparatusRole.CENTRIFUGE_CHAMBER)
            .adjacent(ApparatusRole.CENTRIFUGE_CHAMBER, Direction.DOWN, ApparatusRole.CENTRIFUGE_MOTOR)
            .adjacent(ApparatusRole.CENTRIFUGE_CHAMBER, Direction.UP, ApparatusRole.CENTRIFUGE_CAP)
            .adjacent(ApparatusRole.CENTRIFUGE_CAP, Direction.DOWN, ApparatusRole.CENTRIFUGE_CHAMBER)
            .optional(ApparatusRole.BELLOWS)
            .optional(ApparatusRole.FLUX_COIL)
            .build();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<AludelBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("aludel", true);

    /** Input inventory holding mercury to exalt. Only the master's slot is used by the network. */
    public final InputSlot input;
    public final PreventExtractWrapper inputInsertOnly;

    /** In-flight exaltation job held by this aludel tower (persisted on every aludel). */
    @Nullable
    private ExaltationJob job;

    /** Last synced mercury visual state on every aludel so the client never keeps stale colour/fill. */
    private float syncedMercuryFill = 0.0F;
    private int syncedMercuryColor = MercuryTier.CRUDE.color();

    public AludelBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.ALUDEL.get(), pos, state);
        this.input = new InputSlot();
        this.inputInsertOnly = new PreventExtractWrapper(this.input);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.ALUDEL;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<AludelBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(AludelBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable AludelBlockEntity getMasterAludel() {
        return this.getMaster() instanceof AludelBlockEntity aludel ? aludel : null;
    }

    public @Nullable ExaltationJob getJob() {
        return this.job;
    }

    public boolean hasActiveJob() {
        return this.job != null;
    }

    /**
     * @return visual fill level in {@code [0, 1]} for the tinted {@code mercury} bone. Zero hides it.
     */
    public float getMercuryFill() {
        if (this.level != null && this.level.isClientSide()) {
            return this.syncedMercuryFill;
        }
        return this.computeMercuryFill();
    }

    /**
     * @return RGB tint colour for the {@code mercury} bone, matching the tier of mercury being processed or waiting.
     */
    public int getMercuryColor() {
        if (this.level != null && this.level.isClientSide()) {
            return this.syncedMercuryColor;
        }
        return this.computeMercuryColor();
    }

    private float computeMercuryFill() {
        if (this.job != null) {
            return Mth.clamp(0.45F + 0.55F * this.job.overallProgress(), 0.0F, 1.0F);
        }
        return ItemUtil.getStack(this.input, 0).isEmpty() ? 0.0F : 0.45F;
    }

    private int computeMercuryColor() {
        if (this.job != null) {
            return this.job.sourceTier().color();
        }
        ItemStack waiting = ItemUtil.getStack(this.input, 0);
        if (!waiting.isEmpty()) {
            return PrincipleLookup.mercuryOf(waiting).map(MercuryTier::color).orElse(MercuryTier.CRUDE.color());
        }
        return MercuryTier.CRUDE.color();
    }

    private void syncVisualIfChanged(boolean force) {
        boolean hadMercury = this.syncedMercuryFill > 0.001F;
        float fill = this.computeMercuryFill();
        int color = this.computeMercuryColor();
        boolean hasMercury = fill > 0.001F;
        if (force || hadMercury != hasMercury || color != this.syncedMercuryColor || Math.abs(fill - this.syncedMercuryFill) > 0.1F) {
            this.syncedMercuryFill = fill;
            this.syncedMercuryColor = color;
            this.setChanged();
            this.syncClient();
        }
    }

    private void syncClient() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static Optional<RecipeHolder<MercuryExaltationRecipe>> findRecipe(Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MERCURY_EXALTATION.get(), level).stream()
                .filter(holder -> holder.value().sizedIngredient().ingredient().test(stack))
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
        this.syncVisualIfChanged(false);
    }

    private List<AludelBlockEntity> validTowers(ApparatusNetwork scan) {
        List<AludelBlockEntity> towers = new ArrayList<>();
        if (this.level == null) {
            return towers;
        }
        var heaters = scan.getPartsWithRole(ApparatusRole.HEATER);
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.ALUDEL).stream().sorted(Comparator.naturalOrder()).toList()) {
            if (this.level.hasChunkAt(pos)
                    && this.level.getBlockEntity(pos) instanceof AludelBlockEntity tower
                    && heaters.contains(pos.below())
                    && this.heaterOf(tower) != null) {
                towers.add(tower);
            }
        }
        return towers;
    }

    private List<CentrifugeMotorBlockEntity> validCentrifuges(ApparatusNetwork scan) {
        return CentrifugeStack.validMotors(this.level, scan);
    }

    private List<CollectorBlockEntity> collectors(ApparatusNetwork scan) {
        return CollectorOutputHelper.collectors(this.level, scan);
    }

    private @Nullable AbstractHeaterBlockEntity heaterOf(AludelBlockEntity tower) {
        return tower.level != null
                && tower.level.hasChunkAt(tower.getBlockPos().below())
                && tower.level.getBlockEntity(tower.getBlockPos().below()) instanceof AbstractHeaterBlockEntity heater
                ? heater : null;
    }

    @Override
    public boolean isApparatusOperating(ApparatusNetwork network) {
        AludelBlockEntity master = this.getMasterAludel();
        if (master == null) {
            master = this;
        }
        if (master.level == null || !network.isComplete() || network.hasMixedMachines() || !master.evaluate(network).valid()) {
            return false;
        }
        for (AludelBlockEntity tower : master.validTowers(network)) {
            if (tower.isApparatusActive()) {
                return true;
            }
        }
        return master.hasSeparationWork();
    }

    @Override
    public boolean hasSeparationWork() {
        AludelBlockEntity master = this.getMasterAludel();
        if (master == null) {
            master = this;
        }
        if (master.level == null) {
            return false;
        }
        ApparatusNetwork scan = master.getLastScan();
        if (scan != null) {
            for (AludelBlockEntity tower : master.validTowers(scan)) {
                if (tower.job != null && !tower.job.isDone()) {
                    return true;
                }
            }
        }
        ItemStack stack = ItemUtil.getStack(master.input, 0);
        if (stack.isEmpty()) {
            return false;
        }
        Optional<RecipeHolder<MercuryExaltationRecipe>> recipe = findRecipe(master.level, stack);
        return recipe.isPresent() && stack.getCount() >= recipe.get().value().getIngredientCount();
    }

    public void tickServer() {
        this.serverTick();

        AludelBlockEntity master = this.getMasterAludel();
        if (master == null || master != this) {
            this.handOverToMaster(master);
            return;
        }

        ApparatusNetwork scan = this.getLastScan();
        if (scan == null || this.level == null || !scan.isComplete() || scan.hasMixedMachines()) {
            this.resetAllVisuals(scan);
            return;
        }

        List<AludelBlockEntity> towers = this.validTowers(scan);
        if (!this.evaluate(scan).valid()) {
            this.setAllTowersActive(scan, false);
            for (AludelBlockEntity tower : towers) {
                tower.syncVisualIfChanged(false);
            }
            return;
        }

        List<CentrifugeMotorBlockEntity> centrifuges = this.validCentrifuges(scan);
        List<CollectorBlockEntity> collectors = this.collectors(scan);
        double motionSpeed = MotionWork.speed(this.level, centrifuges, motor -> true);

        for (AludelBlockEntity tower : towers) {
            if (tower.job == null) {
                this.tryStartJob(tower, collectors, motionSpeed);
            }
            boolean progressed = this.progressJob(tower, collectors, motionSpeed);
            tower.setAludelActive(progressed);
            tower.syncVisualIfChanged(false);
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.ALUDEL)) {
            if (this.level.hasChunkAt(pos)
                    && this.level.getBlockEntity(pos) instanceof AludelBlockEntity tower
                    && !towers.contains(tower)) {
                tower.setAludelActive(false);
                MercuryTierHeating.setFluxCoilsActive(this.level, pos, false);
            }
        }
    }

    private boolean tryStartJob(AludelBlockEntity tower, List<CollectorBlockEntity> collectors, double motionSpeed) {
        if (this.level == null || tower.job != null) {
            return false;
        }
        ItemStack stack = ItemUtil.getStack(this.input, 0);
        if (stack.isEmpty()) {
            return false;
        }
        Optional<RecipeHolder<MercuryExaltationRecipe>> recipeOpt = findRecipe(this.level, stack);
        if (recipeOpt.isEmpty()) {
            return false;
        }
        MercuryExaltationRecipe recipe = recipeOpt.get().value();
        int needed = recipe.getIngredientCount();
        if (needed <= 0 || stack.getCount() < needed) {
            return false;
        }
        AbstractHeaterBlockEntity heater = this.heaterOf(tower);
        if (heater == null
                || !MercuryTierHeating.isTierReady(this.level, tower.getBlockPos(), heater, recipe.requiredHeatTier())
                || motionSpeed <= 0.0) {
            return false;
        }
        ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
        if (!CollectorOutputHelper.insert(this.level, collectors, result, true)) {
            return false;
        }

        ItemStack ingredient = stack.copyWithCount(needed);
        int remaining = stack.getCount() - needed;
        this.input.set(0, remaining > 0 ? ItemResource.of(stack.copyWithCount(remaining)) : ItemResource.EMPTY, remaining);
        tower.job = ExaltationJob.create(ingredient, result, recipe.requiredHeatTier(), recipe.getTime());
        tower.syncVisualIfChanged(true);
        tower.setChanged();
        this.setChanged();
        return true;
    }

    private boolean progressJob(AludelBlockEntity tower, List<CollectorBlockEntity> collectors, double motionSpeed) {
        ExaltationJob job = tower.job;
        if (job == null) {
            if (this.level != null) {
                MercuryTierHeating.setFluxCoilsActive(this.level, tower.getBlockPos(), false);
            }
            return false;
        }
        if (job.isDone()) {
            if (this.level != null) {
                MercuryTierHeating.setFluxCoilsActive(this.level, tower.getBlockPos(), false);
            }
            if (CollectorOutputHelper.insert(this.level, collectors, job.result, false)) {
                tower.job = null;
                tower.syncVisualIfChanged(true);
                tower.setChanged();
                this.setChanged();
            }
            return false;
        }
        AbstractHeaterBlockEntity heater = this.heaterOf(tower);
        if (this.level == null || heater == null) {
            if (this.level != null) {
                MercuryTierHeating.setFluxCoilsActive(this.level, tower.getBlockPos(), false);
            }
            return false;
        }
        if (motionSpeed <= 0.0
                || !MercuryTierHeating.tryProvideTierHeat(this.level, tower.getBlockPos(), heater, job.requiredHeat)) {
            return false;
        }

        double heatSpeed = StageSpeed.speedFactor(1 + heater.getBellowsPower());
        job.progress = Math.min(job.totalTicks, job.progress + heatSpeed * motionSpeed);
        tower.setChanged();
        this.setChanged();
        if (job.isDone()) {
            if (CollectorOutputHelper.insert(this.level, collectors, job.result, false)) {
                tower.job = null;
                tower.syncVisualIfChanged(true);
                tower.setChanged();
                this.setChanged();
                // Stay active for this tick, so consecutive batches do not make the tower and its coil flicker.
                return true;
            }
            MercuryTierHeating.setFluxCoilsActive(this.level, tower.getBlockPos(), false);
            return false;
        }
        return true;
    }

    private void handOverToMaster(@Nullable AludelBlockEntity master) {
        if (!this.isDrivenByMaster(master)) {
            this.setAludelActive(false);
            if (this.level != null) {
                MercuryTierHeating.setFluxCoilsActive(this.level, this.getBlockPos(), false);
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
            this.setChanged();
            master.setChanged();
            this.syncVisualIfChanged(false);
            master.syncVisualIfChanged(false);
        }
    }

    private void setAludelActive(boolean active) {
        this.setApparatusActive(active);
        BlockState state = this.getBlockState();
        if (this.level != null && state.hasProperty(AludelBlock.ACTIVE) && state.getValue(AludelBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(AludelBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private void setAllTowersActive(@Nullable ApparatusNetwork scan, boolean active) {
        this.setAludelActive(active);
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.ALUDEL)) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof AludelBlockEntity tower) {
                tower.setAludelActive(active);
                MercuryTierHeating.setFluxCoilsActive(this.level, pos, false);
            }
        }
    }

    private void resetAllVisuals(@Nullable ApparatusNetwork scan) {
        this.setAludelActive(false);
        if (this.level != null) {
            MercuryTierHeating.setFluxCoilsActive(this.level, this.getBlockPos(), false);
        }
        this.syncVisualIfChanged(false);
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.ALUDEL)) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof AludelBlockEntity tower) {
                tower.setAludelActive(false);
                MercuryTierHeating.setFluxCoilsActive(this.level, pos, false);
                tower.syncVisualIfChanged(false);
            }
        }
    }

    /**
     * Evaluates why the exaltation machine cannot currently start or advance, returning empty if ready/running.
     */
    public Optional<Component> computeBlocker(ApparatusNetwork network, @Nullable BlockPos lookedAtPos) {
        if (this.level == null) {
            return Optional.empty();
        }
        if (lookedAtPos != null && this.level.hasChunkAt(lookedAtPos)
                && this.level.getBlockEntity(lookedAtPos) instanceof AbstractHeaterBlockEntity heater
                && !heater.hasHeatSource()) {
            return Optional.of(Component.translatable(heater instanceof MercurialHeaterBlockEntity
                    ? "theurgy.apparatus.hud.error.heater.no_flux"
                    : "theurgy.apparatus.hud.error.heater.no_fuel"));
        }

        List<AludelBlockEntity> towers = this.validTowers(network);
        List<CentrifugeMotorBlockEntity> centrifuges = this.validCentrifuges(network);
        List<CollectorBlockEntity> collectors = this.collectors(network);
        double motionSpeed = MotionWork.speed(this.level, centrifuges, motor -> true);

        for (AludelBlockEntity tower : towers) {
            ExaltationJob job = tower.job;
            if (job != null && job.isDone()
                    && !CollectorOutputHelper.insert(this.level, collectors, job.result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.exaltation.blocked.collector_full"));
            }
        }
        for (AludelBlockEntity tower : towers) {
            ExaltationJob job = tower.job;
            if (job != null && !job.isDone()) {
                if (motionSpeed <= 0.0) {
                    return Optional.of(Component.translatable("theurgy.apparatus.exaltation.blocked.no_motion"));
                }
                Component gate = MercuryTierHeating.blocker(this.level, tower.getBlockPos(), this.heaterOf(tower), job.requiredHeat);
                if (gate != null) {
                    return Optional.of(gate);
                }
            }
        }

        ItemStack stack = ItemUtil.getStack(this.input, 0);
        if (!stack.isEmpty()) {
            Optional<RecipeHolder<MercuryExaltationRecipe>> recipeOpt = findRecipe(this.level, stack);
            if (recipeOpt.isEmpty()) {
                return Optional.of(Component.translatable("theurgy.apparatus.exaltation.blocked.unknown_item"));
            }
            MercuryExaltationRecipe recipe = recipeOpt.get().value();
            if (stack.getCount() < recipe.getIngredientCount()) {
                return Optional.of(Component.translatable("theurgy.apparatus.exaltation.blocked.not_enough_input",
                        recipe.getIngredientCount(), stack.getCount()));
            }
            ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
            if (!CollectorOutputHelper.insert(this.level, collectors, result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.exaltation.blocked.collector_full"));
            }
            if (motionSpeed <= 0.0) {
                return Optional.of(Component.translatable("theurgy.apparatus.exaltation.blocked.no_motion"));
            }
            boolean anyTowerReady = false;
            Component towerGate = null;
            for (AludelBlockEntity tower : towers) {
                Component gate = MercuryTierHeating.blocker(this.level, tower.getBlockPos(), this.heaterOf(tower),
                        recipe.requiredHeatTier());
                if (gate == null) {
                    anyTowerReady = true;
                    break;
                }
                if (towerGate == null) {
                    towerGate = gate;
                }
            }
            if (!anyTowerReady && towerGate != null) {
                return Optional.of(towerGate);
            }
        }
        return Optional.empty();
    }

    @Override
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        List<Component> lines = new ArrayList<>();
        AludelBlockEntity master = this.getMasterAludel();
        if (master == null) {
            master = this;
        }
        if (master.level == null) {
            return lines;
        }
        master.computeBlocker(network, null).ifPresent(line ->
                lines.add(line.copy().withStyle(ChatFormatting.YELLOW)));
        int towerCount = master.validTowers(network).size();
        int centrifugeCount = master.validCentrifuges(network).size();
        int activeJobs = 0;
        for (AludelBlockEntity tower : master.validTowers(network)) {
            if (tower.job != null) {
                activeJobs++;
            }
        }
        lines.add(Component.translatable("theurgy.apparatus.exaltation.status.parts",
                towerCount, centrifugeCount, activeJobs).withStyle(ChatFormatting.GRAY));
        return lines;
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        AludelBlockEntity master = this.getMasterAludel();
        if (master == null) {
            master = this;
        }
        float best = -1.0F;
        for (AludelBlockEntity tower : master.validTowers(network)) {
            ExaltationJob job = tower.job;
            if (job != null) {
                best = Math.max(best, job.overallProgress());
            }
        }
        return best;
    }

    @Override
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        AludelBlockEntity master = this.getMasterAludel();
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
        MercuryTierHeating.setFluxCoilsActive(this.level, pos, false);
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
        if (this.job != null) {
            output.store("job", ExaltationJob.CODEC, this.job);
        } else {
            output.discard("job");
        }
        output.putFloat("syncedMercuryFill", this.computeMercuryFill());
        output.putInt("syncedMercuryColor", this.computeMercuryColor());
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("input").ifPresentOrElse(
                this.input::deserialize,
                () -> this.input.set(0, ItemResource.EMPTY, 0)
        );
        this.job = input.read("job", ExaltationJob.CODEC).orElse(null);
        this.syncedMercuryFill = input.getFloatOr("syncedMercuryFill", this.computeMercuryFill());
        this.syncedMercuryColor = input.getIntOr("syncedMercuryColor", this.computeMercuryColor());
    }

    /**
     * Single-slot input inventory accepting only mercury items that have an exaltation recipe.
     */
    public class InputSlot extends MonitoredItemStackHandler {

        public InputSlot() {
            super(1);
        }

        @Override
        public boolean isValid(int slot, ItemResource resource) {
            return AludelBlockEntity.this.level != null
                    && findRecipe(AludelBlockEntity.this.level, resource.toStack(1)).isPresent();
        }

        @Override
        protected void onContentTypeChanged(int slot, ItemStack oldStack, ItemStack newStack) {
            AludelBlockEntity.this.setChanged();
        }

        @Override
        protected void onContentsChanged(int slot, ItemStack previousContents) {
            AludelBlockEntity.this.setChanged();
        }
    }
}
