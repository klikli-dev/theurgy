// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.distillationchamber;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeCapBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeStack;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeChamberBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeController;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.recipe.MercuryExtractionRecipe;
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
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Controller of the distillation apparatus.
 * <p>
 * The machine runs in three stages as a pipeline:
 * <ul>
 *     <li><b>Grinding (required)</b>: raw ingredients enter a {@link GrinderBlockEntity} and are ground to powder.</li>
 *     <li><b>Distillation</b>: one slot per valid tower (a {@link DistillationChamberBlock} on a heater). Each tower
 *     pulls ground ingredients and progresses while its heater provides heat (boosted by adjacent bellows).</li>
 *     <li><b>Separation</b>: a single slot, sped up by the number of complete 3-block centrifuge stacks
 *     ({@link StageSpeed}) and scaled by centrifuge motor motion ratio.</li>
 * </ul>
 * Finished items are inserted into collectors.
 */
public class DistillationChamberBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity, CentrifugeController {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("distillation_chamber"))
            .require(ApparatusRole.DISTILLATION_CHAMBER, 1)
            .require(ApparatusRole.HEATER, 1)
            .require(ApparatusRole.GRINDER, 1)
            .require(ApparatusRole.CENTRIFUGE_MOTOR, 1)
            .require(ApparatusRole.CENTRIFUGE_CHAMBER, 1)
            .require(ApparatusRole.CENTRIFUGE_CAP, 1)
            .require(ApparatusRole.COLLECTOR, 1)
            .adjacent(ApparatusRole.DISTILLATION_CHAMBER, Direction.DOWN, ApparatusRole.HEATER)
            .adjacent(ApparatusRole.CENTRIFUGE_MOTOR, Direction.UP, ApparatusRole.CENTRIFUGE_CHAMBER)
            .adjacent(ApparatusRole.CENTRIFUGE_CHAMBER, Direction.DOWN, ApparatusRole.CENTRIFUGE_MOTOR)
            .adjacent(ApparatusRole.CENTRIFUGE_CHAMBER, Direction.UP, ApparatusRole.CENTRIFUGE_CAP)
            .adjacent(ApparatusRole.CENTRIFUGE_CAP, Direction.DOWN, ApparatusRole.CENTRIFUGE_CHAMBER)
            .optional(ApparatusRole.BELLOWS)
            .build();

    /**
     * Share of the recipe time spent in the distillation stage. The rest is spent in centrifuge separation.
     */
    public static final double DISTILLATION_SHARE = 0.6;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<DistillationChamberBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("distillation_chamber", true);

    /**
     * The item this chamber's tower is distilling, if any. Stored per tower for parallel batches.
     */
    @Nullable
    private Job distillation;

    /**
     * The item in the centrifuge separation stage. Only held by the master.
     */
    @Nullable
    private Job separation;

    public DistillationChamberBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.DISTILLATION_CHAMBER.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.DISTILLATION_CHAMBER;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<DistillationChamberBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(DistillationChamberBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable DistillationChamberBlockEntity getMasterDistiller() {
        return this.getMaster() instanceof DistillationChamberBlockEntity chamber ? chamber : null;
    }

    public boolean hasDistillingItem() {
        return this.distillation != null;
    }

    public boolean hasSeparatingItem() {
        DistillationChamberBlockEntity master = this.getMasterDistiller();
        return master != null && master.separation != null;
    }

    /**
     * @return true if the master holds an item currently waiting to be separated by the centrifuges
     */
    public boolean hasSeparationWork() {
        DistillationChamberBlockEntity master = this.getMasterDistiller();
        return master != null && master.separation != null && !master.separation.separated;
    }

    @Override
    public boolean isApparatusOperating(ApparatusNetwork network) {
        DistillationChamberBlockEntity master = this.getMasterDistiller();
        if (master == null) {
            master = this;
        }
        if (master.level == null || !master.isRunning(network)) {
            return false;
        }
        for (DistillationChamberBlockEntity tower : master.validTowers(network)) {
            if (tower.getBlockState().hasProperty(DistillationChamberBlock.ACTIVE)
                    && tower.getBlockState().getValue(DistillationChamberBlock.ACTIVE)) {
                return true;
            }
        }
        return master.hasSeparationWork() || GrinderBlockEntity.firstWithWork(network, master.level) != null;
    }

    public static Optional<RecipeHolder<MercuryExtractionRecipe>> findRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MERCURY_EXTRACTION.get(), level).stream()
                .filter(holder -> holder.value().getIngredient().ingredient().test(stack))
                .findFirst();
    }

    public void tickServer() {
        this.serverTick();

        DistillationChamberBlockEntity master = this.getMasterDistiller();
        if (master == null || master != this) {
            this.handOverToMaster(master);
            return;
        }

        ApparatusNetwork scan = this.getLastScan();
        if (!this.isRunning(scan)) {
            this.setTowersActive(scan, false);
            this.stopCentrifuges(scan);
            return;
        }

        List<DistillationChamberBlockEntity> towers = this.validTowers(scan);
        List<CentrifugeMotorBlockEntity> centrifuges = this.validCentrifuges(scan);

        //Stage 0: Grinding (required entry stage)
        GrinderBlockEntity grinder = GrinderBlockEntity.firstWithWork(scan, this.level);
        if (grinder != null) {
            grinder.grind(MotionWork.speed(this.level, MotionWork.partsOf(this.level, scan, ApparatusRole.GRINDER, GrinderBlockEntity.class), GrinderBlockEntity::hasWork));
        }

        //Stage 1: Distillation (parallel across valid Heater + Distillation Chamber towers)
        for (DistillationChamberBlockEntity tower : towers) {
            if (tower.distillation == null) {
                this.startDistillation(tower, scan);
            }
            boolean progressed = tower.progressDistillation();
            tower.setChamberActive(progressed);
        }
        for (BlockPos pos : scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of())) {
            if (this.level.getBlockEntity(pos) instanceof DistillationChamberBlockEntity chamber && !towers.contains(chamber)) {
                chamber.setChamberActive(false);
            }
        }

        //Stage 2: Centrifuge separation (single shared pipeline slot scaled by complete centrifuge stacks & motion)
        if (this.separation == null) {
            for (DistillationChamberBlockEntity tower : towers) {
                if (tower.distillation != null && tower.distillation.distilled) {
                    this.separation = tower.distillation;
                    this.separation.progress = 0;
                    tower.distillation = null;
                    tower.setChanged();
                    this.setChanged();
                    break;
                }
            }
        }

        Job sep = this.separation;
        if (sep != null) {
            if (!sep.separated) {
                double speed = MotionWork.speed(this.level, centrifuges, centrifuge -> true);
                if (speed > 0) {
                    sep.progress += speed;
                    this.setChanged();
                }
                if (sep.progress >= sep.separationTicks) {
                    sep.separated = true;
                }
            }
            if (sep.separated && this.insertIntoCollectors(scan, sep.result, false)) {
                this.separation = null;
                this.setChanged();
            }
        }
    }

    private void handOverToMaster(@Nullable DistillationChamberBlockEntity master) {
        if (!this.isDrivenByMaster(master)) {
            this.setChamberActive(false);
        }
        if (master == null || this.level == null) {
            return;
        }
        if (this.separation != null && master.separation == null) {
            master.separation = this.separation;
            this.separation = null;
            master.setChanged();
            this.setChanged();
        }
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
        return !this.validTowers(scan).isEmpty() && !this.validCentrifuges(scan).isEmpty();
    }

    private List<DistillationChamberBlockEntity> validTowers(ApparatusNetwork scan) {
        List<DistillationChamberBlockEntity> towers = new ArrayList<>();
        if (this.level == null) {
            return towers;
        }
        List<BlockPos> positions = new ArrayList<>(scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of()));
        positions.sort(Comparator.naturalOrder());
        for (BlockPos pos : positions) {
            if (this.level.getBlockEntity(pos) instanceof DistillationChamberBlockEntity chamber
                    && scan.getPartsWithRole(ApparatusRole.HEATER).contains(pos.below())) {
                towers.add(chamber);
            }
        }
        return towers;
    }

    private List<CentrifugeMotorBlockEntity> validCentrifuges(ApparatusNetwork scan) {
        return CentrifugeStack.validMotors(this.level, scan);
    }

    private @Nullable AbstractHeaterBlockEntity heaterOf(DistillationChamberBlockEntity tower) {
        return tower.level != null && tower.level.getBlockEntity(tower.getBlockPos().below()) instanceof AbstractHeaterBlockEntity heater
                ? heater : null;
    }

    private void startDistillation(DistillationChamberBlockEntity tower, ApparatusNetwork scan) {
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.GRINDER).stream().sorted().toList()) {
            if (this.level != null && this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder && !grinder.getGround().isEmpty()) {
                Optional<Job> groundJob = this.createJob(grinder.getGround());
                if (groundJob.isPresent() && grinder.getGround().getCount() >= groundJob.get().ingredient.getCount()) {
                    tower.distillation = groundJob.get();
                    grinder.takeGround(groundJob.get().ingredient.getCount());
                    tower.setChanged();
                    this.setChanged();
                    return;
                }
            }
        }
    }

    private Optional<Job> createJob(ItemStack inputStack) {
        if (this.level == null || inputStack.isEmpty()) {
            return Optional.empty();
        }
        Optional<RecipeHolder<MercuryExtractionRecipe>> holder = findRecipe(this.level, inputStack);
        if (holder.isEmpty()) {
            return Optional.empty();
        }
        MercuryExtractionRecipe recipe = holder.get().value();
        int count = recipe.getIngredientCount();
        if (inputStack.getCount() < count) {
            return Optional.empty();
        }

        int distillationTicks = Math.max(1, (int) Math.round(recipe.getTime() * DISTILLATION_SHARE));
        int separationTicks = Math.max(1, recipe.getTime() - distillationTicks);
        ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
        return Optional.of(new Job(inputStack.copyWithCount(count), result, distillationTicks, separationTicks));
    }

    private boolean progressDistillation() {
        Job job = this.distillation;
        if (job == null || job.distilled) {
            return false;
        }
        AbstractHeaterBlockEntity heater = this.heaterOf(this);
        if (heater == null) {
            return false;
        }
        double power = heater.getBellowsPower();
        if (!heater.tryProvideHeat(1 + AbstractHeaterBlockEntity.FUEL_RATE_PER_BELLOWS * power)) {
            return false;
        }

        job.progress += StageSpeed.speedFactor(1 + power);
        if (job.progress >= job.distillationTicks) {
            job.distilled = true;
        }
        this.setChanged();
        return true;
    }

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

    private void setChamberActive(boolean active) {
        BlockState state = this.getBlockState();
        if (this.level != null && state.getValue(DistillationChamberBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(DistillationChamberBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private void setTowersActive(@Nullable ApparatusNetwork scan, boolean active) {
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of())) {
            if (this.level.getBlockEntity(pos) instanceof DistillationChamberBlockEntity chamber) {
                chamber.setChamberActive(active);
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
        DistillationChamberBlockEntity master = this.getMasterDistiller();
        if (master == null) {
            master = this;
        }
        if (this.level == null) {
            return lines;
        }

        List<DistillationChamberBlockEntity> towers = this.validTowers(network);
        List<CentrifugeMotorBlockEntity> centrifuges = this.validCentrifuges(network);
        int grinders = network.getPartsWithRole(ApparatusRole.GRINDER).size();

        int recipeTime = MercuryExtractionRecipe.DEFAULT_TIME;
        for (BlockPos pos : network.getPartsWithRole(ApparatusRole.GRINDER)) {
            if (this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder) {
                ItemStack candidate = !grinder.getGround().isEmpty() ? grinder.getGround() : ItemUtil.getStack(grinder.input, 0);
                if (!candidate.isEmpty()) {
                    recipeTime = findRecipe(this.level, candidate).map(h -> h.value().getTime()).orElse(MercuryExtractionRecipe.DEFAULT_TIME);
                    break;
                }
            }
        }

        int grindingBase = Math.max(1, (int) Math.round(recipeTime * GrinderBlockEntity.GRIND_SHARE));
        int distillationBase = Math.max(1, (int) Math.round(recipeTime * DISTILLATION_SHARE));
        int separationBase = Math.max(1, recipeTime - distillationBase);

        int grindingPerItem = StageSpeed.effectiveTicks(grindingBase, grinders);
        int distillationPerItem = towers.isEmpty() ? StageSpeed.NEVER : (int) Math.ceil(distillationBase / (double) towers.size());
        int separationPerItem = StageSpeed.effectiveTicks(separationBase, centrifuges.size());

        lines.add(Component.translatable("theurgy.apparatus.distillation.stage_grinding", grindingPerItem, grinders).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("theurgy.apparatus.distillation.stage_distillation", distillationPerItem, towers.size()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("theurgy.apparatus.distillation.stage_separation", separationPerItem, centrifuges.size()).withStyle(ChatFormatting.GRAY));

        String bottleneck = "theurgy.apparatus.distillation.stage.grinding";
        int slowest = grindingPerItem;
        if (distillationPerItem > slowest) {
            bottleneck = "theurgy.apparatus.distillation.stage.distillation";
            slowest = distillationPerItem;
        }
        if (separationPerItem > slowest) {
            bottleneck = "theurgy.apparatus.distillation.stage.separation";
        }
        lines.add(Component.translatable("theurgy.apparatus.distillation.bottleneck", Component.translatable(bottleneck)).withStyle(ChatFormatting.AQUA));

        if (!this.isRunning(network)) {
            lines.add(Component.translatable("theurgy.apparatus.distillation.blocked.not_running").withStyle(ChatFormatting.YELLOW));
            return lines;
        }
        for (DistillationChamberBlockEntity tower : towers) {
            Job job = tower.distillation;
            AbstractHeaterBlockEntity heater = this.heaterOf(tower);
            if (job != null && !job.distilled && heater != null && !heater.hasHeatSource()) {
                lines.add(Component.translatable(heater.noHeatDiagnosticKey(), heater.getBlockPos().toShortString()).withStyle(ChatFormatting.YELLOW));
            }
        }
        if (master.separation != null && !master.separation.separated
                && centrifuges.stream().allMatch(c -> c.getMotionRatio() <= 0)) {
            lines.add(Component.translatable("theurgy.apparatus.distillation.blocked.no_motion").withStyle(ChatFormatting.YELLOW));
        }
        if (master.separation != null && master.separation.separated
                && !this.insertIntoCollectors(network, master.separation.result, true)) {
            lines.add(Component.translatable("theurgy.apparatus.distillation.blocked.collector_full").withStyle(ChatFormatting.YELLOW));
        }
        return lines;
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        DistillationChamberBlockEntity master = this.getMasterDistiller();
        if (master == null) {
            master = this;
        }
        if (!master.isRunning(network)) {
            return -1.0F;
        }
        if (master.separation != null) {
            Job s = master.separation;
            double total = s.distillationTicks + s.separationTicks;
            return total > 0 ? Mth.clamp((float) ((s.distillationTicks + s.progress) / total), 0.0F, 1.0F) : 1.0F;
        }
        float best = -1.0F;
        for (DistillationChamberBlockEntity tower : master.validTowers(network)) {
            Job j = tower.distillation;
            if (j != null) {
                double total = j.distillationTicks + j.separationTicks;
                float frac = total > 0 ? Mth.clamp((float) (j.progress / total), 0.0F, 1.0F) : 0.0F;
                if (frac > best) {
                    best = frac;
                }
            }
        }
        if (best < 0.0F && master.hasCraftableWaitingInput(network)) {
            return 0.0F;
        }
        return best;
    }

    @Override
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        DistillationChamberBlockEntity master = this.getMasterDistiller();
        if (master == null) {
            master = this;
        }
        if (!master.isRunning(network) || this.level == null) {
            return Optional.empty();
        }
        BlockEntity lookedAtBe = this.level.getBlockEntity(lookedAtPos);
        List<DistillationChamberBlockEntity> towers = master.validTowers(network);
        if (lookedAtBe instanceof AbstractHeaterBlockEntity heater) {
            for (DistillationChamberBlockEntity tower : towers) {
                Job job = tower.distillation;
                if (master.heaterOf(tower) == heater && job != null && !job.distilled && !heater.hasHeatSource()) {
                    return Optional.of(Component.translatable(heater instanceof MercurialHeaterBlockEntity
                            ? "theurgy.apparatus.hud.error.heater.no_flux"
                            : "theurgy.apparatus.hud.error.heater.no_fuel"));
                }
            }
            return Optional.empty();
        }
        if (lookedAtBe instanceof CollectorBlockEntity) {
            if (master.separation != null && master.separation.separated
                    && !master.insertIntoCollectors(network, master.separation.result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.distillation.blocked.collector_full"));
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

    private boolean hasCraftableWaitingInput(ApparatusNetwork network) {
        if (this.level == null) {
            return false;
        }
        for (BlockPos pos : network.getPartsWithRole(ApparatusRole.GRINDER)) {
            if (this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder) {
                if (!grinder.getGround().isEmpty() && this.createJob(grinder.getGround()).isPresent()) {
                    return true;
                }
                ItemStack raw = ItemUtil.getStack(grinder.input, 0);
                if (!raw.isEmpty() && findRecipe(this.level, raw).isPresent()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);

        if (this.level == null) {
            return;
        }
        if (this.distillation != null) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.distillation.ingredient);
        }
        if (this.separation != null) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.separation.ingredient);
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        saveJob(output, "distillation", this.distillation);
        saveJob(output, "separation", this.separation);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.distillation = loadJob(input, "distillation");
        this.separation = loadJob(input, "separation");
    }

    private static void saveJob(ValueOutput output, String key, @Nullable Job job) {
        if (job == null) {
            output.discard(key);
            return;
        }
        ValueOutput jobOutput = output.child(key);
        jobOutput.store("ingredient", ItemStack.CODEC, job.ingredient);
        jobOutput.store("result", ItemStack.CODEC, job.result);
        jobOutput.putInt("distillationTicks", job.distillationTicks);
        jobOutput.putInt("separationTicks", job.separationTicks);
        jobOutput.putDouble("progress", job.progress);
        jobOutput.putBoolean("distilled", job.distilled);
        jobOutput.putBoolean("separated", job.separated);
    }

    private static @Nullable Job loadJob(ValueInput input, String key) {
        return input.child(key).flatMap(jobInput -> {
            Optional<ItemStack> ingredient = jobInput.read("ingredient", ItemStack.CODEC);
            Optional<ItemStack> result = jobInput.read("result", ItemStack.CODEC);
            if (ingredient.isEmpty() || result.isEmpty()) {
                return Optional.empty();
            }
            Job job = new Job(ingredient.get(), result.get(),
                    jobInput.getIntOr("distillationTicks", 1), jobInput.getIntOr("separationTicks", 1));
            job.progress = jobInput.getDoubleOr("progress", 0);
            job.distilled = jobInput.getBooleanOr("distilled", false);
            job.separated = jobInput.getBooleanOr("separated", false);
            return Optional.of(job);
        }).orElse(null);
    }

    public static class Job {
        final ItemStack ingredient;
        final ItemStack result;
        final int distillationTicks;
        final int separationTicks;
        double progress = 0;
        boolean distilled = false;
        boolean separated = false;

        Job(ItemStack ingredient, ItemStack result, int distillationTicks, int separationTicks) {
            this.ingredient = ingredient;
            this.result = result;
            this.distillationTicks = distillationTicks;
            this.separationTicks = separationTicks;
        }
    }
}
