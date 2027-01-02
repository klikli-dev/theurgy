// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.tank;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.recipe.AccumulationRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredFluidTank;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;

/**
 * Tank part of an apparatus. Holds {@link #CAPACITY} mB of any fluid. Synced to clients for rendering the fluid.
 */
public class TankBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    public static final int CAPACITY = 8000;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<TankBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("tank", false);

    public final Tank tank;
    public final ItemConversionHandler itemHandler = new ItemConversionHandler();

    public TankBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.TANK.get(), pos, state);
        this.tank = new Tank(CAPACITY);
    }

    /**
     * Finds the solute-only accumulation recipe that turns an item directly into fluid. These recipes are also used by
     * the Sal Ammoniac Accumulator; the Tank uses them as its data-driven item-to-fluid mapping.
     */
    public static Optional<RecipeHolder<AccumulationRecipe>> findLiquefactionRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.ACCUMULATION.get(), level).stream()
                .filter(holder -> {
                    AccumulationRecipe recipe = holder.value();
                    return recipe.hasSolute() && !recipe.hasEvaporant() && recipe.solute().test(stack);
                })
                .findFirst();
    }

    public FluidStack getLiquefiedFluid(ItemStack stack) {
        Level level = this.getLevel();
        if (level == null || stack.isEmpty()) {
            return FluidStack.EMPTY;
        }
        return findLiquefactionRecipe(level, stack)
                .map(holder -> holder.value().result().create())
                .filter(fluid -> !fluid.isEmpty() && fluid.getAmount() > 0)
                .orElse(FluidStack.EMPTY);
    }

    public int getAcceptedItemCount(FluidStack fluid, int maxItems) {
        if (fluid.isEmpty() || maxItems <= 0) {
            return 0;
        }
        int perItem = fluid.getAmount();
        if (perItem <= 0) {
            return 0;
        }
        FluidStack current = this.tank.getFluid();
        if (!current.isEmpty() && !FluidResource.of(fluid).matches(current)) {
            return 0;
        }
        return Math.min(maxItems, this.tank.getSpace() / perItem);
    }

    public @Nullable Component describeRejection(ItemStack stack) {
        FluidStack fluid = this.getLiquefiedFluid(stack);
        if (fluid.isEmpty()) {
            return null;
        }
        FluidStack current = this.tank.getFluid();
        if (!current.isEmpty() && !FluidResource.of(fluid).matches(current)) {
            return Component.translatable("theurgy.apparatus.tank.rejected.wrong_fluid").withStyle(ChatFormatting.RED);
        }
        if (this.tank.getSpace() < fluid.getAmount()) {
            return Component.translatable("theurgy.apparatus.tank.rejected.no_room").withStyle(ChatFormatting.RED);
        }
        return null;
    }

    public boolean liquefyOne(ItemStack stack) {
        try (var tx = Transaction.openRoot()) {
            if (this.itemHandler.insert(0, ItemResource.of(stack), 1, tx) == 1) {
                tx.commit();
                return true;
            }
            return false;
        }
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.TANK;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<TankBlockEntity>("controller", 0,
                event -> this.animationDriver.handle(event, this.isApparatusActive())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public void sendBlockUpdated() {
        Level level = this.getLevel();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput tankOutput = output.child("tank");
        this.tank.serialize(tankOutput);
        if (tankOutput.isEmpty()) {
            output.discard("tank");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("tank").ifPresentOrElse(this.tank::deserialize, () -> this.tank.setFluid(FluidStack.EMPTY));
    }

    /**
     * Insert-only item handler that liquefies items directly into the tank and stores no items itself.
     * A single virtual slot keeps pipes and hoppers happy while the fluid tank holds the actual contents.
     */
    public class ItemConversionHandler implements ResourceHandler<ItemResource> {

        @Override
        public int size() {
            return 1;
        }

        @Override
        public ItemResource getResource(int index) {
            Objects.checkIndex(index, 1);
            return ItemResource.EMPTY;
        }

        @Override
        public long getAmountAsLong(int index) {
            Objects.checkIndex(index, 1);
            return 0;
        }

        @Override
        public long getCapacityAsLong(int index, ItemResource resource) {
            Objects.checkIndex(index, 1);
            if (resource.isEmpty()) {
                return TankBlockEntity.this.tank.getSpace() > 0 ? 64 : 0;
            }
            FluidStack fluid = TankBlockEntity.this.getLiquefiedFluid(resource.toStack(1));
            if (fluid.isEmpty()) {
                return 0;
            }
            int maxStackSize = resource.toStack(1).getMaxStackSize();
            return TankBlockEntity.this.getAcceptedItemCount(fluid, maxStackSize);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            Objects.checkIndex(index, 1);
            FluidStack fluid = TankBlockEntity.this.getLiquefiedFluid(resource.toStack(1));
            return !fluid.isEmpty() && fluid.getAmount() <= CAPACITY;
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            Objects.checkIndex(index, 1);
            TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
            if (amount == 0) {
                return 0;
            }
            FluidStack fluid = TankBlockEntity.this.getLiquefiedFluid(resource.toStack(1));
            if (fluid.isEmpty()) {
                return 0;
            }
            int perItem = fluid.getAmount();
            if (perItem <= 0) {
                return 0;
            }
            int maxItems = Math.min(amount, Integer.MAX_VALUE / perItem);
            int acceptedItems = TankBlockEntity.this.getAcceptedItemCount(fluid, maxItems);
            if (acceptedItems <= 0) {
                return 0;
            }
            int fluidAmount = acceptedItems * perItem;
            try (var nested = Transaction.open(transaction)) {
                int insertedFluid = TankBlockEntity.this.tank.insert(FluidResource.of(fluid), fluidAmount, nested);
                if (insertedFluid != fluidAmount) {
                    return 0;
                }
                nested.commit();
                return acceptedItems;
            }
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            Objects.checkIndex(index, 1);
            return 0;
        }
    }

    public class Tank extends MonitoredFluidTank {

        public Tank(int capacity) {
            super(capacity);
        }

        @Override
        protected void onContentsChanged() {
            TankBlockEntity.this.setChanged();
            TankBlockEntity.this.sendBlockUpdated();
        }
    }
}
