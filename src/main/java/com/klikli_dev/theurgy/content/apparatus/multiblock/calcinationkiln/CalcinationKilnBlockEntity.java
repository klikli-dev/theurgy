// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln;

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
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPart;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlockEntity;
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
import com.klikli_dev.theurgy.content.recipe.SaltExtractionRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventExtractWrapper;
import com.klikli_dev.theurgy.content.storage.SettableItemStorage;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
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
 * Controller of the calcination kiln apparatus.
 * <p>
 * The machine runs in two stages as a pipeline:
 * <ul>
 *     <li><b>Calcination</b>: one slot per valid kiln tower (a kiln with a heater directly below). Each slot works on one
 *     item at a time and only progresses while the heater of its tower provides heat.</li>
 *     <li><b>Crystallization</b>: a single slot, sped up by the number of crystallizers ({@link StageSpeed}). An item
 *     enters it when it is calcined and {@link #WATER_PER_CRYSTALLIZATION} mB of water can be taken from the tanks.</li>
 * </ul>
 * Finished items are inserted into the collectors. If there is no space, the crystallization stalls, and the calcined
 * items wait in their slots (back pressure).
 * <p>
 * Only the master kiln processes. Its input slot is used by the whole machine, and the other kilns expose the master's
 * input to pipes and players.
 */
public class CalcinationKilnBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("calcination_kiln"))
            .require(ApparatusRole.CALCINATION_KILN, 1)
            .require(ApparatusRole.HEATER, 1)
            .require(ApparatusRole.CRYSTALLIZER, 1)
            .require(ApparatusRole.TANK, 1)
            .require(ApparatusRole.COLLECTOR, 1)
            .adjacent(ApparatusRole.CALCINATION_KILN, Direction.DOWN, ApparatusRole.HEATER)
            .optional(ApparatusRole.GRINDER)
            .optional(ApparatusRole.BELLOWS)
            .build();

    /**
     * Share of the recipe time spent in the calcination stage. The rest is spent in crystallization.
     */
    public static final double CALCINATION_SHARE = 0.6;
    public static final int WATER_PER_CRYSTALLIZATION = 100;

    /**
     * Calcination time of a ground item relative to an unground one: the finer powder burns 40% faster.
     */
    public static final double GROUND_CALCINATION_FACTOR = 0.6;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<CalcinationKilnBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("calcination_kiln", true);

    /**
     * The single input slot of the machine. Only the master's slot is used.
     */
    public final InputSlot input;
    /**
     * What the outside sees of the input slot: insertion only.
     */
    public final PreventExtractWrapper inputInsertOnly;

    /**
     * The item this kiln's tower is calcining, if any. Stored on each kiln, as each tower is a parallel slot.
     */
    @Nullable
    private Job calcination;

    /**
     * The item in the crystallization stage. Only held by the master.
     */
    @Nullable
    private Job crystallization;

    public CalcinationKilnBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.CALCINATION_KILN.get(), pos, state);

        this.input = new InputSlot();
        this.inputInsertOnly = new PreventExtractWrapper(this.input);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.CALCINATION_KILN;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<CalcinationKilnBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(CalcinationKilnBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /**
     * @return the master as a calcination kiln, or null if there is no master
     */
    public @Nullable CalcinationKilnBlockEntity getMasterKiln() {
        return this.getMaster() instanceof CalcinationKilnBlockEntity kiln ? kiln : null;
    }

    /**
     * @return the storage that pipes and players insert items into, or null if the machine has no master.
     */
    public @Nullable SettableItemStorage getItemCapability() {
        CalcinationKilnBlockEntity master = this.getMasterKiln();
        return master == null ? null : master.inputInsertOnly;
    }

    /**
     * Gives all items from this kiln's input slot back to the player.
     */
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

    /**
     * Finds the calcination recipe for the given ingredient. The count is not checked here, see {@link #canStart}.
     */
    /**
     * @return true if this kiln's tower holds an item in the calcination stage, including a calcined item that waits
     * for the crystallization stage
     */
    public boolean hasCalcinatingItem() {
        return this.calcination != null;
    }

    /**
     * @return true if the machine holds an item in the crystallization stage, including a finished item waiting for space
     */
    public boolean hasCrystallizingItem() {
        CalcinationKilnBlockEntity master = this.getMasterKiln();
        return master != null && master.crystallization != null;
    }

    @Override
    public boolean isApparatusOperating(ApparatusNetwork network) {
        CalcinationKilnBlockEntity master = this.getMasterKiln();
        if (master == null) {
            master = this;
        }
        if (master.level == null || !master.isRunning(network)) {
            return false;
        }
        for (CalcinationKilnBlockEntity tower : master.validTowers(network)) {
            if (tower.getBlockState().hasProperty(CalcinationKilnBlock.ACTIVE)
                    && tower.getBlockState().getValue(CalcinationKilnBlock.ACTIVE)) {
                return true;
            }
        }
        for (BlockPos pos : network.getPartsWithRole(ApparatusRole.CRYSTALLIZER)) {
            if (master.level.hasChunkAt(pos)
                    && master.level.getBlockEntity(pos) instanceof ApparatusPart part
                    && part.isApparatusActive()) {
                return true;
            }
        }
        return GrinderBlockEntity.firstWithWork(network, master.level) != null;
    }

    public static Optional<RecipeHolder<SaltExtractionRecipe>> findRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_EXTRACTION.get(), level).stream()
                .filter(holder -> holder.value().sizedIngredient().ingredient().test(stack))
                .findFirst();
    }

    public void tickServer() {
        this.serverTick();

        CalcinationKilnBlockEntity master = this.getMasterKiln();
        if (master == null || master != this) {
            this.handOverToMaster(master);
            return;
        }

        ApparatusNetwork scan = this.getLastScan();
        if (!this.isRunning(scan)) {
            this.setTowersActive(scan, false);
            this.setCrystallizersState(scan, false, 0);
            return;
        }

        List<CalcinationKilnBlockEntity> towers = this.validTowers(scan);

        //Grinding: the first grinder with work grinds, at the speed factor of all grinders times its motion ratio
        GrinderBlockEntity grinder = GrinderBlockEntity.firstWithWork(scan, this.level);
        if (grinder != null) {
            grinder.grind(MotionWork.speed(this.level, MotionWork.partsOf(this.level, scan, ApparatusRole.GRINDER, GrinderBlockEntity.class), GrinderBlockEntity::hasWork));
        }

        //Calcination: each tower takes an item (ground ones first) and progresses while its heater provides heat
        for (CalcinationKilnBlockEntity tower : towers) {
            if (tower.calcination == null) {
                this.startCalcination(tower, scan);
            }
            boolean progressed = tower.progressCalcination();
            tower.setKilnActive(progressed);
        }
        for (BlockPos pos : scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of())) {
            if (this.level.getBlockEntity(pos) instanceof CalcinationKilnBlockEntity kiln && !towers.contains(kiln)) {
                kiln.setKilnActive(false);
            }
        }

        //Crystallization: one item at a time, costs water when it enters the stage
        if (this.crystallization == null) {
            for (CalcinationKilnBlockEntity tower : towers) {
                if (tower.calcination != null && tower.calcination.calcined) {
                    if (this.drainWater(scan, WATER_PER_CRYSTALLIZATION)) {
                        this.crystallization = tower.calcination;
                        this.crystallization.progress = 0;
                        tower.calcination = null;
                        tower.setChanged();
                        this.setChanged();
                    }
                    break;
                }
            }
        }

        boolean crystallizing = false;
        Job crystal = this.crystallization;
        if (crystal != null) {
            if (!crystal.crystallized) {
                double speed = StageSpeed.speedFactor(scan.getPartsWithRole(ApparatusRole.CRYSTALLIZER).size());
                if (speed > 0) {
                    crystal.progress += speed;
                    crystallizing = true;
                    this.setChanged();
                }
                if (crystal.progress >= crystal.crystallizationTicks) {
                    crystal.crystallized = true;
                }
            }
            if (crystal.crystallized && this.insertIntoCollectors(scan, crystal.result, false)) {
                this.crystallization = null;
                this.setChanged();
            }
        }
        int crystalStage = 0;
        if (this.crystallization != null) {
            if (this.crystallization.crystallized) {
                crystalStage = CrystallizerBlockEntity.MAX_CRYSTAL_STAGES;
            } else if (this.crystallization.crystallizationTicks > 0) {
                crystalStage = Mth.clamp(
                        (int) Math.floor((this.crystallization.progress / this.crystallization.crystallizationTicks)
                                * (CrystallizerBlockEntity.MAX_CRYSTAL_STAGES + 1)),
                        0,
                        CrystallizerBlockEntity.MAX_CRYSTAL_STAGES
                );
            }
        }
        this.setCrystallizersState(scan, crystallizing, crystalStage);
    }

    /**
     * Pipes and players may insert into a non-master kiln. Its items go to the master, and anything that ended up in
     * this kiln (e.g. after the master changed) is handed over.
     */
    private void handOverToMaster(@Nullable CalcinationKilnBlockEntity master) {
        if (!this.isDrivenByMaster(master)) {
            this.setKilnActive(false);
        }
        if (master == null || this.level == null) {
            return;
        }

        if (!ItemUtil.getStack(this.input, 0).isEmpty()) {
            ItemStack stack = ItemUtil.getStack(this.input, 0);
            try (var tx = Transaction.openRoot()) {
                var remainder = ItemUtil.insertItemReturnRemaining(master.input, 0, stack, false, tx);
                this.input.set(0, ItemResource.of(remainder), remainder.getCount());
                tx.commit();
            }
        }
        if (this.crystallization != null && master.crystallization == null) {
            master.crystallization = this.crystallization;
            this.crystallization = null;
            master.setChanged();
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
     * @return the kilns that have a heater directly below them, sorted by position. Kilns without heater are no slots.
     */
    private List<CalcinationKilnBlockEntity> validTowers(ApparatusNetwork scan) {
        List<CalcinationKilnBlockEntity> towers = new ArrayList<>();
        if (this.level == null) {
            return towers;
        }
        List<BlockPos> positions = new ArrayList<>(scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of()));
        positions.sort(Comparator.naturalOrder());
        for (BlockPos pos : positions) {
            if (this.level.getBlockEntity(pos) instanceof CalcinationKilnBlockEntity kiln
                    && scan.getPartsWithRole(ApparatusRole.HEATER).contains(pos.below())) {
                towers.add(kiln);
            }
        }
        return towers;
    }

    private @Nullable AbstractHeaterBlockEntity heaterOf(CalcinationKilnBlockEntity tower) {
        return tower.level != null && tower.level.getBlockEntity(tower.getBlockPos().below()) instanceof AbstractHeaterBlockEntity heater
                ? heater : null;
    }

    /**
     * @return true if the tower needs heat now: it progresses a job, or it would start one from the waiting items
     */
    private static boolean wantsHeat(CalcinationKilnBlockEntity tower, boolean itemWaiting) {
        return tower.calcination != null ? !tower.calcination.calcined : itemWaiting;
    }

    /**
     * Takes the ingredient of a matching recipe from the input slot and starts calcining it on the given tower.
     * A cold tower takes nothing, the items wait for a heated tower. Does not start a new craft if the network lacks
     * enough water for crystallization.
     */
    private void startCalcination(CalcinationKilnBlockEntity tower, ApparatusNetwork scan) {
        //a cold tower must not claim items: it starts once its heater has heat (fuel or flux still burning counts)
        AbstractHeaterBlockEntity heater = this.heaterOf(tower);
        if (heater == null || !heater.hasHeatSource()) {
            return;
        }
        if (!this.hasWater(scan, WATER_PER_CRYSTALLIZATION)) {
            return;
        }
        //ground items come first: they calcine faster
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.GRINDER).stream().sorted().toList()) {
            if (this.level != null && this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder && !grinder.getGround().isEmpty()) {
                Optional<Job> groundJob = this.createJob(grinder.getGround(), GROUND_CALCINATION_FACTOR);
                if (groundJob.isPresent() && grinder.getGround().getCount() >= groundJob.get().ingredient.getCount()) {
                    tower.calcination = groundJob.get();
                    grinder.takeGround(groundJob.get().ingredient.getCount());
                    tower.setChanged();
                    this.setChanged();
                    return;
                }
            }
        }

        Optional<Job> job = this.createJob(ItemUtil.getStack(this.input, 0), 1);
        if (job.isEmpty()) {
            return;
        }
        Job newJob = job.get();

        try (var tx = Transaction.openRoot()) {
            int extracted = this.input.extract(0, ItemResource.of(newJob.ingredient), newJob.ingredient.getCount(), tx);
            if (extracted == newJob.ingredient.getCount()) {
                tx.commit();
                tower.calcination = newJob;
                tower.setChanged();
                this.setChanged();
            }
        }
    }

    /**
     * @return a new job for the item in the input, or empty if there is no recipe or not enough items
     */
    private Optional<Job> createJob(ItemStack inputStack, double calcinationFactor) {
        if (this.level == null || inputStack.isEmpty()) {
            return Optional.empty();
        }
        Optional<RecipeHolder<SaltExtractionRecipe>> holder = findRecipe(this.level, inputStack);
        if (holder.isEmpty()) {
            return Optional.empty();
        }
        SaltExtractionRecipe recipe = holder.get().value();
        int count = recipe.getIngredientCount();
        if (inputStack.getCount() < count) {
            return Optional.empty();
        }

        int calcinationTicks = Math.max(1, (int) Math.round(recipe.getTime() * CALCINATION_SHARE * calcinationFactor));
        int crystallizationTicks = Math.max(1, recipe.getTime() - calcinationTicks);
        ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
        return Optional.of(new Job(inputStack.copyWithCount(count), result, calcinationTicks, crystallizationTicks));
    }

    /**
     * Progresses the calcination of this tower by one tick, if it has an item to calcine and its heater provides heat.
     *
     * @return true if the tower progressed this tick
     */
    private boolean progressCalcination() {
        Job job = this.calcination;
        if (job == null || job.calcined) {
            return false;
        }
        AbstractHeaterBlockEntity heater = this.heaterOf(this);
        if (heater == null) {
            return false;
        }
        //bellows raise the heat: it burns fuel faster, and the calcination progresses faster
        double power = heater.getBellowsPower();
        if (!heater.tryProvideHeat(1 + AbstractHeaterBlockEntity.FUEL_RATE_PER_BELLOWS * power)) {
            return false;
        }

        job.progress += StageSpeed.speedFactor(1 + power);
        if (job.progress >= job.calcinationTicks) {
            job.calcined = true;
        }
        this.setChanged();
        return true;
    }

    /**
     * Takes the water from the tanks of the network. Either all of the amount is taken, or nothing.
     */
    private boolean drainWater(ApparatusNetwork scan, int amount) {
        if (this.level == null) {
            return false;
        }
        List<TankBlockEntity.Tank> tanks = new ArrayList<>();
        int available = 0;
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.TANK)) {
            if (this.level.getBlockEntity(pos) instanceof TankBlockEntity tankBlockEntity) {
                TankBlockEntity.Tank tank = tankBlockEntity.tank;
                if (isWater(tank.getFluid())) {
                    tanks.add(tank);
                    available += tank.getFluidAmount();
                }
            }
        }
        if (available < amount) {
            return false;
        }

        int remaining = amount;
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

    private static boolean isWater(FluidStack stack) {
        return !stack.isEmpty() && stack.is(Tags.Fluids.WATER);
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

    private void setKilnActive(boolean active) {
        BlockState state = this.getBlockState();
        if (this.level != null && state.getValue(CalcinationKilnBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(CalcinationKilnBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private void setTowersActive(@Nullable ApparatusNetwork scan, boolean active) {
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of())) {
            if (this.level.getBlockEntity(pos) instanceof CalcinationKilnBlockEntity kiln) {
                kiln.setKilnActive(active);
            }
        }
    }

    private void setCrystallizersState(@Nullable ApparatusNetwork scan, boolean active, int crystalStage) {
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.CRYSTALLIZER)) {
            if (this.level.getBlockEntity(pos) instanceof ApparatusPart part) {
                part.setApparatusActive(active);
            }
            if (this.level.getBlockEntity(pos) instanceof CrystallizerBlockEntity crystallizer) {
                crystallizer.setCrystalStage(crystalStage);
            }
        }
    }

    @Override
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        List<Component> lines = new ArrayList<>();
        CalcinationKilnBlockEntity master = this.getMasterKiln();
        if (master == null) {
            master = this;
        }
        if (this.level == null) {
            return lines;
        }

        List<CalcinationKilnBlockEntity> towers = this.validTowers(network);
        int crystallizers = network.getPartsWithRole(ApparatusRole.CRYSTALLIZER).size();

        //stage times, based on the item in the input, or the default recipe time
        ItemStack inputStack = ItemUtil.getStack(master.input, 0);
        int recipeTime = findRecipe(this.level, inputStack)
                .map(holder -> holder.value().getTime())
                .orElse(SaltExtractionRecipe.DEFAULT_TIME);
        int calcinationBase = Math.max(1, (int) Math.round(recipeTime * CALCINATION_SHARE));
        int crystallizationBase = Math.max(1, recipeTime - calcinationBase);

        int calcinationPerItem = towers.isEmpty() ? StageSpeed.NEVER : (int) Math.ceil(calcinationBase / (double) towers.size());
        int crystallizationPerItem = StageSpeed.effectiveTicks(crystallizationBase, crystallizers);

        int grinders = network.getPartsWithRole(ApparatusRole.GRINDER).size();
        int grindingPerItem = StageSpeed.effectiveTicks(Math.max(1, (int) Math.round(recipeTime * GrinderBlockEntity.GRIND_SHARE)), grinders);

        lines.add(Component.translatable("theurgy.apparatus.kiln.stage_calcination", calcinationPerItem, towers.size()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("theurgy.apparatus.kiln.stage_crystallization", crystallizationPerItem, crystallizers).withStyle(ChatFormatting.GRAY));
        //the slowest stage is the bottleneck, ties go to the earlier stage
        String bottleneck = "theurgy.apparatus.kiln.stage.calcination";
        int slowest = calcinationPerItem;
        if (crystallizationPerItem > slowest) {
            bottleneck = "theurgy.apparatus.kiln.stage.crystallization";
            slowest = crystallizationPerItem;
        }
        if (grinders > 0) {
            lines.add(0, Component.translatable("theurgy.apparatus.kiln.stage_grinding", grindingPerItem, grinders).withStyle(ChatFormatting.GRAY));
            if (grindingPerItem > slowest) {
                bottleneck = "theurgy.apparatus.kiln.stage.grinding";
            }
        }
        lines.add(Component.translatable("theurgy.apparatus.kiln.bottleneck", Component.translatable(bottleneck)).withStyle(ChatFormatting.AQUA));

        //runtime blockers
        if (!this.isRunning(network)) {
            lines.add(Component.translatable("theurgy.apparatus.kiln.blocked.not_running").withStyle(ChatFormatting.YELLOW));
            return lines;
        }
        boolean itemWaiting = master.hasCraftableWaitingInput(network);
        for (CalcinationKilnBlockEntity tower : towers) {
            AbstractHeaterBlockEntity heater = this.heaterOf(tower);
            if (heater != null && wantsHeat(tower, itemWaiting) && !heater.hasHeatSource()) {
                lines.add(Component.translatable(heater.noHeatDiagnosticKey(), heater.getBlockPos().toShortString()).withStyle(ChatFormatting.YELLOW));
            }
        }
        if (master.crystallization != null && master.crystallization.crystallized
                && !this.insertIntoCollectors(network, master.crystallization.result, true)) {
            lines.add(Component.translatable("theurgy.apparatus.kiln.blocked.collector_full").withStyle(ChatFormatting.YELLOW));
        }
        if (towers.stream().anyMatch(tower -> tower.calcination == null)) {
            master.notEnoughInputBlocker(network)
                    .ifPresent(msg -> lines.add(msg.copy().withStyle(ChatFormatting.YELLOW)));
        }
        boolean waitingForWater = (master.crystallization == null
                && towers.stream().anyMatch(tower -> tower.calcination != null && tower.calcination.calcined))
                || (master.crystallization == null && towers.stream().anyMatch(tower -> tower.calcination == null) && master.hasCraftableWaitingInput(network));
        if (waitingForWater && !hasWater(network, WATER_PER_CRYSTALLIZATION)) {
            lines.add(Component.translatable("theurgy.apparatus.kiln.blocked.no_water", WATER_PER_CRYSTALLIZATION).withStyle(ChatFormatting.YELLOW));
        }
        return lines;
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        CalcinationKilnBlockEntity master = this.getMasterKiln();
        if (master == null) {
            master = this;
        }
        if (!master.isRunning(network)) {
            return -1.0F;
        }
        if (master.crystallization != null) {
            Job c = master.crystallization;
            double total = c.calcinationTicks + c.crystallizationTicks;
            return total > 0 ? Mth.clamp((float) ((c.calcinationTicks + c.progress) / total), 0.0F, 1.0F) : 1.0F;
        }
        float best = -1.0F;
        for (CalcinationKilnBlockEntity tower : master.validTowers(network)) {
            Job j = tower.calcination;
            if (j != null) {
                double total = j.calcinationTicks + j.crystallizationTicks;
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
        CalcinationKilnBlockEntity master = this.getMasterKiln();
        if (master == null) {
            master = this;
        }
        if (!master.isRunning(network) || this.level == null) {
            return Optional.empty();
        }
        BlockEntity lookedAtBe = this.level.getBlockEntity(lookedAtPos);
        List<CalcinationKilnBlockEntity> towers = master.validTowers(network);
        if (lookedAtBe instanceof AbstractHeaterBlockEntity heater) {
            boolean itemWaiting = master.hasCraftableWaitingInput(network);
            for (CalcinationKilnBlockEntity tower : towers) {
                if (master.heaterOf(tower) == heater && wantsHeat(tower, itemWaiting) && !heater.hasHeatSource()) {
                    return Optional.of(Component.translatable(heater instanceof MercurialHeaterBlockEntity
                            ? "theurgy.apparatus.hud.error.heater.no_flux"
                            : "theurgy.apparatus.hud.error.heater.no_fuel"));
                }
            }
            return Optional.empty();
        }
        if (lookedAtBe instanceof CollectorBlockEntity) {
            if (master.crystallization != null && master.crystallization.crystallized
                    && !master.insertIntoCollectors(network, master.crystallization.result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.kiln.blocked.collector_full"));
            }
            return Optional.empty();
        }
        if (lookedAtBe instanceof GrinderBlockEntity) {
            if (towers.stream().anyMatch(tower -> tower.calcination == null)) {
                return master.notEnoughInputBlocker(network);
            }
            return Optional.empty();
        }
        if (lookedAtBe instanceof CalcinationKilnBlockEntity) {
            if (towers.stream().anyMatch(tower -> tower.calcination == null)) {
                return master.notEnoughInputBlocker(network);
            }
            return Optional.empty();
        }
        if (lookedAtBe instanceof TankBlockEntity || lookedAtBe instanceof CrystallizerBlockEntity) {
            boolean waitingForWater = (master.crystallization == null
                    && towers.stream().anyMatch(tower -> tower.calcination != null && tower.calcination.calcined))
                    || (master.crystallization == null && towers.stream().anyMatch(tower -> tower.calcination == null) && master.hasCraftableWaitingInput(network));
            if (waitingForWater && !master.hasWater(network, WATER_PER_CRYSTALLIZATION)) {
                return Optional.of(Component.translatable("theurgy.apparatus.kiln.blocked.no_water", WATER_PER_CRYSTALLIZATION));
            }
        }
        return Optional.empty();
    }

    private Optional<Component> notEnoughInputBlocker(ApparatusNetwork scan) {
        if (this.level == null) {
            return Optional.empty();
        }
        ItemStack directInput = ItemUtil.getStack(this.input, 0);
        if (!directInput.isEmpty()) {
            Optional<RecipeHolder<SaltExtractionRecipe>> recipeOpt = findRecipe(this.level, directInput);
            if (recipeOpt.isPresent()) {
                int needed = recipeOpt.get().value().getIngredientCount();
                if (directInput.getCount() < needed) {
                    return Optional.of(Component.translatable("theurgy.apparatus.kiln.blocked.not_enough_input",
                            needed, directInput.getCount()));
                }
            }
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.GRINDER).stream().sorted().toList()) {
            if (this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder) {
                ItemStack ground = grinder.getGround();
                if (!ground.isEmpty()) {
                    Optional<RecipeHolder<SaltExtractionRecipe>> recipeOpt = findRecipe(this.level, ground);
                    if (recipeOpt.isPresent()) {
                        int needed = recipeOpt.get().value().getIngredientCount();
                        if (ground.getCount() < needed) {
                            return Optional.of(Component.translatable("theurgy.apparatus.kiln.blocked.not_enough_input",
                                    needed, ground.getCount()));
                        }
                    }
                }
                ItemStack grinderInput = ItemUtil.getStack(grinder.input, 0);
                if (!grinderInput.isEmpty()) {
                    Optional<RecipeHolder<SaltExtractionRecipe>> recipeOpt = findRecipe(this.level, grinderInput);
                    if (recipeOpt.isPresent()) {
                        int needed = recipeOpt.get().value().getIngredientCount();
                        if (grinderInput.getCount() < needed) {
                            return Optional.of(Component.translatable("theurgy.apparatus.kiln.blocked.not_enough_input",
                                    needed, grinderInput.getCount()));
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    private boolean hasCraftableWaitingInput(ApparatusNetwork network) {
        if (this.level == null) {
            return false;
        }
        if (this.createJob(ItemUtil.getStack(this.input, 0), 1).isPresent()) {
            return true;
        }
        for (BlockPos pos : network.getPartsWithRole(ApparatusRole.GRINDER)) {
            if (this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder && !grinder.getGround().isEmpty()
                    && this.createJob(grinder.getGround(), GROUND_CALCINATION_FACTOR).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private boolean hasWater(ApparatusNetwork scan, int amount) {
        if (this.level == null) {
            return false;
        }
        int available = 0;
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.TANK)) {
            if (this.level.getBlockEntity(pos) instanceof TankBlockEntity tankBlockEntity && isWater(tankBlockEntity.tank.getFluid())) {
                available += tankBlockEntity.tank.getFluidAmount();
            }
        }
        return available >= amount;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);

        if (this.level == null) {
            return;
        }
        //drop the inputs, not the results: the items in progress go back as their ingredients
        for (int i = 0; i < this.input.size(); i++) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), ItemUtil.getStack(this.input, i));
        }
        if (this.calcination != null) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.calcination.ingredient);
        }
        if (this.crystallization != null) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.crystallization.ingredient);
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

        saveJob(output, "calcination", this.calcination);
        saveJob(output, "crystallization", this.crystallization);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);

        input.child("input").ifPresentOrElse(this.input::deserialize,
                () -> this.input.set(0, ItemResource.of(ItemStack.EMPTY), 0));
        this.calcination = loadJob(input, "calcination");
        this.crystallization = loadJob(input, "crystallization");
    }

    private static void saveJob(ValueOutput output, String key, @Nullable Job job) {
        if (job == null) {
            output.discard(key);
            return;
        }
        ValueOutput jobOutput = output.child(key);
        jobOutput.store("ingredient", ItemStack.CODEC, job.ingredient);
        jobOutput.store("result", ItemStack.CODEC, job.result);
        jobOutput.putInt("calcinationTicks", job.calcinationTicks);
        jobOutput.putInt("crystallizationTicks", job.crystallizationTicks);
        jobOutput.putDouble("progress", job.progress);
        jobOutput.putBoolean("calcined", job.calcined);
        jobOutput.putBoolean("crystallized", job.crystallized);
    }

    private static @Nullable Job loadJob(ValueInput input, String key) {
        return input.child(key).flatMap(jobInput -> {
            Optional<ItemStack> ingredient = jobInput.read("ingredient", ItemStack.CODEC);
            Optional<ItemStack> result = jobInput.read("result", ItemStack.CODEC);
            if (ingredient.isEmpty() || result.isEmpty()) {
                return Optional.empty();
            }
            Job job = new Job(ingredient.get(), result.get(),
                    jobInput.getIntOr("calcinationTicks", 1), jobInput.getIntOr("crystallizationTicks", 1));
            job.progress = jobInput.getDoubleOr("progress", 0);
            job.calcined = jobInput.getBooleanOr("calcined", false);
            job.crystallized = jobInput.getBooleanOr("crystallized", false);
            return Optional.of(job);
        }).orElse(null);
    }

    /**
     * An item in progress through the calcination or the crystallization stage.
     */
    public static class Job {
        /**
         * The items taken from the input, what gets dropped if the job is aborted.
         */
        final ItemStack ingredient;
        final ItemStack result;
        final int calcinationTicks;
        final int crystallizationTicks;
        double progress = 0;
        boolean calcined = false;
        boolean crystallized = false;

        Job(ItemStack ingredient, ItemStack result, int calcinationTicks, int crystallizationTicks) {
            this.ingredient = ingredient;
            this.result = result;
            this.calcinationTicks = calcinationTicks;
            this.crystallizationTicks = crystallizationTicks;
        }
    }

    /**
     * The input slot. Accepts calcination ingredients only.
     */
    public class InputSlot extends MonitoredItemStackHandler {

        public InputSlot() {
            super(1);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return CalcinationKilnBlockEntity.this.level != null
                    && findRecipe(CalcinationKilnBlockEntity.this.level, resource.toStack(1)).isPresent();
        }

        @Override
        protected void onContentsChanged(int slot) {
            CalcinationKilnBlockEntity.this.setChanged();
        }
    }
}
