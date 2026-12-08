// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.collector;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventInsertWrapper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jetbrains.annotations.NotNull;

/**
 * Collector part of an apparatus: a 9 slot output buffer. The apparatus inserts into {@link #output} directly,
 * the outside only sees {@link #extractOnly}.
 */
public class CollectorBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    public static final int SLOTS = 9;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<CollectorBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("collector", true);

    public final MonitoredItemStackHandler output;
    public final PreventInsertWrapper extractOnly;

    public CollectorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.COLLECTOR.get(), pos, state);

        this.output = new Output();
        this.extractOnly = new PreventInsertWrapper(this.output);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.COLLECTOR;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<CollectorBlockEntity>("controller", 0,
                event -> this.animationDriver.handle(event, !this.isEmpty())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public boolean isEmpty() {
        for (int i = 0; i < this.output.size(); i++) {
            if (!ItemUtil.getStack(this.output, i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public ItemStack getDisplayItem() {
        for (int i = 0; i < this.output.size(); i++) {
            ItemStack stack = ItemUtil.getStack(this.output, i);
            if (!stack.isEmpty()) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Moves all stored items to the player, the rest is dropped at the player's feet when the inventory is full.
     */
    public void giveContentsTo(Player player) {
        for (int i = 0; i < this.output.size(); i++) {
            ItemStack stack = ItemUtil.getStack(this.output, i);
            if (!stack.isEmpty()) {
                player.getInventory().placeItemBackInInventory(stack);
                this.output.set(i, ItemResource.of(ItemStack.EMPTY), ItemStack.EMPTY.getCount());
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);

        if (this.level != null) {
            for (int i = 0; i < this.output.size(); i++) {
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), ItemUtil.getStack(this.output, i));
            }
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput outputOutput = output.child("output");
        this.output.serialize(outputOutput);
        if (outputOutput.isEmpty()) {
            output.discard("output");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("output").ifPresentOrElse(this.output::deserialize, () -> {
            for (int i = 0; i < this.output.size(); i++) {
                this.output.set(i, ItemResource.of(ItemStack.EMPTY), 0);
            }
        });
    }

    public void sendBlockUpdated() {
        Level level = this.getLevel();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private class Output extends MonitoredItemStackHandler {

        public Output() {
            super(SLOTS);
        }

        @Override
        protected void onContentsChanged(int slot) {
            CollectorBlockEntity.this.setChanged();
            CollectorBlockEntity.this.sendBlockUpdated();
        }
    }
}
