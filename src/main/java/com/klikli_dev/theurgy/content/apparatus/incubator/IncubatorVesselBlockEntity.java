// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.incubator;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.render.HeldStackFitProvider;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventExtractWrapper;
import com.klikli_dev.theurgy.content.storage.SettableItemStorage;
import com.klikli_dev.theurgy.content.behaviour.storage.StorageBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Base class of the block entities of the incubator vessels. A vessel holds one ingredient. The incubator takes the
 * ingredients when a job starts. Pipes and automation can only insert, players can insert and take out by hand.
 */
public abstract class IncubatorVesselBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity, Clearable, HeldStackFitProvider {

    protected final AnimatableInstanceCache animatableInstanceCache = GeckoLibUtil.createInstanceCache(this);

    /**
     * The single slot of the vessel. Only accepts items of {@link #acceptedTag()}.
     */
    public final InputInventory inputInventory;
    /**
     * What pipes and automation see of the vessel: insertion only.
     */
    public final PreventExtractWrapper inputInsertOnly;

    protected IncubatorVesselBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);

        this.inputInventory = new InputInventory();
        this.inputInsertOnly = new PreventExtractWrapper(this.inputInventory);
    }

    /**
     * @return the tag of the items this vessel accepts
     */
    public abstract TagKey<Item> acceptedTag();

    /**
     * @return the stack in the vessel, may be empty
     */
    public ItemStack getStack() {
        return ItemUtil.getStack(this.inputInventory, 0);
    }

    /**
     * @return true if the vessel holds nothing
     */
    public boolean isEmpty() {
        return this.getStack().isEmpty();
    }

    /**
     * Gives the content of the vessel back to the player.
     */
    public void giveContentsTo(Player player) {
        ItemStack stack = this.getStack();
        if (!stack.isEmpty()) {
            player.getInventory().placeItemBackInInventory(stack.copy());
            this.inputInventory.set(0, ItemResource.of(ItemStack.EMPTY), 0);
            this.setChanged();
            this.sendBlockUpdated();
        }
    }

    public void sendBlockUpdated() {
        if (this.level != null && !this.level.isClientSide())
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pPos, BlockState pState) {
        super.preRemoveSideEffects(pPos, pState);

        if (this.level != null) {
            for (int i = 0; i < this.inputInventory.size(); i++) {
                Containers.dropItemStack(this.level, pPos.getX(), pPos.getY(), pPos.getZ(), ItemUtil.getStack(this.inputInventory, i));
            }
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);

        ValueOutput inputOutput = output.child("inputInventory");
        this.inputInventory.serialize(inputOutput);
        if (inputOutput.isEmpty()) {
            output.discard("inputInventory");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);

        input.child("inputInventory").ifPresent(tag -> this.inputInventory.deserialize(tag));
    }

    @Override
    public void clearContent() {
        StorageBehaviour.clearItemHandler(this.inputInventory);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {

    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animatableInstanceCache;
    }

    @Override
    public List<? extends SettableItemStorage> heldStackFitItemStorages() {
        return List.of(this.inputInventory);
    }

    public class InputInventory extends MonitoredItemStackHandler {

        public InputInventory() {
            super(1);
        }

        @Override
        public boolean isValid(int slot, ItemResource resource) {
            return resource.isEmpty() || resource.toStack(1).is(IncubatorVesselBlockEntity.this.acceptedTag());
        }

        @Override
        protected void onContentTypeChanged(int slot, ItemStack oldStack, ItemStack newStack) {
            //the client renders the content, so it needs to know about changes of the type
            IncubatorVesselBlockEntity.this.sendBlockUpdated();
        }

        @Override
        protected void onContentsChanged(int slot) {
            IncubatorVesselBlockEntity.this.setChanged();
        }
    }
}
