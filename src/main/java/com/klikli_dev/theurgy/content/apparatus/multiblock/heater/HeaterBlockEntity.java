// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.heater;

import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;

/**
 * The mundane heater of an apparatus: burns furnace fuel on demand only.
 */
public class HeaterBlockEntity extends AbstractHeaterBlockEntity {

    public final FuelInventory fuel;
    private double remainingBurnTicks = 0;

    public HeaterBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.HEATER.get(), pos, state, "heater");
        this.fuel = new FuelInventory();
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

    @Override
    public boolean hasHeatSource() {
        return this.remainingBurnTicks > 0 || this.isFuel(ItemUtil.getStack(this.fuel, 0));
    }

    @Override
    public String noHeatDiagnosticKey() {
        return "theurgy.apparatus.kiln.blocked.no_fuel";
    }

    @Override
    public boolean tryProvideHeat(double rate) {
        if (this.level == null || this.level.isClientSide()) {
            return false;
        }

        if (this.remainingBurnTicks <= 0 && !this.startBurningFuel()) {
            return false;
        }

        this.remainingBurnTicks -= rate;
        this.markHeatedThisTick();
        return true;
    }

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
        output.putDouble("remainingBurn", this.remainingBurnTicks);

        ValueOutput fuelOutput = output.child("fuel");
        this.fuel.serialize(fuelOutput);
        if (fuelOutput.isEmpty()) {
            output.discard("fuel");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.remainingBurnTicks = input.getDoubleOr("remainingBurn", 0);
        input.child("fuel").ifPresentOrElse(this.fuel::deserialize,
                () -> this.fuel.set(0, ItemResource.of(ItemStack.EMPTY), 0));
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
