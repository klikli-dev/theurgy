// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.SettableItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Base block entity for principle-storing parts of the incubation multiblock (salt vessel, mercury vessel,
 * sulfur regulator).
 * <p>
 * Locks to the first principle inserted and retains the lock when emptied until cleared manually with an empty hand.
 * Its exposed item capability is insert-only and rejects anything that does not match the locked principle.
 */
public abstract class PrincipleStorageBlockEntity<P extends Enum<P> & StringRepresentable>
        extends ApparatusPartBlockEntity implements GeoBlockEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<PrincipleStorageBlockEntity<P>> animationDriver;

    public final MonitoredItemStackHandler inventory;
    public final InsertOnlyStorage insertOnly;

    @Nullable
    private P locked;

    protected PrincipleStorageBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, String animName) {
        super(type, pos, state);
        this.animationDriver = new ApparatusAnimationHelper.StateDriver<>(animName, true);
        this.inventory = new MonitoredItemStackHandler(1) {
            @Override
            public boolean isValid(int index, ItemResource resource) {
                return PrincipleStorageBlockEntity.this.canAccept(resource);
            }

            @Override
            protected void onContentsChanged(int slot) {
                ItemStack stack = ItemUtil.getStack(this, slot);
                if (!stack.isEmpty()) {
                    Optional<P> principle = PrincipleStorageBlockEntity.this.principleOf(stack);
                    if (principle.isPresent() && PrincipleStorageBlockEntity.this.locked == null) {
                        PrincipleStorageBlockEntity.this.setLocked(principle.get());
                        return;
                    }
                }
                PrincipleStorageBlockEntity.this.syncNow();
            }
        };
        this.insertOnly = new InsertOnlyStorage();
    }

    protected abstract Optional<P> principleOf(ItemStack stack);

    protected abstract Optional<P> principleOf(ItemResource resource);

    protected abstract @Nullable P parsePrinciple(String name);

    protected abstract int colorOf(P principle);

    protected abstract Component displayNameOf(P principle);

    public abstract Component getHudLabel();

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<PrincipleStorageBlockEntity<P>>("controller", 6,
                event -> this.animationDriver.handle(event, this.isApparatusActive())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable P getLocked() {
        return this.locked;
    }

    public void setLocked(@Nullable P principle) {
        if (this.locked == principle) {
            return;
        }
        this.locked = principle;
        this.notifyMasterProfileChanged();
        this.syncNow();
    }

    public boolean clearLockIfEmpty() {
        if (this.locked != null && this.getStoredCount() == 0) {
            this.setLocked(null);
            return true;
        }
        return false;
    }

    public boolean canAccept(ItemResource resource) {
        Optional<P> incoming = this.principleOf(resource);
        if (incoming.isEmpty()) {
            return false;
        }
        return this.locked == null || this.locked == incoming.get();
    }

    public ItemStack getStoredStack() {
        return ItemUtil.getStack(this.inventory, 0);
    }

    public int getStoredCount() {
        return this.inventory.getAmountAsInt(0);
    }

    public int getTintColor() {
        return this.locked != null ? this.colorOf(this.locked) : 0xFFFFFF;
    }

    public int getFillStage() {
        int count = this.getStoredCount();
        if (count <= 0) {
            return 0;
        }
        ItemStack stack = this.getStoredStack();
        int max = Math.max(1, stack.getMaxStackSize());
        return Mth.clamp((int) Math.ceil((count / (double) max) * IncubationConstants.MAX_FILL_STAGE), 1, IncubationConstants.MAX_FILL_STAGE);
    }

    public ItemStack insertFromPlayer(ItemStack stack) {
        if (stack.isEmpty() || this.principleOf(stack).isEmpty()) {
            return stack;
        }
        try (var tx = Transaction.openRoot()) {
            ItemStack remainder = ItemUtil.insertItemReturnRemaining(this.insertOnly, 0, stack, false, tx);
            if (remainder.getCount() != stack.getCount()) {
                tx.commit();
            }
            return remainder;
        }
    }

    public ItemStack extractForPlayer() {
        ItemStack stored = this.getStoredStack();
        if (stored.isEmpty()) {
            return ItemStack.EMPTY;
        }
        try (var tx = Transaction.openRoot()) {
            int count = stored.getCount();
            int extracted = this.inventory.extract(0, ItemResource.of(stored), count, tx);
            if (extracted > 0) {
                tx.commit();
                return stored.copyWithCount(extracted);
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Atomically extracts {@code amount} items matching the locked principle within the given transaction.
     */
    public int extractInTransaction(int amount, TransactionContext tx) {
        if (this.locked == null || amount <= 0) {
            return 0;
        }
        ItemStack stored = this.getStoredStack();
        if (stored.isEmpty()) {
            return 0;
        }
        Optional<P> storedPrinciple = this.principleOf(stored);
        if (storedPrinciple.isEmpty() || storedPrinciple.get() != this.locked) {
            return 0;
        }
        return this.inventory.extract(0, ItemResource.of(stored), amount, tx);
    }

    protected void notifyMasterProfileChanged() {
        BlockPos controllerPos = this.getControllerPos();
        if (this.level != null && !this.level.isClientSide() && controllerPos != null && this.level.hasChunkAt(controllerPos)
                && this.level.getBlockEntity(controllerPos) instanceof IncubationPedestalBlockEntity chamber) {
            IncubationPedestalBlockEntity master = chamber.getMasterChamber();
            if (master != null) {
                master.invalidateProfile();
            }
        }
    }

    protected void syncNow() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) {
            ItemStack stored = this.getStoredStack();
            if (!stored.isEmpty()) {
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stored);
            }
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        if (this.locked != null) {
            output.putString("locked", this.locked.getSerializedName());
        } else {
            output.discard("locked");
        }
        ValueOutput invOut = output.child("inventory");
        this.inventory.serialize(invOut);
        if (invOut.isEmpty()) {
            output.discard("inventory");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        String lockedName = input.getStringOr("locked", "");
        this.locked = lockedName.isEmpty() ? null : this.parsePrinciple(lockedName);
        input.child("inventory").ifPresentOrElse(this.inventory::deserialize,
                () -> this.inventory.set(0, ItemResource.EMPTY, 0));
    }

    /**
     * Insert-only capability wrapper that enforces the principle lock.
     */
    public class InsertOnlyStorage implements SettableItemStorage {
        @Override
        public int size() {
            return PrincipleStorageBlockEntity.this.inventory.size();
        }

        @Override
        public ItemResource getResource(int index) {
            return PrincipleStorageBlockEntity.this.inventory.getResource(index);
        }

        @Override
        public long getAmountAsLong(int index) {
            return PrincipleStorageBlockEntity.this.inventory.getAmountAsLong(index);
        }

        @Override
        public long getCapacityAsLong(int index, ItemResource resource) {
            return PrincipleStorageBlockEntity.this.inventory.getCapacityAsLong(index, resource);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return PrincipleStorageBlockEntity.this.canAccept(resource);
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            if (!PrincipleStorageBlockEntity.this.canAccept(resource)) {
                return 0;
            }
            return PrincipleStorageBlockEntity.this.inventory.insert(index, resource, amount, transaction);
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public void set(int index, ItemResource resource, int amount) {
            PrincipleStorageBlockEntity.this.inventory.set(index, resource, amount);
        }
    }
}
