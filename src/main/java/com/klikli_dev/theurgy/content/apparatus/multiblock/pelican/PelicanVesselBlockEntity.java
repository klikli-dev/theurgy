// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pelican;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.CondensationVisual;
import com.klikli_dev.theurgy.content.recipe.AccumulationRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventExtractWrapper;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Shared circulatory vessel block entity for the left half of a 2-block side-by-side Pelican assembly.
 * Holds an input solute slot and the per-Pelican circulation job state driven by the machine controller.
 */
public class PelicanVesselBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    public final InputSlot input;
    public final PreventExtractWrapper inputInsertOnly;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<PelicanVesselBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("pelican_vessel", true);

    @Nullable
    private CirculationJob circulation;

    // Synced circulation visual state (server-written, client-rendered), pushed by the master
    // accumulator on job start, circulated, hand-over, pause/resume and as a coarse resync every
    // 20 ticks; the client interpolates progress between syncs instead of receiving a packet per
    // tick. Kept separate from the authoritative {@link #circulation} job so a handed-over job can
    // drain away while the next job already flows in.
    private FluidStack visualEvaporant = FluidStack.EMPTY;
    private FluidStack visualResult = FluidStack.EMPTY;
    private double visualProgress = 0.0;
    private int visualCirculationTicks = 1;
    private double visualProgressPerTick = 0.0;
    private boolean visualHasJob = false;
    private boolean visualCirculated = false;
    // Optional colour-only visual (used by incubation conjunction without any real FluidStack).
    private int[] visualColors = new int[0];
    private int[] visualWeights = new int[0];
    // The handed-over result draining away, kept separate from the current job visual state.
    private FluidStack drainResult = FluidStack.EMPTY;
    private int drainColor = -1;
    private boolean draining = false;
    private long drainStartTick = -1L;
    private float drainLevelPx = PelicanVisual.END_LEVEL_PX;

    // Client-only interpolation state (never saved).
    private long receiptTick = -1L;
    private double floorProgress = 0.0;

    public PelicanVesselBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.PELICAN_VESSEL.get(), pos, state);
        this.input = new InputSlot();
        this.inputInsertOnly = new PreventExtractWrapper(this.input);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.PELICAN_VESSEL;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<PelicanVesselBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(PelicanVesselBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public BlockPos getSiphonPos() {
        Direction facing = this.getBlockState().getValue(PelicanVesselBlock.FACING);
        return this.getBlockPos().relative(facing.getClockWise());
    }

    public boolean isPairComplete() {
        if (this.level == null) {
            return false;
        }
        BlockPos siphonPos = this.getSiphonPos();
        if (!this.level.hasChunkAt(siphonPos)) {
            return false;
        }
        BlockState siphonState = this.level.getBlockState(siphonPos);
        return siphonState.getBlock() instanceof PelicanSiphonBlock
                && siphonState.getValue(PelicanSiphonBlock.FACING) == this.getBlockState().getValue(PelicanVesselBlock.FACING)
                && this.level.getBlockEntity(siphonPos) instanceof PelicanSiphonBlockEntity;
    }

    public void setAssemblyActive(boolean active) {
        if (this.level == null) {
            return;
        }
        BlockState selfState = this.getBlockState();
        if (selfState.hasProperty(PelicanVesselBlock.ACTIVE) && selfState.getValue(PelicanVesselBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), selfState.setValue(PelicanVesselBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
        BlockPos siphonPos = this.getSiphonPos();
        if (this.level.hasChunkAt(siphonPos)) {
            BlockState siphonState = this.level.getBlockState(siphonPos);
            if (siphonState.getBlock() instanceof PelicanSiphonBlock
                    && siphonState.getValue(PelicanSiphonBlock.FACING) == selfState.getValue(PelicanVesselBlock.FACING)
                    && siphonState.getValue(PelicanSiphonBlock.ACTIVE) != active) {
                this.level.setBlock(siphonPos, siphonState.setValue(PelicanSiphonBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
            }
        }
    }

    public boolean isValidSolute(ItemStack stack) {
        return this.level != null && !stack.isEmpty() && findSoluteRecipe(this.level, stack).isPresent();
    }

    public static Optional<RecipeHolder<AccumulationRecipe>> findSoluteRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.ACCUMULATION.get(), level).stream()
                .filter(holder -> holder.value().hasSolute() && holder.value().solute().test(stack))
                .findFirst();
    }

    public @Nullable Component describeRejection(ItemStack stack) {
        if (this.level == null || stack.isEmpty() || this.isValidSolute(stack)) {
            return null;
        }
        return Component.translatable("theurgy.apparatus.pelican.rejected.no_recipe",
                stack.getHoverName()).withStyle(ChatFormatting.RED);
    }

    public ItemStack getInputSolute() {
        return ItemUtil.getStack(this.input, 0);
    }

    public void takeInputSolute(int count) {
        ItemStack stack = this.getInputSolute();
        ItemStack remaining = stack.copyWithCount(Math.max(0, stack.getCount() - count));
        this.input.set(0, ItemResource.of(remaining), remaining.getCount());
        this.setChanged();
    }

    public boolean isEmpty() {
        return this.getInputSolute().isEmpty();
    }

    public void giveContentsTo(Player player) {
        ItemStack stack = this.getInputSolute();
        if (stack.isEmpty()) {
            return;
        }
        player.getInventory().placeItemBackInInventory(stack.copy());
        this.input.set(0, ItemResource.of(ItemStack.EMPTY), 0);
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public boolean hasCirculationJob() {
        return this.circulation != null;
    }

    public @Nullable CirculationJob getCirculationJob() {
        return this.circulation;
    }

    public void setCirculationJob(@Nullable CirculationJob job) {
        this.circulation = job;
        this.setChanged();
    }

    public FluidStack getVisualEvaporant() {
        return this.visualEvaporant;
    }

    public FluidStack getVisualResult() {
        return this.visualResult;
    }

    public boolean hasVisualJob() {
        return this.visualHasJob;
    }

    public boolean isVisualCirculating() {
        return this.visualHasJob && !this.visualCirculated;
    }

    public boolean isVisualCirculated() {
        return this.visualHasJob && this.visualCirculated;
    }

    public double getVisualProgress() {
        return this.visualProgress;
    }

    public int getVisualCirculationTicks() {
        return this.visualCirculationTicks;
    }

    public boolean hasColorVisual() {
        return this.visualHasJob && this.visualColors.length > 0;
    }

    public int[] getVisualColors() {
        return this.visualColors;
    }

    public int[] getVisualWeights() {
        return this.visualWeights;
    }

    public double getVisualProgressPerTick() {
        return this.visualProgressPerTick;
    }

    public FluidStack getDrainResult() {
        return this.drainResult;
    }

    public boolean hasColorDrain() {
        return this.draining && this.drainColor >= 0;
    }

    public int getDrainColor() {
        return this.drainColor;
    }

    public boolean isDraining() {
        return this.draining;
    }

    public float getDrainLevelPx() {
        return this.drainLevelPx;
    }

    public long getDrainStartTickForTicker() {
        return this.drainStartTick;
    }

    /**
     * Server-side: pushes a circulation snapshot, sending it to clients when it changed.
     * Draining state is tracked separately so a new job starting during a drain shows immediately.
     */
    public void applyCirculationSnapshot(FluidStack evaporant, FluidStack result, double progress, int circulationTicks,
                                         double progressPerTick, boolean circulating, boolean circulated) {
        int safeTicks = Math.max(1, circulationTicks);
        if (this.visualHasJob && this.evaporantEquals(evaporant) && this.visualResult.equals(result)
                && this.visualProgress == progress && this.visualCirculationTicks == safeTicks
                && this.visualProgressPerTick == progressPerTick && this.isVisualCirculating() == circulating
                && this.visualCirculated == circulated) {
            return;
        }
        this.visualEvaporant = evaporant.copy();
        this.visualResult = result.copy();
        this.visualColors = new int[0];
        this.visualWeights = new int[0];
        this.visualProgress = progress;
        this.visualCirculationTicks = safeTicks;
        this.visualProgressPerTick = progressPerTick;
        this.visualHasJob = circulating || circulated;
        this.visualCirculated = circulated;
        this.setChanged();
        this.sendUpdate();
    }

    /**
     * Server-side: pushes a colour-only circulation visual snapshot (no real {@link FluidStack} involved).
     * Used by incubation conjunction to show the batch's aspect colours drifting and settling in the pelican.
     */
    public void applyColorVisualSnapshot(int[] colors, int[] weights, double progress, int circulationTicks,
                                         double progressPerTick, boolean circulating, boolean circulated) {
        int safeTicks = Math.max(1, circulationTicks);
        if (this.visualHasJob && this.visualResult.isEmpty()
                && Arrays.equals(this.visualColors, colors)
                && Arrays.equals(this.visualWeights, weights)
                && this.visualProgress == progress && this.visualCirculationTicks == safeTicks
                && this.visualProgressPerTick == progressPerTick && this.isVisualCirculating() == circulating
                && this.visualCirculated == circulated) {
            return;
        }
        this.visualEvaporant = FluidStack.EMPTY;
        this.visualResult = FluidStack.EMPTY;
        this.visualColors = colors.clone();
        this.visualWeights = weights.clone();
        this.visualProgress = progress;
        this.visualCirculationTicks = safeTicks;
        this.visualProgressPerTick = progressPerTick;
        this.visualHasJob = circulating || circulated;
        this.visualCirculated = circulated;
        this.setChanged();
        this.sendUpdate();
    }

    private boolean evaporantEquals(FluidStack other) {
        return this.visualEvaporant.equals(other);
    }

    /**
     * Server-side: the job was handed over to separation. Stores the draining result separately
     * from the current job visual state and clears the job visual state.
     */
    public void setDraining(FluidStack result, float levelPx, long drainStartTick) {
        this.drainResult = result.copy();
        this.drainColor = -1;
        this.draining = !this.drainResult.isEmpty();
        this.drainStartTick = this.draining ? drainStartTick : -1L;
        this.drainLevelPx = levelPx;
        this.clearVisualJobFields();
        this.setChanged();
        this.sendUpdate();
    }

    /**
     * Server-side: a colour-only conjunction job was handed over to the incubation tower. Keeps the
     * final mix colour and level while draining over {@link PelicanVisual#DRAIN_TICKS} ticks, and
     * clears the active job visual state so the next batch starts cleanly from 0.
     */
    public void setColorDraining(int finalColor, float levelPx, long drainStartTick) {
        this.drainResult = FluidStack.EMPTY;
        this.drainColor = finalColor & 0x00FFFFFF;
        this.draining = true;
        this.drainStartTick = drainStartTick;
        this.drainLevelPx = levelPx;
        this.clearVisualJobFields();
        this.setChanged();
        this.sendUpdate();
    }

    /** Server-side: clears the current job visual state, leaving an active drain intact. */
    public void clearCirculation() {
        if (!this.visualHasJob) {
            return;
        }
        this.clearVisualJobFields();
        this.setChanged();
        this.sendUpdate();
    }

    /** Server-side: clears both the current job visual state and any active drain. */
    public void clearAll() {
        if (!this.visualHasJob && !this.draining) {
            return;
        }
        this.clearVisualJobFields();
        this.drainResult = FluidStack.EMPTY;
        this.drainColor = -1;
        this.draining = false;
        this.drainStartTick = -1L;
        this.setChanged();
        this.sendUpdate();
    }

    /**
     * Server-side: stops client-side interpolation without clearing the visual state. Also stores
     * the authoritative job's current progress, so a client joining later does not see the stale
     * last-synced value (which can lag by up to a coarse resync interval). The next snapshot after
     * resuming is sent at once (the master drops its sync signature/tick on freeze), so the stored
     * progress is only a holding position.
     */
    public void freeze() {
        boolean changed = false;
        if (this.circulation != null) {
            double current = CondensationVisual.clampProgress(this.circulation.progress, this.circulation.circulationTicks);
            if (this.visualProgress != current) {
                this.visualProgress = current;
                changed = true;
            }
        }
        if (this.visualProgressPerTick != 0.0) {
            this.visualProgressPerTick = 0.0;
            changed = true;
        }
        if (changed) {
            this.setChanged();
            this.sendUpdate();
        }
    }

    /** Server-side ticker: a drain that has faded out is cleared, leaving any current job alone. */
    public void clearDrainAfterExpiry() {
        if (!this.draining) {
            return;
        }
        this.draining = false;
        this.drainStartTick = -1L;
        this.drainResult = FluidStack.EMPTY;
        this.drainColor = -1;
        this.setChanged();
        this.sendUpdate();
    }

    private void clearVisualJobFields() {
        this.visualEvaporant = FluidStack.EMPTY;
        this.visualResult = FluidStack.EMPTY;
        this.visualColors = new int[0];
        this.visualWeights = new int[0];
        this.visualProgress = 0.0;
        this.visualCirculationTicks = 1;
        this.visualProgressPerTick = 0.0;
        this.visualHasJob = false;
        this.visualCirculated = false;
    }

    private void sendUpdate() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Progress for rendering: interpolated forward from the last sync with partial tick, bounded so
     * a missed sync cannot run far ahead, monotonic across small backward coarse corrections, and
     * frozen when paused.
     */
    public double interpolatedProgress(float partialTick) {
        if (this.level == null || this.receiptTick < 0) {
            return CondensationVisual.clampProgress(Math.max(this.visualProgress, this.floorProgress), this.visualCirculationTicks);
        }
        double elapsedTicks = Math.max(0.0, (this.level.getGameTime() - this.receiptTick) + Math.max(0.0, partialTick));
        double raw = CondensationVisual.interpolatedProgress(this.visualProgress, this.visualProgressPerTick, elapsedTicks);
        return CondensationVisual.clampProgress(Math.max(raw, this.floorProgress), this.visualCirculationTicks);
    }

    /** Drain fade during hand-over, {@code 1} at the hand-over down to {@code 0} after {@link PelicanVisual#DRAIN_TICKS}. */
    public float drainAlpha(float partialTick) {
        if (!this.draining || this.level == null) {
            return 1.0F;
        }
        double elapsed = Math.max(0.0, (this.level.getGameTime() - this.drainStartTick) + Math.max(0.0, partialTick));
        return PelicanVisual.drainAlpha(elapsed);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) {
            return;
        }
        ItemStack inputStack = this.getInputSolute();
        if (!inputStack.isEmpty()) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), inputStack);
        }
        if (this.circulation != null && !this.circulation.solute.isEmpty()) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.circulation.solute);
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
        saveJob(output, "circulation", this.circulation);
        if (!this.visualEvaporant.isEmpty()) {
            output.store("visualEvaporant", FluidStack.CODEC, this.visualEvaporant);
        }
        if (!this.visualResult.isEmpty()) {
            output.store("visualResult", FluidStack.CODEC, this.visualResult);
        }
        if (!this.drainResult.isEmpty()) {
            output.store("drainResult", FluidStack.CODEC, this.drainResult);
        }
        if (this.drainColor >= 0) {
            output.putInt("drainColor", this.drainColor);
        }
        if (this.visualColors.length > 0) {
            output.store("visualColors", Codec.INT.listOf(), toIntList(this.visualColors));
            output.store("visualWeights", Codec.INT.listOf(), toIntList(this.visualWeights));
        }
        output.putDouble("visualProgress", this.visualProgress);
        output.putInt("visualCirculationTicks", this.visualCirculationTicks);
        output.putDouble("visualProgressPerTick", this.visualProgressPerTick);
        output.putBoolean("visualHasJob", this.visualHasJob);
        output.putBoolean("visualCirculated", this.visualCirculated);
        output.putBoolean("draining", this.draining);
        output.putLong("drainStartTick", this.drainStartTick);
        output.putDouble("drainLevelPx", this.drainLevelPx);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("input").ifPresentOrElse(this.input::deserialize,
                () -> this.input.set(0, ItemResource.of(ItemStack.EMPTY), 0));
        this.circulation = loadJob(input, "circulation");

        boolean isClient = this.level != null && this.level.isClientSide();
        FluidStack prevEvaporant = this.visualEvaporant;
        FluidStack prevResult = this.visualResult;
        int prevCirculationTicks = this.visualCirculationTicks;
        boolean prevHasJob = this.visualHasJob;
        int[] prevColors = this.visualColors;
        int[] prevWeights = this.visualWeights;
        double prevVisualProgress = this.visualProgress;
        long prevReceiptTick = this.receiptTick;
        double prevDisplayed = isClient ? this.interpolatedProgress(0.0F) : 0.0;

        this.visualEvaporant = input.read("visualEvaporant", FluidStack.CODEC).orElse(FluidStack.EMPTY);
        this.visualResult = input.read("visualResult", FluidStack.CODEC).orElse(FluidStack.EMPTY);
        this.drainResult = input.read("drainResult", FluidStack.CODEC).orElse(FluidStack.EMPTY);
        this.drainColor = input.getIntOr("drainColor", -1);
        this.visualColors = toIntArray(input.read("visualColors", Codec.INT.listOf()).orElse(List.of()));
        this.visualWeights = toIntArray(input.read("visualWeights", Codec.INT.listOf()).orElse(List.of()));
        this.visualProgress = input.getDoubleOr("visualProgress", 0.0);
        this.visualCirculationTicks = Math.max(1, input.getIntOr("visualCirculationTicks", 1));
        this.visualProgressPerTick = input.getDoubleOr("visualProgressPerTick", 0.0);
        this.visualHasJob = input.getBooleanOr("visualHasJob", false);
        this.visualCirculated = input.getBooleanOr("visualCirculated", false);
        this.draining = input.getBooleanOr("draining", false);
        this.drainStartTick = input.getLongOr("drainStartTick", -1L);
        this.drainLevelPx = (float) input.getDoubleOr("drainLevelPx", PelicanVisual.END_LEVEL_PX);
        if (isClient) {
            boolean sameJob = prevHasJob && this.visualHasJob
                    && sameFluid(prevEvaporant, this.visualEvaporant)
                    && sameFluid(prevResult, this.visualResult)
                    && Arrays.equals(prevColors, this.visualColors)
                    && Arrays.equals(prevWeights, this.visualWeights)
                    && prevCirculationTicks == this.visualCirculationTicks
                    && this.visualProgress >= prevVisualProgress;
            // Keep the already-interpolated position across a coarse resync that lands slightly
            // behind it, so the level never visibly jumps backwards.
            this.floorProgress = sameJob && prevReceiptTick >= 0 && prevDisplayed > this.visualProgress
                    && (prevDisplayed - this.visualProgress) <= CondensationVisual.MAX_INTERPOLATION_TICKS
                    ? prevDisplayed : 0.0;
            this.receiptTick = this.level.getGameTime();
        }
    }

    private static boolean sameFluid(FluidStack a, FluidStack b) {
        return a.isEmpty() ? b.isEmpty() : (!b.isEmpty() && a.is(b.getFluid()));
    }

    private static List<Integer> toIntList(int[] values) {
        List<Integer> list = new ArrayList<>(values.length);
        for (int v : values) {
            list.add(v);
        }
        return list;
    }

    private static int[] toIntArray(List<Integer> list) {
        int[] arr = new int[list.size()];
        for (int i = 0; i < list.size(); i++) {
            arr[i] = list.get(i);
        }
        return arr;
    }

    private static void saveJob(ValueOutput output, String key, @Nullable CirculationJob job) {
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
        jobOutput.putDouble("progress", job.progress);
        jobOutput.putBoolean("circulated", job.circulated);
    }

    private static @Nullable CirculationJob loadJob(ValueInput input, String key) {
        return input.child(key).flatMap(jobInput -> {
            Optional<FluidStack> result = jobInput.read("result", FluidStack.CODEC);
            if (result.isEmpty()) {
                return Optional.empty();
            }
            ItemStack solute = jobInput.read("solute", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            FluidStack evaporant = jobInput.read("evaporant", FluidStack.CODEC).orElse(FluidStack.EMPTY);
            CirculationJob job = new CirculationJob(
                    solute,
                    evaporant,
                    result.get(),
                    jobInput.getIntOr("circulationTicks", 1),
                    jobInput.getIntOr("separationTicks", 1)
            );
            job.progress = jobInput.getDoubleOr("progress", 0);
            job.circulated = jobInput.getBooleanOr("circulated", false);
            return Optional.of(job);
        }).orElse(null);
    }

    public static class CirculationJob {
        public final ItemStack solute;
        /** The evaporant fluid drained for this job, or {@link FluidStack#EMPTY} for recipes without one. */
        public final FluidStack evaporant;
        public final FluidStack result;
        public final int circulationTicks;
        public final int separationTicks;
        public double progress = 0;
        public boolean circulated = false;

        public CirculationJob(ItemStack solute, FluidStack evaporant, FluidStack result, int circulationTicks, int separationTicks) {
            this.solute = solute;
            this.evaporant = evaporant;
            this.result = result;
            this.circulationTicks = circulationTicks;
            this.separationTicks = separationTicks;
        }
    }

    public class InputSlot extends MonitoredItemStackHandler {

        public InputSlot() {
            super(1);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return PelicanVesselBlockEntity.this.isValidSolute(resource.toStack(1));
        }

        @Override
        protected void onContentsChanged(int slot) {
            PelicanVesselBlockEntity.this.setChanged();
        }
    }
}
