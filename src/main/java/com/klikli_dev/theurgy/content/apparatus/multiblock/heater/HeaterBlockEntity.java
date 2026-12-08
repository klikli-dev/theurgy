// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.heater;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.capability.SimpleMercuryFluxHandler;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * The heater burns on demand only. A consumer calls {@link #tryProvideHeat(double)} on every tick in which the
 * heated process needs heat. The rate is how fast the heat is consumed: 1 is normal, higher rates burn fuel and flux
 * faster. The LIT block state reflects whether the heater provided heat in the last tick.
 * <p>
 * Bellows that blow into the heater raise its heat: {@link #getBellowsPower()} sums their motion ratios. The fuel rate
 * is {@code 1 + FUEL_RATE_PER_BELLOWS * power}, and {@link #getHeatMultiplier()} is the speed factor of the heat, which
 * speeds up calcination and boilers.
 */
public class HeaterBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    /**
     * Capacity of the mercury flux buffer. Consumes {@link #FLUX_PER_TICK} per heated tick without fuel.
     */
    public static final int FLUX_CAPACITY = 1000;
    public static final int FLUX_PER_TICK = 1;

    /**
     * Fuel and flux burn this much faster per unit of bellows power: a fully powered bellows burns 50% more.
     */
    public static final double FUEL_RATE_PER_BELLOWS = 0.5;

    public final FuelInventory fuel;
    public final SimpleMercuryFluxHandler mercuryFlux;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<HeaterBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("heater", true);

    private double remainingBurnTicks = 0;
    private double fluxCarry = 0;
    private boolean heatedThisTick = false;
    private boolean heatedLastTick = false;

    public HeaterBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.HEATER.get(), pos, state);

        this.fuel = new FuelInventory();
        this.mercuryFlux = new SimpleMercuryFluxHandler(FLUX_CAPACITY, FLUX_CAPACITY, FLUX_CAPACITY);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.HEATER;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<HeaterBlockEntity>("controller", 0,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(BlockStateProperties.LIT))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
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
     * @return true if the heater provided heat in the last server tick. Bellows use this to know they are blowing.
     */
    public boolean isProvidingHeat() {
        return this.heatedLastTick;
    }

    /**
     * @return the sum of the motion ratios of all bellows blowing into this heater, 0 without bellows
     */
    public double getBellowsPower() {
        if (this.level == null) {
            return 0;
        }
        double power = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighbour = this.getBlockPos().relative(direction);
            if (this.level.hasChunkAt(neighbour) && this.level.getBlockEntity(neighbour) instanceof BellowsBlockEntity bellows
                    && bellows.isNozzleAt(this.getBlockPos())) {
                power += bellows.getEffectivePower();
            }
        }
        return power;
    }

    /**
     * @return the speed factor of the heat: the calcination and boilers run this much faster. One without bellows.
     */
    public double getHeatMultiplier() {
        return StageSpeed.speedFactor(1 + this.getBellowsPower());
    }

    /**
     * Requests one tick of normal heat.
     *
     * @return true if the heater provided heat for this tick
     */
    public boolean tryProvideHeat() {
        return this.tryProvideHeat(1);
    }

    /**
     * Requests one tick of heat, consuming fuel or flux at the given rate. Burns fuel if the previous fuel has finished,
     * otherwise consumes mercury flux. Only has an effect on the server.
     *
     * @param rate how fast the heat is consumed, 1 is normal
     * @return true if the heater provided heat for this tick
     */
    public boolean tryProvideHeat(double rate) {
        if (this.level == null || this.level.isClientSide()) {
            return false;
        }

        if (this.remainingBurnTicks <= 0) {
            if (!this.startBurningFuel()) {
                if (!this.consumeMercuryFlux(rate)) {
                    return false;
                }
                this.heatedThisTick = true;
                return true;
            }
        }

        this.remainingBurnTicks -= rate;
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

    private boolean consumeMercuryFlux(double rate) {
        double need = this.fluxCarry + FLUX_PER_TICK * rate;
        int amount = (int) Math.floor(need);
        try (var tx = Transaction.openRoot()) {
            if (amount > 0 && this.mercuryFlux.extract(amount, tx) == amount) {
                tx.commit();
                this.fluxCarry = need - amount;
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
        this.heatedLastTick = lit;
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
        output.putDouble("remainingBurn", this.remainingBurnTicks);
        output.putDouble("fluxCarry", this.fluxCarry);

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
        this.remainingBurnTicks = input.getDoubleOr("remainingBurn", 0);
        this.fluxCarry = input.getDoubleOr("fluxCarry", 0);
        input.child("fuel").ifPresentOrElse(this.fuel::deserialize,
                () -> this.fuel.set(0, ItemResource.of(ItemStack.EMPTY), 0));
        input.child("mercuryFlux").ifPresentOrElse(this.mercuryFlux::deserialize,
                () -> this.mercuryFlux.set(0));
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
