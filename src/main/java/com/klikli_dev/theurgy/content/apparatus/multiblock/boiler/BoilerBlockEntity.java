// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.boiler;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPlants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.storage.FluidStorageHelper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.klikli_dev.theurgy.registry.FluidTagRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Boiler part of an apparatus. Sits directly on a heater and turns water into steam.
 * <p>
 * The boiler ticks itself once per game tick. While its heater has fuel (or is hot), the network has water and the steam
 * buffer has room, it heats: it consumes {@link MotionConstants#BOILER_WATER_PER_TICK} water and fills
 * {@link MotionConstants#BOILER_STEAM_PER_TICK} steam, and burns one tick of fuel. It stops, and burns no fuel, while the
 * steam buffer is full, or without water or heat. Motion demand plays no part. Water comes from its own water buffer first,
 * then from the tanks of the network. Steam is drawn by steam engines and by other mods through the fluid capability
 * (extract steam, insert water).
 * <p>
 * The boiler requests one tick of heat from the heater below, which then burns fuel or flux. A heater serves the block
 * above it, so a heater below a boiler is not a kiln's tower heater.
 */
public class BoilerBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    public static final int STEAM_SLOT = 0;
    public static final int WATER_SLOT = 1;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<BoilerBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("boiler", true);

    /**
     * Steam and water slots. Insertion is only allowed for water, extraction only for steam. The boiler inserts steam
     * through {@link BoilerTanks#insertSteam(int)}, bypassing the external restriction.
     */
    public final BoilerTanks tanks;

    /**
     * Whether the boiler heated in its last tick. Used for diagnostics and the block's ACTIVE state.
     */
    private boolean heatedLastTick = false;

    /**
     * Fractional water owed by partial steam ticks, so tiny batches do not round up to a full mB every tick.
     */
    private double waterCarry = 0;

    public BoilerBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.BOILER.get(), pos, state);
        this.tanks = new BoilerTanks();
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.BOILER;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<BoilerBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(BoilerBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /**
     * Diagnostic state of the boiler.
     */
    public enum Status {
        NO_HEATER,
        NO_WATER,
        NO_HEAT,
        FULL,
        RUNNING
    }

    /**
     * @return the heater directly below the boiler, or null if there is none (or it is not loaded)
     */
    public @Nullable AbstractHeaterBlockEntity getHeater() {
        if (this.level == null || !this.level.hasChunkAt(this.getBlockPos().below())) {
            return null;
        }
        return this.level.getBlockEntity(this.getBlockPos().below()) instanceof AbstractHeaterBlockEntity heater ? heater : null;
    }

    /**
     * @return true if a {@link WaterBathHost} sits directly above this boiler, turning it into a gentle water bath
     * instead of a steam generator for engines.
     */
    public boolean isWaterBath() {
        return this.level != null && this.level.hasChunkAt(this.getBlockPos().above())
                && this.level.getBlockState(this.getBlockPos().above()).getBlock() instanceof WaterBathHost;
    }

    /**
     * @return the steam stored in this boiler's buffer, in mB. Note that {@link MotionContext} skips water-bath
     * boilers so steam engines never draw from them.
     */
    public int getSteamAmount() {
        return this.tanks.getAmountAsInt(STEAM_SLOT);
    }

    public int getWaterAmount() {
        return this.tanks.getAmountAsInt(WATER_SLOT);
    }

    /**
     * @return the amount of steam drawn from the buffer, in mB, at most {@code amount}
     */
    public int drainSteam(int amount) {
        return this.tanks.extractUnrestricted(STEAM_SLOT, amount);
    }

    /**
     * @return the amount of water drawn from the own water buffer, in mB, at most {@code amount}
     */
    public int drainWater(int amount) {
        return this.tanks.extractUnrestricted(WATER_SLOT, amount);
    }

    /**
     * @return the status shown by the diagnostics
     */
    public Status getStatus(MotionContext context) {
        if (this.getHeater() == null) {
            return Status.NO_HEATER;
        }
        if (this.isWaterBath()) {
            if (context.availableWater() < 1) {
                return Status.NO_WATER;
            }
            return this.getHeater().hasHeatSource() ? Status.RUNNING : Status.NO_HEAT;
        }
        if (this.getSteamAmount() >= MotionConstants.BOILER_CAPACITY) {
            return Status.FULL;
        }
        if (context.availableWater() < MotionConstants.BOILER_WATER_PER_TICK) {
            return Status.NO_WATER;
        }
        return this.heatedLastTick ? Status.RUNNING : Status.NO_HEAT;
    }

    /**
     * Ticks the boiler once per game tick, with the fluid storage of its own network. Called by the block every server tick.
     */
    public void serverTick() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        this.tickBoiler(new MotionContext(this.level, MotionPlants.of(this.level, this.getBlockPos())));
    }

    /**
     * Heats for one game tick if the heater has fuel and the network has water, and the steam buffer has room.
     *
     * @param context the fluid storage of the network, used to draw water from tanks
     */
    public void tickBoiler(MotionContext context) {
        if (this.isWaterBath()) {
            // Driven by the WaterBathHost above (e.g. digestion vessel); never produces steam on its own.
            return;
        }
        boolean heated = false;
        int steam = this.getSteamAmount();
        AbstractHeaterBlockEntity heater = this.getHeater();
        if (heater != null && steam < MotionConstants.BOILER_CAPACITY) {
            //bellows on the heater raise the output, and the fuel burns faster
            double power = heater.getBellowsPower();
            int perTick = (int) Math.round(MotionConstants.BOILER_STEAM_PER_TICK * StageSpeed.speedFactor(1 + power));
            int steamOut = Math.min(perTick, MotionConstants.BOILER_CAPACITY - steam);
            //scale both water and heat rate with the steam actually produced; carry fractional water across ticks
            double waterNeed = this.waterCarry + (double) steamOut * MotionConstants.BOILER_WATER_PER_TICK / MotionConstants.BOILER_STEAM_PER_TICK;
            int waterIn = (int) Math.floor(waterNeed + 1e-9);
            double heatRate = (1 + AbstractHeaterBlockEntity.FUEL_RATE_PER_BELLOWS * power) * ((double) steamOut / perTick);

            if (steamOut > 0 && context.availableWater() >= Math.max(1, waterIn) && heater.tryProvideHeat(heatRate)) {
                if (waterIn > 0) {
                    context.drainWater(waterIn);
                }
                this.waterCarry = Math.max(0, waterNeed - waterIn);
                this.tanks.insertSteam(steamOut);
                heated = true;
            }
        }

        this.heatedLastTick = heated;
        this.setBoilerActive(heated);
    }

    private void setBoilerActive(boolean active) {
        this.setApparatusActive(active);
        BlockState state = this.getBlockState();
        if (this.level != null && state.getValue(BoilerBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(BoilerBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Updates the boiler's visual/diagnostic active state when driven as a water bath.
     */
    public void setWaterBathActive(boolean active) {
        this.heatedLastTick = active;
        this.setBoilerActive(active);
    }

    /**
     * Attempts to run one tick of gentle water-bath heating for the {@link WaterBathHost} above.
     * Consumes heat from the heater below and fractional water from the network without producing steam.
     *
     * @param context      fluid storage of the network
     * @param waterPerTick fractional water consumed per tick in mB
     * @param heatRate     heat rate requested from the heater below
     * @return true if the boiler had water and the heater supplied heat for this tick
     */
    public boolean consumeWaterBathTick(MotionContext context, double waterPerTick, double heatRate) {
        AbstractHeaterBlockEntity heater = this.getHeater();
        if (heater == null) {
            this.setWaterBathActive(false);
            return false;
        }
        double waterNeed = this.waterCarry + waterPerTick;
        int waterIn = (int) Math.floor(waterNeed + 1e-9);
        int requiredAvailable = Math.max(1, waterIn);
        if (context.availableWater() < requiredAvailable || !heater.tryProvideHeat(heatRate)) {
            this.setWaterBathActive(false);
            return false;
        }
        if (waterIn > 0) {
            context.drainWater(waterIn);
        }
        this.waterCarry = Math.max(0, waterNeed - waterIn);
        this.setWaterBathActive(true);
        return true;
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        saveSlot(output, "steam", FluidStorageHelper.getFluidInTank(this.tanks, STEAM_SLOT));
        saveSlot(output, "water", FluidStorageHelper.getFluidInTank(this.tanks, WATER_SLOT));
        output.putDouble("waterCarry", this.waterCarry);
    }

    private static void saveSlot(ValueOutput output, String key, FluidStack stack) {
        if (stack.isEmpty()) {
            output.discard(key);
        } else {
            output.store(key, FluidStack.CODEC, stack);
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.read("steam", FluidStack.CODEC).ifPresentOrElse(
                stack -> this.tanks.set(STEAM_SLOT, FluidResource.of(stack), stack.getAmount()),
                () -> this.tanks.set(STEAM_SLOT, FluidResource.EMPTY, 0));
        input.read("water", FluidStack.CODEC).ifPresentOrElse(
                stack -> this.tanks.set(WATER_SLOT, FluidResource.of(stack), stack.getAmount()),
                () -> this.tanks.set(WATER_SLOT, FluidResource.EMPTY, 0));
        this.waterCarry = input.getDoubleOr("waterCarry", 0);
    }

    /**
     * The steam and water buffers of the boiler. Exposed as the fluid capability of the boiler.
     */
    public class BoilerTanks extends FluidStacksResourceHandler {

        public BoilerTanks() {
            super(2, MotionConstants.BOILER_CAPACITY);
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            if (resource.isEmpty()) {
                return true;
            }
            FluidStack stack = resource.toStack(1);
            return switch (index) {
                case WATER_SLOT -> stack.is(Tags.Fluids.WATER);
                case STEAM_SLOT -> stack.is(FluidTagRegistry.STEAM);
                default -> false;
            };
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            //only water can be inserted from outside, steam is produced by the boiler
            return index == WATER_SLOT ? super.insert(index, resource, amount, transaction) : 0;
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            //only steam can be extracted from outside, the water buffer is for the boiler
            return index == STEAM_SLOT ? super.extract(index, resource, amount, transaction) : 0;
        }

        /**
         * Inserts steam produced by the boiler itself.
         *
         * @return the amount inserted in mB
         */
        int insertSteam(int amount) {
            try (var tx = Transaction.openRoot()) {
                int inserted = super.insert(STEAM_SLOT, FluidResource.of(new FluidStack(FluidRegistry.STEAM.get(), 1)), amount, tx);
                tx.commit();
                return inserted;
            }
        }

        /**
         * Extracts from a slot for the boiler itself, bypassing the external restriction.
         *
         * @return the amount extracted in mB
         */
        int extractUnrestricted(int index, int amount) {
            if (amount <= 0) {
                return 0;
            }
            FluidStack stack = FluidStorageHelper.getFluidInTank(this, index);
            if (stack.isEmpty()) {
                return 0;
            }
            try (var tx = Transaction.openRoot()) {
                int extracted = super.extract(index, FluidResource.of(stack), amount, tx);
                tx.commit();
                return extracted;
            }
        }

        @Override
        protected void onContentsChanged(int index, FluidStack previousContents) {
            BoilerBlockEntity.this.setChanged();
        }
    }
}
