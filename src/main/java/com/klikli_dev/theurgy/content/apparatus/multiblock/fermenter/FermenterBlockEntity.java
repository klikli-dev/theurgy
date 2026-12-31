// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter;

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
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.recipe.MatterFermentationRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventExtractWrapper;
import com.klikli_dev.theurgy.content.storage.SettableItemStorage;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import java.util.List;
import java.util.Optional;

/**
 * Controller of the fermentation multiblock apparatus.
 * <p>
 * Pipeline: organic input -> Grind (requires drive-belt motion; extra grinders speed up via {@code StageSpeed})
 * -> Ferment in water (parallel across all fermenters in the network; continues if motion is lost once started)
 * -> Collector output ({@code fermented_matter}).
 */
public class FermenterBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("fermentation"))
            .require(ApparatusRole.FERMENTER, 1)
            .require(ApparatusRole.GRINDER, 1)
            .require(ApparatusRole.TANK, 1)
            .require(ApparatusRole.COLLECTOR, 1)
            .build();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.IdleWorkingDriver<FermenterBlockEntity> animationDriver =
            new ApparatusAnimationHelper.IdleWorkingDriver<>("fermenter");

    /** Input inventory holding organic items to ferment. Only the master's slot is used by the network. */
    public final InputSlot input;
    public final PreventExtractWrapper inputInsertOnly;

    /** In-flight fermentation job held by this fermenter (persisted on every fermenter). */
    @Nullable
    private FermentationJob job;

    /** Last synced visual state so the client updates on job start/end (not every tick) and never keeps stale data. */
    private boolean syncedHasJob = false;
    private float syncedLiquidFill = 0.0F;

    public FermenterBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.FERMENTER.get(), pos, state);
        this.input = new InputSlot();
        this.inputInsertOnly = new PreventExtractWrapper(this.input);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.FERMENTER;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<FermenterBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(FermenterBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable FermenterBlockEntity getMasterFermenter() {
        return this.getMaster() instanceof FermenterBlockEntity fermenter ? fermenter : null;
    }

    public @Nullable SettableItemStorage getItemCapability() {
        FermenterBlockEntity master = this.getMasterFermenter();
        return master == null ? null : master.inputInsertOnly;
    }

    public @Nullable FermentationJob getJob() {
        return this.job;
    }

    public void setJob(@Nullable FermentationJob job) {
        this.job = job;
        this.syncVisualIfChanged(true);
    }

    public boolean hasActiveJob() {
        return this.job != null;
    }

    @Override
    public boolean isApparatusOperating(ApparatusNetwork network) {
        FermenterBlockEntity master = this.getMasterFermenter();
        if (master == null) {
            master = this;
        }
        if (master.level == null || !network.isComplete() || network.hasMixedMachines() || !master.evaluate(network).valid()) {
            return false;
        }
        for (FermenterBlockEntity fermenter : master.fermenters(network)) {
            if (fermenter.isApparatusActive()) {
                return true;
            }
        }
        return GrinderBlockEntity.firstWithWork(network, master.level) != null;
    }

    /**
     * @return visual fill level in {@code [0, 1]} for the tinted {@code liquid} bone.
     */
    public float getLiquidFill() {
        if (this.level != null && this.level.isClientSide()) {
            return this.syncedLiquidFill;
        }
        return this.computeLiquidFill();
    }

    public int getLiquidColor() {
        return FermentationConstants.LIQUID_COLOR;
    }

    private float computeLiquidFill() {
        if (this.job != null) {
            return Mth.clamp(0.45F + 0.55F * this.job.overallProgress(), 0.0F, 1.0F);
        }
        return 0.0F;
    }

    private void syncVisualIfChanged(boolean force) {
        boolean hasJob = this.job != null;
        float fill = this.computeLiquidFill();
        if (force || hasJob != this.syncedHasJob || Math.abs(fill - this.syncedLiquidFill) > 0.25F) {
            this.syncedHasJob = hasJob;
            this.syncedLiquidFill = fill;
            this.setChanged();
            this.syncClient();
        }
    }

    public static Optional<RecipeHolder<MatterFermentationRecipe>> findRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MATTER_FERMENTATION.get(), level).stream()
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
    }

    private List<FermenterBlockEntity> fermenters(ApparatusNetwork scan) {
        List<FermenterBlockEntity> list = new ArrayList<>();
        if (this.level == null) {
            return list;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.FERMENTER).stream().sorted().toList()) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof FermenterBlockEntity fermenter) {
                list.add(fermenter);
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
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof CollectorBlockEntity collector) {
                list.add(collector);
            }
        }
        return list;
    }

    public void tickServer() {
        this.serverTick();

        FermenterBlockEntity master = this.getMasterFermenter();
        if (master == null || master != this) {
            this.handOverToMaster(master);
            return;
        }

        ApparatusNetwork scan = this.getLastScan();
        if (scan == null || this.level == null || !scan.isComplete() || scan.hasMixedMachines() || !this.evaluate(scan).valid()) {
            this.resetAllVisuals(scan);
            return;
        }

        List<FermenterBlockEntity> fermenters = this.fermenters(scan);
        List<GrinderBlockEntity> grinders = MotionWork.partsOf(this.level, scan, ApparatusRole.GRINDER, GrinderBlockEntity.class);
        List<CollectorBlockEntity> collectors = this.collectors(scan);
        MotionContext context = new MotionContext(this.level, scan);

        // 1. Progress existing in-flight fermentation jobs FIRST (never requires motion once fermenting).
        for (FermenterBlockEntity fermenter : fermenters) {
            this.progressFermentation(fermenter, collectors);
        }

        // 2. Pull ground items from grinders into idle fermenters (requires enough water & full output room).
        for (FermenterBlockEntity fermenter : fermenters) {
            if (fermenter.job == null) {
                this.startFromGrinder(fermenter, grinders, context, collectors);
            }
        }

        // 3. Feed raw items from master's input slot into an idle grinder only when ready to start.
        this.feedGrindersFromInput(grinders, context, collectors);

        // 4. Advance grinding stage (requires motion; extra grinders speed up via StageSpeed).
        GrinderBlockEntity activeGrinder = GrinderBlockEntity.firstWithWork(scan, this.level);
        if (activeGrinder != null) {
            double speed = MotionWork.speed(this.level, grinders, GrinderBlockEntity::hasWork);
            if (speed > 0 && (activeGrinder.getProgress() > 0 || this.canGrinderStart(activeGrinder, context, collectors))) {
                activeGrinder.grind(speed);
            }
        }
    }

    private boolean canGrinderStart(GrinderBlockEntity grinder, MotionContext context, List<CollectorBlockEntity> collectors) {
        if (this.level == null) {
            return false;
        }
        ItemStack stack = ItemUtil.getStack(grinder.input, 0);
        if (stack.isEmpty()) {
            return false;
        }
        Optional<RecipeHolder<MatterFermentationRecipe>> recipeOpt = findRecipe(this.level, stack);
        if (recipeOpt.isEmpty()) {
            return false;
        }
        MatterFermentationRecipe recipe = recipeOpt.get().value();
        if (stack.getCount() < recipe.getIngredientCount()) {
            return false;
        }
        if (context.availableWater() < recipe.getWaterAmount()) {
            return false;
        }
        ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
        return CollectorOutputHelper.insert(this.level, collectors, result, true);
    }

    private void feedGrindersFromInput(List<GrinderBlockEntity> grinders, MotionContext context, List<CollectorBlockEntity> collectors) {
        if (this.level == null) {
            return;
        }
        ItemStack masterStack = ItemUtil.getStack(this.input, 0);
        if (masterStack.isEmpty()) {
            return;
        }
        Optional<RecipeHolder<MatterFermentationRecipe>> recipeOpt = findRecipe(this.level, masterStack);
        if (recipeOpt.isEmpty()) {
            return;
        }
        MatterFermentationRecipe recipe = recipeOpt.get().value();
        int needed = recipe.getIngredientCount();
        if (masterStack.getCount() < needed) {
            return;
        }
        if (context.availableWater() < recipe.getWaterAmount()) {
            return;
        }
        ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
        if (!CollectorOutputHelper.insert(this.level, collectors, result, true)) {
            return;
        }

        // Only push into a grinder connected to a running motion group so grinding can actually start.
        List<GrinderBlockEntity> connected = MotionWork.connected(this.level, grinders);
        for (GrinderBlockEntity grinder : connected) {
            if (!MotionGroups.isRunning(this.level, grinder.getBlockPos())) {
                continue;
            }
            ItemStack gIn = ItemUtil.getStack(grinder.input, 0);
            if (!gIn.isEmpty() || !grinder.getGround().isEmpty()) {
                continue;
            }
            ItemStack batch = masterStack.copyWithCount(needed);
            try (var tx = Transaction.openRoot()) {
                var rem = ItemUtil.insertItemReturnRemaining(grinder.input, 0, batch, false, tx);
                if (rem.isEmpty()) {
                    tx.commit();
                    int remaining = masterStack.getCount() - needed;
                    this.input.set(0, remaining > 0 ? ItemResource.of(masterStack.copyWithCount(remaining)) : ItemResource.EMPTY, remaining);
                    this.setChanged();
                    return;
                }
            }
        }
    }

    private void startFromGrinder(FermenterBlockEntity fermenter, List<GrinderBlockEntity> grinders,
                                  MotionContext context, List<CollectorBlockEntity> collectors) {
        if (this.level == null) {
            return;
        }
        for (GrinderBlockEntity grinder : grinders) {
            ItemStack ground = grinder.getGround();
            if (ground.isEmpty()) {
                continue;
            }
            Optional<RecipeHolder<MatterFermentationRecipe>> recipeOpt = findRecipe(this.level, ground);
            if (recipeOpt.isEmpty()) {
                continue;
            }
            MatterFermentationRecipe recipe = recipeOpt.get().value();
            int needed = recipe.getIngredientCount();
            if (ground.getCount() < needed) {
                continue;
            }
            if (context.availableWater() < recipe.getWaterAmount()) {
                continue;
            }
            ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
            if (!CollectorOutputHelper.insert(this.level, collectors, result, true)) {
                continue;
            }
            int drained = context.drainWater(recipe.getWaterAmount());
            if (drained < recipe.getWaterAmount()) {
                // Defensive guard: refill what was partially drained and abort.
                if (drained > 0) {
                    context.fillWater(drained);
                }
                continue;
            }
            ItemStack ingredient = ground.copyWithCount(needed);
            grinder.takeGround(needed);
            fermenter.job = FermentationJob.create(ingredient, result, FermentationConstants.fermentationTicks(recipe.getTime()));
            fermenter.setFermenterActive(true);
            fermenter.syncVisualIfChanged(true);
            return;
        }
    }

    private void progressFermentation(FermenterBlockEntity fermenter, List<CollectorBlockEntity> collectors) {
        FermentationJob active = fermenter.job;
        if (active == null) {
            fermenter.setFermenterActive(false);
            return;
        }
        if (active.stage == FermentationJob.Stage.FERMENTING) {
            active.progress++;
            fermenter.setFermenterActive(true);
            fermenter.setChanged();
            if (active.progress >= active.totalTicks) {
                active.stage = FermentationJob.Stage.DONE;
            }
        }
        if (active.stage == FermentationJob.Stage.DONE) {
            if (CollectorOutputHelper.insert(this.level, collectors, active.result, false)) {
                fermenter.job = null;
                fermenter.setFermenterActive(false);
                fermenter.syncVisualIfChanged(true);
            } else {
                fermenter.setFermenterActive(false);
                fermenter.syncVisualIfChanged(false);
            }
        }
    }

    private void handOverToMaster(@Nullable FermenterBlockEntity master) {
        if (!this.isDrivenByMaster(master)) {
            this.setFermenterActive(false);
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

    private void setFermenterActive(boolean active) {
        this.setApparatusActive(active);
        BlockState state = this.getBlockState();
        if (this.level != null && state.hasProperty(FermenterBlock.ACTIVE) && state.getValue(FermenterBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(FermenterBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Resets all fermenter visuals so no stale animations or liquid remain on any early return.
     * Does not touch grinder motionRatio: MotionGroups owns that value, and GrinderBlockEntity.setMotionRatio
     * already drops load to 0 whenever hasWork() is false (incomplete/invalid/mixed network).
     */
    private void resetAllVisuals(@Nullable ApparatusNetwork scan) {
        this.setFermenterActive(false);
        this.syncVisualIfChanged(false);
        if (scan == null || this.level == null) {
            return;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.FERMENTER)) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof FermenterBlockEntity fermenter) {
                fermenter.setFermenterActive(false);
                fermenter.syncVisualIfChanged(false);
            }
        }
    }

    private void syncClient() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Evaluates why fermentation cannot currently start or advance, returning empty if running/ready.
     */
    public Optional<Component> computeBlocker(ApparatusNetwork network, @Nullable BlockPos lookedAtPos) {
        if (this.level == null) {
            return Optional.empty();
        }
        List<FermenterBlockEntity> fermenters = this.fermenters(network);
        List<GrinderBlockEntity> grinders = MotionWork.partsOf(this.level, network, ApparatusRole.GRINDER, GrinderBlockEntity.class);
        List<CollectorBlockEntity> collectors = this.collectors(network);
        MotionContext context = new MotionContext(this.level, network);

        // 1. Check in-flight jobs first so stuck states are explained even when the input slot is empty.
        for (FermenterBlockEntity fermenter : fermenters) {
            if (fermenter.job != null && fermenter.job.stage == FermentationJob.Stage.DONE
                    && !CollectorOutputHelper.insert(this.level, collectors, fermenter.job.result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.collector_full"));
            }
        }

        // 2. Check incompatible items sitting in grinders.
        for (GrinderBlockEntity grinder : grinders) {
            ItemStack bad = grinder.getIncompatibleItem();
            if (!bad.isEmpty()) {
                return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.unknown_item"));
            }
        }

        // 3. Check ground items waiting to enter a fermenter.
        for (GrinderBlockEntity grinder : grinders) {
            ItemStack ground = grinder.getGround();
            if (!ground.isEmpty()) {
                Optional<RecipeHolder<MatterFermentationRecipe>> recipeOpt = findRecipe(this.level, ground);
                if (recipeOpt.isPresent()) {
                    MatterFermentationRecipe recipe = recipeOpt.get().value();
                    if (ground.getCount() < recipe.getIngredientCount()) {
                        return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.not_enough_input",
                                recipe.getIngredientCount(), ground.getCount()));
                    }
                    if (context.availableWater() < recipe.getWaterAmount()) {
                        return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.no_water"));
                    }
                    ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
                    if (!CollectorOutputHelper.insert(this.level, collectors, result, true)) {
                        return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.collector_full"));
                    }
                }
            }
        }

        // 4. Check motion on grinders.
        List<GrinderBlockEntity> connected = MotionWork.connected(this.level, grinders);
        boolean anyMotion = connected.stream().anyMatch(g -> MotionGroups.isRunning(this.level, g.getBlockPos()) || g.getMotionRatio() > 0);
        boolean grinderHasWork = grinders.stream().anyMatch(g -> !ItemUtil.getStack(g.input, 0).isEmpty());
        if (grinderHasWork && !anyMotion) {
            return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.no_motion"));
        }

        // 5. Check master input waiting to be fed.
        ItemStack stack = ItemUtil.getStack(this.input, 0);
        if (!stack.isEmpty()) {
            Optional<RecipeHolder<MatterFermentationRecipe>> recipeOpt = findRecipe(this.level, stack);
            if (recipeOpt.isEmpty()) {
                return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.unknown_item"));
            }
            MatterFermentationRecipe recipe = recipeOpt.get().value();
            if (stack.getCount() < recipe.getIngredientCount()) {
                return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.not_enough_input",
                        recipe.getIngredientCount(), stack.getCount()));
            }
            if (context.availableWater() < recipe.getWaterAmount()) {
                return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.no_water"));
            }
            ItemStack result = recipe.getResultItem(this.level.registryAccess()).copy();
            if (!CollectorOutputHelper.insert(this.level, collectors, result, true)) {
                return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.collector_full"));
            }
            if (!anyMotion) {
                return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.no_motion"));
            }
        }

        // 6. General readiness checks even when input is empty.
        if (context.availableWater() < FermentationConstants.DEFAULT_WATER_AMOUNT) {
            return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.no_water"));
        }
        if (!anyMotion) {
            return Optional.of(Component.translatable("theurgy.apparatus.fermentation.blocked.no_motion"));
        }

        return Optional.empty();
    }

    @Override
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        FermenterBlockEntity master = this.getMasterFermenter();
        if (master == null || this.level == null) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        master.computeBlocker(network, null).ifPresent(line ->
                lines.add(line.copy().withStyle(ChatFormatting.YELLOW)));
        int fermenterCount = master.fermenters(network).size();
        int grinderCount = network.getPartsWithRole(ApparatusRole.GRINDER).size();
        int activeJobs = 0;
        for (FermenterBlockEntity f : master.fermenters(network)) {
            if (f.job != null) {
                activeJobs++;
            }
        }
        lines.add(Component.translatable("theurgy.apparatus.fermentation.status.parts", fermenterCount, grinderCount, activeJobs)
                .withStyle(ChatFormatting.GRAY));
        return lines;
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        FermenterBlockEntity master = this.getMasterFermenter();
        if (master == null) {
            return -1.0F;
        }
        if (this.job != null) {
            return this.job.overallProgress();
        }
        for (FermenterBlockEntity f : master.fermenters(network)) {
            if (f.job != null) {
                return f.job.overallProgress();
            }
        }
        return -1.0F;
    }

    @Override
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        FermenterBlockEntity master = this.getMasterFermenter();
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
            output.store("job", FermentationJob.CODEC, this.job);
        } else {
            output.discard("job");
        }
        output.putBoolean("syncedHasJob", this.job != null);
        output.putFloat("syncedLiquidFill", this.computeLiquidFill());
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("input").ifPresentOrElse(
                this.input::deserialize,
                () -> this.input.set(0, ItemResource.EMPTY, 0)
        );
        this.job = input.read("job", FermentationJob.CODEC).orElse(null);
        this.syncedHasJob = input.getBooleanOr("syncedHasJob", this.job != null);
        this.syncedLiquidFill = input.getFloatOr("syncedLiquidFill", this.computeLiquidFill());
    }

    /**
     * Single-slot input inventory accepting only valid matter fermentation ingredients.
     */
    public class InputSlot extends MonitoredItemStackHandler {

        public InputSlot() {
            super(1);
        }

        @Override
        public boolean isValid(int slot, ItemResource resource) {
            return FermenterBlockEntity.this.level != null
                    && findRecipe(FermenterBlockEntity.this.level, resource.toStack(1)).isPresent();
        }

        @Override
        protected void onContentTypeChanged(int slot, ItemStack oldStack, ItemStack newStack) {
            FermenterBlockEntity.this.setChanged();
        }

        @Override
        protected void onContentsChanged(int slot, ItemStack previousContents) {
            FermenterBlockEntity.this.setChanged();
        }
    }
}
