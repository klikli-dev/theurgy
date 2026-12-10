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
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("input").ifPresentOrElse(this.input::deserialize,
                () -> this.input.set(0, ItemResource.of(ItemStack.EMPTY), 0));
        this.circulation = loadJob(input, "circulation");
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
            CirculationJob job = new CirculationJob(
                    solute,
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
        public final FluidStack result;
        public final int circulationTicks;
        public final int separationTicks;
        public double progress = 0;
        public boolean circulated = false;

        public CirculationJob(ItemStack solute, FluidStack result, int circulationTicks, int separationTicks) {
            this.solute = solute;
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
