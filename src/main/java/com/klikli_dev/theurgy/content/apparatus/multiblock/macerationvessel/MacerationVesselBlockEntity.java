// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.macerationvessel;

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
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.recipe.SulfurExtractionRecipe;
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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Controller of the liquefaction apparatus.
 * <p>
 * The machine runs in three stages as a pipeline:
 * <ul>
 *     <li><b>Grinding (required)</b>: raw ingredients enter a {@link GrinderBlockEntity} and are ground to powder.</li>
 *     <li><b>Maceration</b>: one slot per valid tower (a {@link MacerationVesselBlock} on a heater). Each tower pulls a
 *     ground ingredient and drains the recipe's solvent fluid from network {@link TankBlockEntity}s, then progresses
 *     while its heater provides heat (boosted by adjacent bellows).</li>
 *     <li><b>Separation</b>: a single slot, sped up by the number of complete 3-block centrifuge stacks
 *     ({@link StageSpeed}) and scaled by centrifuge motor motion ratio.</li>
 * </ul>
 * Finished items are inserted into collectors.
 */
public class MacerationVesselBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity, CentrifugeController {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("maceration_vessel"))
            .require(ApparatusRole.MACERATION_VESSEL, 1)
            .require(ApparatusRole.HEATER, 1)
            .require(ApparatusRole.GRINDER, 1)
            .require(ApparatusRole.TANK, 1)
            .require(ApparatusRole.CENTRIFUGE_MOTOR, 1)
            .require(ApparatusRole.CENTRIFUGE_CHAMBER, 1)
            .require(ApparatusRole.CENTRIFUGE_CAP, 1)
            .require(ApparatusRole.COLLECTOR, 1)
            .adjacent(ApparatusRole.MACERATION_VESSEL, Direction.DOWN, ApparatusRole.HEATER)
            .adjacent(ApparatusRole.CENTRIFUGE_MOTOR, Direction.UP, ApparatusRole.CENTRIFUGE_CHAMBER)
            .adjacent(ApparatusRole.CENTRIFUGE_CHAMBER, Direction.DOWN, ApparatusRole.CENTRIFUGE_MOTOR)
            .adjacent(ApparatusRole.CENTRIFUGE_CHAMBER, Direction.UP, ApparatusRole.CENTRIFUGE_CAP)
            .adjacent(ApparatusRole.CENTRIFUGE_CAP, Direction.DOWN, ApparatusRole.CENTRIFUGE_CHAMBER)
            .optional(ApparatusRole.BELLOWS)
            .optional(ApparatusRole.PUMP)
            .build();

    /**
     * Share of the recipe time spent in the maceration stage. The rest is spent in centrifuge separation.
     */
    public static final double MACERATION_SHARE = 0.6;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<MacerationVesselBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("maceration_vessel", true);

    /**
     * The item this vessel's tower is macerating, if any. Stored per tower for parallel batches.
     */
    @Nullable
    private Job maceration;

    /**
     * The item in the centrifuge separation stage. Only held by the master.
     */
    @Nullable
    private Job separation;

    public MacerationVesselBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.MACERATION_VESSEL.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.MACERATION_VESSEL;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<MacerationVesselBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(MacerationVesselBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable MacerationVesselBlockEntity getMasterVessel() {
        return this.getMaster() instanceof MacerationVesselBlockEntity vessel ? vessel : null;
    }

    public boolean hasMaceratingItem() {
        return this.maceration != null;
    }

    public boolean hasSeparatingItem() {
        MacerationVesselBlockEntity master = this.getMasterVessel();
        return master != null && master.separation != null;
    }

    @Override
    public boolean hasSeparationWork() {
        MacerationVesselBlockEntity master = this.getMasterVessel();
        return master != null && master.separation != null && !master.separation.separated;
    }

    @Override
    public boolean isApparatusOperating(ApparatusNetwork network) {
        MacerationVesselBlockEntity master = this.getMasterVessel();
        if (master == null) {
            master = this;
        }
        if (master.level == null || !master.isRunning(network)) {
            return false;
        }
        for (MacerationVesselBlockEntity tower : master.validTowers(network)) {
            if (tower.getBlockState().hasProperty(MacerationVesselBlock.ACTIVE)
                    && tower.getBlockState().getValue(MacerationVesselBlock.ACTIVE)) {
                return true;
            }
        }
        return master.hasSeparationWork() || GrinderBlockEntity.firstWithWork(network, master.level) != null;
    }

    public static Optional<RecipeHolder<SulfurExtractionRecipe>> findRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level).stream()
                .filter(holder -> holder.value().getIngredient().test(stack))
                .findFirst();
    }

    public static List<RecipeHolder<SulfurExtractionRecipe>> findMatchingRecipes(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return List.of();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level).stream()
                .filter(holder -> holder.value().getIngredient().test(stack))
                .toList();
    }

    public void tickServer() {
        this.serverTick();

        MacerationVesselBlockEntity master = this.getMasterVessel();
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

        List<MacerationVesselBlockEntity> towers = this.validTowers(scan);
        List<CentrifugeMotorBlockEntity> centrifuges = this.validCentrifuges(scan);

        //Stage 0: Grinding (required entry stage)
        GrinderBlockEntity grinder = GrinderBlockEntity.firstWithWork(scan, this.level);
        if (grinder != null) {
            grinder.grind(MotionWork.speed(this.level, MotionWork.partsOf(this.level, scan, ApparatusRole.GRINDER, GrinderBlockEntity.class), GrinderBlockEntity::hasWork));
        }

        //Stage 1: Maceration (parallel across valid Heater + Maceration Vessel towers)
        for (MacerationVesselBlockEntity tower : towers) {
            if (tower.maceration == null) {
                this.startMaceration(tower, scan);
            }
            boolean progressed = tower.progressMaceration();
            tower.setVesselActive(progressed);
        }
        for (BlockPos pos : scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of())) {
            if (this.level.getBlockEntity(pos) instanceof MacerationVesselBlockEntity vessel && !towers.contains(vessel)) {
                vessel.setVesselActive(false);
            }
        }

        //Stage 2: Centrifuge separation (single shared pipeline slot scaled by complete centrifuge stacks & motion)
        if (this.separation == null) {
            for (MacerationVesselBlockEntity tower : towers) {
                if (tower.maceration != null && tower.maceration.macerated) {
                    this.separation = tower.maceration;
                    this.separation.progress = 0;
                    tower.maceration = null;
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
            if (sep.separated && this.insertIntoCollectors(scan, sep.results, false)) {
                this.separation = null;
                this.setChanged();
            }
        }
    }

    private void handOverToMaster(@Nullable MacerationVesselBlockEntity master) {
        if (!this.isDrivenByMaster(master)) {
            this.setVesselActive(false);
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

    private List<MacerationVesselBlockEntity> validTowers(ApparatusNetwork scan) {
        List<MacerationVesselBlockEntity> towers = new ArrayList<>();
        if (this.level == null) {
            return towers;
        }
        List<BlockPos> positions = new ArrayList<>(scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of()));
        positions.sort(Comparator.naturalOrder());
        for (BlockPos pos : positions) {
            if (this.level.getBlockEntity(pos) instanceof MacerationVesselBlockEntity vessel
                    && scan.getPartsWithRole(ApparatusRole.HEATER).contains(pos.below())) {
                towers.add(vessel);
            }
        }
        return towers;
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

    private @Nullable AbstractHeaterBlockEntity heaterOf(MacerationVesselBlockEntity tower) {
        return tower.level != null && tower.level.getBlockEntity(tower.getBlockPos().below()) instanceof AbstractHeaterBlockEntity heater
                ? heater : null;
    }

    private void startMaceration(MacerationVesselBlockEntity tower, ApparatusNetwork scan) {
        if (this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.GRINDER).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder && !grinder.getGround().isEmpty()) {
                ItemStack ground = grinder.getGround();
                for (RecipeHolder<SulfurExtractionRecipe> holder : findMatchingRecipes(this.level, ground)) {
                    SulfurExtractionRecipe recipe = holder.value();
                    int needed = recipe.getIngredientCount();
                    if (ground.getCount() < needed) {
                        continue;
                    }
                    if (this.drainSolvent(scan, recipe.getSolvent())) {
                        tower.maceration = this.createJob(ground, needed, recipe);
                        grinder.takeGround(needed);
                        tower.setChanged();
                        this.setChanged();
                        return;
                    }
                }
            }
        }
    }

    private Job createJob(ItemStack inputStack, int inputCount, SulfurExtractionRecipe recipe) {
        int macerationTicks = Math.max(1, (int) Math.round(recipe.getTime() * MACERATION_SHARE));
        int separationTicks = Math.max(1, recipe.getTime() - macerationTicks);
        List<ItemStack> results = recipe.getResultItems(this.level.registryAccess());
        return new Job(inputStack.copyWithCount(inputCount), results, macerationTicks, separationTicks);
    }

    private boolean progressMaceration() {
        Job job = this.maceration;
        if (job == null || job.macerated) {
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
        if (job.progress >= job.macerationTicks) {
            job.macerated = true;
        }
        this.setChanged();
        return true;
    }

    private boolean hasSolvent(ApparatusNetwork scan, SizedFluidIngredient solvent) {
        if (this.level == null) {
            return false;
        }
        int available = 0;
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.TANK).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof TankBlockEntity tankBlockEntity) {
                FluidStack fluid = tankBlockEntity.tank.getFluid();
                if (!fluid.isEmpty() && solvent.ingredient().test(fluid)) {
                    available += tankBlockEntity.tank.getFluidAmount();
                }
            }
        }
        return available >= solvent.amount();
    }

    private boolean drainSolvent(ApparatusNetwork scan, SizedFluidIngredient solvent) {
        if (this.level == null) {
            return false;
        }
        List<TankBlockEntity.Tank> tanks = new ArrayList<>();
        int available = 0;
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.TANK).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof TankBlockEntity tankBlockEntity) {
                TankBlockEntity.Tank tank = tankBlockEntity.tank;
                FluidStack fluid = tank.getFluid();
                if (!fluid.isEmpty() && solvent.ingredient().test(fluid)) {
                    tanks.add(tank);
                    available += tank.getFluidAmount();
                }
            }
        }
        int required = solvent.amount();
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

    private static Component solventDisplayName(SizedFluidIngredient solvent) {
        return solvent.ingredient().fluids().stream()
                .findFirst()
                .map(holder -> holder.value().getFluidType().getDescription())
                .orElseGet(() -> Component.translatable("theurgy.apparatus.liquefaction.solvent_fallback"));
    }

    private Optional<SizedFluidIngredient> missingWaitingSolvent(ApparatusNetwork scan) {
        if (this.level == null) {
            return Optional.empty();
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.GRINDER).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder) {
                ItemStack candidate = !grinder.getGround().isEmpty() ? grinder.getGround() : ItemUtil.getStack(grinder.input, 0);
                if (!candidate.isEmpty()) {
                    List<RecipeHolder<SulfurExtractionRecipe>> matches = findMatchingRecipes(this.level, candidate).stream()
                            .filter(h -> candidate.getCount() >= h.value().getIngredientCount())
                            .toList();
                    if (!matches.isEmpty() && matches.stream().noneMatch(h -> this.hasSolvent(scan, h.value().getSolvent()))) {
                        return Optional.of(matches.get(0).value().getSolvent());
                    }
                }
            }
        }
        return Optional.empty();
    }

    private Optional<Component> notEnoughInputBlocker(ApparatusNetwork scan) {
        if (this.level == null) {
            return Optional.empty();
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.GRINDER).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder) {
                ItemStack ground = grinder.getGround();
                if (!ground.isEmpty()) {
                    Optional<RecipeHolder<SulfurExtractionRecipe>> recipeOpt = findRecipe(this.level, ground);
                    if (recipeOpt.isPresent()) {
                        int needed = recipeOpt.get().value().getIngredientCount();
                        if (ground.getCount() < needed) {
                            return Optional.of(Component.translatable("theurgy.apparatus.liquefaction.blocked.not_enough_input",
                                    needed, ground.getCount()));
                        }
                    }
                }
                ItemStack input = ItemUtil.getStack(grinder.input, 0);
                if (!input.isEmpty()) {
                    Optional<RecipeHolder<SulfurExtractionRecipe>> recipeOpt = findRecipe(this.level, input);
                    if (recipeOpt.isPresent()) {
                        int needed = recipeOpt.get().value().getIngredientCount();
                        if (input.getCount() < needed) {
                            return Optional.of(Component.translatable("theurgy.apparatus.liquefaction.blocked.not_enough_input",
                                    needed, input.getCount()));
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    private boolean insertIntoCollectors(ApparatusNetwork scan, List<ItemStack> stacks, boolean simulate) {
        if (this.level == null) {
            return false;
        }
        try (var tx = Transaction.openRoot()) {
            BlockPos depositedPos = null;
            Set<BlockPos> collectors = scan.getPartsWithRole(ApparatusRole.COLLECTOR);
            for (ItemStack stack : stacks) {
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack remaining = stack.copy();
                // Pass 1: merge into existing matching stacks first so an empty slot isn't wasted before a partial stack.
                for (BlockPos pos : collectors) {
                    if (remaining.isEmpty()) {
                        break;
                    }
                    if (this.level.getBlockEntity(pos) instanceof CollectorBlockEntity collector) {
                        int before = remaining.getCount();
                        for (int slot = 0; slot < collector.output.size() && !remaining.isEmpty(); slot++) {
                            ItemStack existing = ItemUtil.getStack(collector.output, slot);
                            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)) {
                                remaining = ItemUtil.insertItemReturnRemaining(collector.output, slot, remaining, false, tx);
                            }
                        }
                        if (remaining.getCount() < before && depositedPos == null) {
                            depositedPos = pos;
                        }
                    }
                }
                // Pass 2: place any remainder into empty slots.
                for (BlockPos pos : collectors) {
                    if (remaining.isEmpty()) {
                        break;
                    }
                    if (this.level.getBlockEntity(pos) instanceof CollectorBlockEntity collector) {
                        int before = remaining.getCount();
                        for (int slot = 0; slot < collector.output.size() && !remaining.isEmpty(); slot++) {
                            if (ItemUtil.getStack(collector.output, slot).isEmpty()) {
                                remaining = ItemUtil.insertItemReturnRemaining(collector.output, slot, remaining, false, tx);
                            }
                        }
                        if (remaining.getCount() < before && depositedPos == null) {
                            depositedPos = pos;
                        }
                    }
                }
                if (!remaining.isEmpty()) {
                    return false;
                }
            }
            if (!simulate) {
                tx.commit();
                if (depositedPos != null) {
                    this.level.playSound(null, depositedPos, SoundRegistry.APPARATUS_COLLECTOR_DEPOSIT.get(),
                            SoundSource.BLOCKS, 0.5F, 0.95F + this.level.getRandom().nextFloat() * 0.1F);
                }
            }
            return true;
        }
    }

    private void setVesselActive(boolean active) {
        BlockState state = this.getBlockState();
        if (this.level != null && state.getValue(MacerationVesselBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(MacerationVesselBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private void setTowersActive(@Nullable ApparatusNetwork scan, boolean active) {
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of())) {
            if (this.level.getBlockEntity(pos) instanceof MacerationVesselBlockEntity vessel) {
                vessel.setVesselActive(active);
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
        MacerationVesselBlockEntity master = this.getMasterVessel();
        if (master == null) {
            master = this;
        }
        if (this.level == null) {
            return lines;
        }

        List<MacerationVesselBlockEntity> towers = this.validTowers(network);
        List<CentrifugeMotorBlockEntity> centrifuges = this.validCentrifuges(network);
        int grinders = network.getPartsWithRole(ApparatusRole.GRINDER).size();

        int recipeTime = SulfurExtractionRecipe.DEFAULT_TIME;
        for (BlockPos pos : network.getPartsWithRole(ApparatusRole.GRINDER)) {
            if (this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder) {
                ItemStack candidate = !grinder.getGround().isEmpty() ? grinder.getGround() : ItemUtil.getStack(grinder.input, 0);
                if (!candidate.isEmpty()) {
                    recipeTime = findRecipe(this.level, candidate).map(h -> h.value().getTime()).orElse(SulfurExtractionRecipe.DEFAULT_TIME);
                    break;
                }
            }
        }

        int grindingBase = Math.max(1, (int) Math.round(recipeTime * GrinderBlockEntity.GRIND_SHARE));
        int macerationBase = Math.max(1, (int) Math.round(recipeTime * MACERATION_SHARE));
        int separationBase = Math.max(1, recipeTime - macerationBase);

        int grindingPerItem = StageSpeed.effectiveTicks(grindingBase, grinders);
        int macerationPerItem = towers.isEmpty() ? StageSpeed.NEVER : (int) Math.ceil(macerationBase / (double) towers.size());
        int separationPerItem = StageSpeed.effectiveTicks(separationBase, centrifuges.size());

        lines.add(Component.translatable("theurgy.apparatus.liquefaction.stage_grinding", grindingPerItem, grinders).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("theurgy.apparatus.liquefaction.stage_maceration", macerationPerItem, towers.size()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("theurgy.apparatus.liquefaction.stage_separation", separationPerItem, centrifuges.size()).withStyle(ChatFormatting.GRAY));

        String bottleneck = "theurgy.apparatus.liquefaction.stage.grinding";
        int slowest = grindingPerItem;
        if (macerationPerItem > slowest) {
            bottleneck = "theurgy.apparatus.liquefaction.stage.maceration";
            slowest = macerationPerItem;
        }
        if (separationPerItem > slowest) {
            bottleneck = "theurgy.apparatus.liquefaction.stage.separation";
        }
        lines.add(Component.translatable("theurgy.apparatus.liquefaction.bottleneck", Component.translatable(bottleneck)).withStyle(ChatFormatting.AQUA));

        if (!this.isRunning(network)) {
            lines.add(Component.translatable("theurgy.apparatus.liquefaction.blocked.not_running").withStyle(ChatFormatting.YELLOW));
            return lines;
        }
        for (MacerationVesselBlockEntity tower : towers) {
            Job job = tower.maceration;
            AbstractHeaterBlockEntity heater = this.heaterOf(tower);
            if (job != null && !job.macerated && heater != null && !heater.hasHeatSource()) {
                lines.add(Component.translatable(heater.noHeatDiagnosticKey(), heater.getBlockPos().toShortString()).withStyle(ChatFormatting.YELLOW));
            }
        }
        if (towers.stream().anyMatch(tower -> tower.maceration == null)) {
            Optional<Component> notEnoughInput = master.notEnoughInputBlocker(network);
            if (notEnoughInput.isPresent()) {
                lines.add(notEnoughInput.get().copy().withStyle(ChatFormatting.YELLOW));
            }
            Optional<SizedFluidIngredient> missingSolvent = master.missingWaitingSolvent(network);
            if (missingSolvent.isPresent()) {
                SizedFluidIngredient solvent = missingSolvent.get();
                lines.add(Component.translatable("theurgy.apparatus.liquefaction.blocked.no_solvent",
                        solvent.amount(), solventDisplayName(solvent)).withStyle(ChatFormatting.YELLOW));
            }
        }
        if (master.separation != null && !master.separation.separated
                && centrifuges.stream().allMatch(c -> c.getMotionRatio() <= 0)) {
            lines.add(Component.translatable("theurgy.apparatus.liquefaction.blocked.no_motion").withStyle(ChatFormatting.YELLOW));
        }
        if (master.separation != null && master.separation.separated
                && !this.insertIntoCollectors(network, master.separation.results, true)) {
            lines.add(Component.translatable("theurgy.apparatus.liquefaction.blocked.collector_full").withStyle(ChatFormatting.YELLOW));
        }
        return lines;
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        MacerationVesselBlockEntity master = this.getMasterVessel();
        if (master == null) {
            master = this;
        }
        if (!master.isRunning(network)) {
            return -1.0F;
        }
        if (master.separation != null) {
            Job s = master.separation;
            double total = s.macerationTicks + s.separationTicks;
            return total > 0 ? Mth.clamp((float) ((s.macerationTicks + s.progress) / total), 0.0F, 1.0F) : 1.0F;
        }
        float best = -1.0F;
        for (MacerationVesselBlockEntity tower : master.validTowers(network)) {
            Job j = tower.maceration;
            if (j != null) {
                double total = j.macerationTicks + j.separationTicks;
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
        MacerationVesselBlockEntity master = this.getMasterVessel();
        if (master == null) {
            master = this;
        }
        if (!master.isRunning(network) || this.level == null) {
            return Optional.empty();
        }
        BlockEntity lookedAtBe = this.level.getBlockEntity(lookedAtPos);
        List<MacerationVesselBlockEntity> towers = master.validTowers(network);
        if (lookedAtBe instanceof AbstractHeaterBlockEntity heater) {
            for (MacerationVesselBlockEntity tower : towers) {
                Job job = tower.maceration;
                if (master.heaterOf(tower) == heater && job != null && !job.macerated && !heater.hasHeatSource()) {
                    return Optional.of(Component.translatable(heater instanceof MercurialHeaterBlockEntity
                            ? "theurgy.apparatus.hud.error.heater.no_flux"
                            : "theurgy.apparatus.hud.error.heater.no_fuel"));
                }
            }
            return Optional.empty();
        }
        if (lookedAtBe instanceof GrinderBlockEntity) {
            if (towers.stream().anyMatch(tower -> tower.maceration == null)) {
                return master.notEnoughInputBlocker(network);
            }
            return Optional.empty();
        }
        if (lookedAtBe instanceof TankBlockEntity || lookedAtBe instanceof MacerationVesselBlockEntity) {
            if (towers.stream().anyMatch(tower -> tower.maceration == null)) {
                Optional<Component> notEnoughInput = master.notEnoughInputBlocker(network);
                if (notEnoughInput.isPresent()) {
                    return notEnoughInput;
                }
                Optional<SizedFluidIngredient> missingSolvent = master.missingWaitingSolvent(network);
                if (missingSolvent.isPresent()) {
                    SizedFluidIngredient solvent = missingSolvent.get();
                    return Optional.of(Component.translatable("theurgy.apparatus.liquefaction.blocked.no_solvent",
                            solvent.amount(), solventDisplayName(solvent)));
                }
            }
            return Optional.empty();
        }
        if (lookedAtBe instanceof CollectorBlockEntity) {
            if (master.separation != null && master.separation.separated
                    && !master.insertIntoCollectors(network, master.separation.results, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.liquefaction.blocked.collector_full"));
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
                if (!grinder.getGround().isEmpty() && findRecipe(this.level, grinder.getGround()).isPresent()) {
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
        if (this.maceration != null) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.maceration.ingredient);
        }
        if (this.separation != null) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.separation.ingredient);
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        saveJob(output, "maceration", this.maceration);
        saveJob(output, "separation", this.separation);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.maceration = loadJob(input, "maceration");
        this.separation = loadJob(input, "separation");
    }

    private static void saveJob(ValueOutput output, String key, @Nullable Job job) {
        if (job == null) {
            output.discard(key);
            return;
        }
        ValueOutput jobOutput = output.child(key);
        jobOutput.store("ingredient", ItemStack.CODEC, job.ingredient);
        jobOutput.store("results", ItemStack.CODEC.listOf(), job.results);
        jobOutput.putInt("macerationTicks", job.macerationTicks);
        jobOutput.putInt("separationTicks", job.separationTicks);
        jobOutput.putDouble("progress", job.progress);
        jobOutput.putBoolean("macerated", job.macerated);
        jobOutput.putBoolean("separated", job.separated);
    }

    private static @Nullable Job loadJob(ValueInput input, String key) {
        return input.child(key).flatMap(jobInput -> {
            Optional<ItemStack> ingredient = jobInput.read("ingredient", ItemStack.CODEC);
            if (ingredient.isEmpty()) {
                return Optional.empty();
            }
            List<ItemStack> results = jobInput.read("results", ItemStack.CODEC.listOf())
                    .or(() -> jobInput.read("result", ItemStack.CODEC).map(List::of))
                    .orElse(List.of());
            if (results.isEmpty()) {
                return Optional.empty();
            }
            Job job = new Job(ingredient.get(), results,
                    jobInput.getIntOr("macerationTicks", 1), jobInput.getIntOr("separationTicks", 1));
            job.progress = jobInput.getDoubleOr("progress", 0);
            job.macerated = jobInput.getBooleanOr("macerated", false);
            job.separated = jobInput.getBooleanOr("separated", false);
            return Optional.of(job);
        }).orElse(null);
    }

    public static class Job {
        final ItemStack ingredient;
        final List<ItemStack> results;
        final int macerationTicks;
        final int separationTicks;
        double progress = 0;
        boolean macerated = false;
        boolean separated = false;

        Job(ItemStack ingredient, List<ItemStack> results, int macerationTicks, int separationTicks) {
            this.ingredient = ingredient;
            this.results = List.copyOf(results);
            this.macerationTicks = macerationTicks;
            this.separationTicks = separationTicks;
        }
    }
}
