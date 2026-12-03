// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.heater;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.capability.SimpleMercuryFluxHandler;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;

/**
 * The heater of an apparatus: burns furnace fuel or, without fuel, mercury flux.
 * <p>
 * The heater burns on demand only. The controller calls {@link #tryProvideHeat()} on every tick in which the
 * heated process needs heat; without a request, neither fuel nor flux is consumed. A started fuel item keeps
 * burning for its full burn time, even if the process pauses in between.
 * <p>
 * The LIT block state reflects whether the heater actually provided heat in the last tick.
 */
public class HeaterBlockEntity extends ApparatusPartBlockEntity {

    /**
     * Capacity of the mercury flux buffer. Consumes {@link #FLUX_PER_TICK} per heated tick without fuel.
     */
    public static final int FLUX_CAPACITY = 1000;
    public static final int FLUX_PER_TICK = 1;

    public final FuelInventory fuel;
    public final SimpleMercuryFluxHandler mercuryFlux;

    private int remainingBurnTicks = 0;
    private boolean heatedThisTick = false;

    public HeaterBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.HEATER.get(), pos, state);

        this.fuel = new FuelInventory();
        this.mercuryFlux = new SimpleMercuryFluxHandler(FLUX_CAPACITY, FLUX_CAPACITY, FLUX_CAPACITY);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.HEATER;
    }

    /**
     * @return true if the stack burns as fuel in a furnace.
     */
    public boolean isFuel(ItemStack stack) {
        return this.burnDuration(stack) > 0;
    }

    protected int burnDuration(ItemStack stack) {
        if (stack.isEmpty() || this.level == null) {
            return 0;
        }
        return stack.getBurnTime(RecipeType.SMELTING, this.level.fuelValues());
    }

    /**
     * @return true if the heater could provide heat right now, without consuming anything. Used by diagnostics.
     */
    public boolean hasHeatSource() {
        return this.remainingBurnTicks > 0
                || this.isFuel(ItemUtil.getStack(this.fuel, 0))
                || this.mercuryFlux.getAmountAsLong() >= FLUX_PER_TICK;
    }

    /**
     * Requests one tick of heat. Burns fuel if the previous fuel has finished, otherwise consumes mercury flux.
     * Only has an effect on the server.
     *
     * @return true if the heater provided heat for this tick
     */
    public boolean tryProvideHeat() {
        if (this.level == null || this.level.isClientSide()) {
            return false;
        }

        if (this.remainingBurnTicks <= 0) {
            if (this.startBurningFuel()) {
                this.remainingBurnTicks--;
            } else if (this.consumeMercuryFlux()) {
                this.heatedThisTick = true;
                return true;
            } else {
                return false;
            }
        } else {
            this.remainingBurnTicks--;
        }

        this.heatedThisTick = true;
        return true;
    }

    /**
     * Burns fuel from the fuel slot if there is any.
     *
     * @return true if a fuel item was consumed and its burn time started
     */
    private boolean startBurningFuel() {
        ItemStack fuelStack = ItemUtil.getStack(this.fuel, 0);
        int duration = this.burnDuration(fuelStack);
        if (duration <= 0) {
            return false;
        }

        this.consumeFuel(fuelStack);
        this.remainingBurnTicks = duration;
        return true;
    }

    private boolean consumeMercuryFlux() {
        try (var tx = Transaction.openRoot()) {
            if (this.mercuryFlux.extract(FLUX_PER_TICK, tx) == FLUX_PER_TICK) {
                tx.commit();
                return true;
            }
        }
        return false;
    }

    private void consumeFuel(ItemStack fuelStack) {
        var remainingFuel = fuelStack.copy();
        remainingFuel.shrink(1);
        if (remainingFuel.isEmpty()) {
            //e.g. lava buckets leave an empty bucket behind
            var craftingRemainder = fuelStack.getCraftingRemainder();
            var remainderStack = craftingRemainder != null ? craftingRemainder.create() : ItemStack.EMPTY;
            this.fuel.set(0, ItemResource.of(remainderStack), remainderStack.getCount());
        } else {
            this.fuel.set(0, ItemResource.of(remainingFuel), remainingFuel.getCount());
        }
    }

    /**
     * Called by the block every server tick. Updates the LIT state from the heat provided during the last tick.
     */
    public void tickServer() {
        boolean lit = this.heatedThisTick;
        this.heatedThisTick = false;

        BlockState state = this.getBlockState();
        if (state.getValue(BlockStateProperties.LIT) != lit) {
            this.level.setBlock(this.getBlockPos(), state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);

        if (this.level != null) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), ItemUtil.getStack(this.fuel, 0));
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("remainingBurnTicks", this.remainingBurnTicks);

        ValueOutput fuelOutput = output.child("fuel");
        this.fuel.serialize(fuelOutput);
        if (fuelOutput.isEmpty()) {
            output.discard("fuel");
        }

        ValueOutput fluxOutput = output.child("mercuryFlux");
        this.mercuryFlux.serialize(fluxOutput);
        if (fluxOutput.isEmpty()) {
            output.discard("mercuryFlux");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.remainingBurnTicks = input.getIntOr("remainingBurnTicks", 0);
        input.child("fuel").ifPresent(this.fuel::deserialize);
        input.child("mercuryFlux").ifPresent(this.mercuryFlux::deserialize);
    }

    /**
     * Fuel slot. Inserting accepts furnace fuel only. Extracting is only possible for non-fuel items, i.e. the
     * remainders of burnt fuel such as empty buckets. Fuel itself is only consumed by the heater.
     */
    public class FuelInventory extends MonitoredItemStackHandler {

        public FuelInventory() {
            super(1);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return HeaterBlockEntity.this.isFuel(resource.toStack(1));
        }

        @Override
        public int extract(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            if (HeaterBlockEntity.this.isFuel(resource.toStack(1))) {
                return 0;
            }
            return super.extract(slot, resource, amount, transaction);
        }

        @Override
        protected void onContentsChanged(int slot) {
            HeaterBlockEntity.this.setChanged();
        }
    }
}
