// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionEngine;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Wind-up hand crank block entity. Stored wind is work fed into the motion system as a {@link MotionEngine}: it can be
 * mounted directly on a {@link com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyHost} drive socket or
 * drive a pulley on its back. The counterweight holds the stored work; it only drains while the engine delivers motion,
 * in proportion to the units actually supplied. About 3 seconds (60 ticks) of winding yields 60 seconds (1200 ticks)
 * for one Grinder at 4 motion units, i.e. 4800 unit-ticks.
 */
public class HandCrankBlockEntity extends ApparatusPartBlockEntity implements MotionEngine, GeoBlockEntity {

    /** 60 seconds of grinding for one Grinder at 4 motion units, in wind-equivalent ticks. */
    public static final int MAX_WIND_TICKS = 1200;
    /** 3 seconds of holding right-click at 20 TPS fills the crank completely. */
    public static final int FULL_WIND_INPUT_TICKS = 60;
    /** Grinding ticks gained per real tick of winding (20). */
    public static final int WIND_GAIN_PER_TICK = MAX_WIND_TICKS / FULL_WIND_INPUT_TICKS;
    /** Minecraft right-click hold repeat interval (4 ticks = 0.2s). */
    public static final int WIND_PULSE_TICKS = 4;
    /** Grinding ticks gained per 4-tick hold pulse (80 ticks = 4 seconds). */
    public static final int WIND_GAIN_PER_PULSE = WIND_GAIN_PER_TICK * WIND_PULSE_TICKS;
    /** Motion unit-ticks per wind-equivalent tick: 4800 work / 1200 wind ticks. */
    public static final double WORK_PER_WIND_TICK = MotionConstants.HAND_CRANK_MAX_WORK / MAX_WIND_TICKS;

    private static final int WIND_SYNC_STEP_TICKS = 10;

    /** Stored work in motion unit-ticks, in [0, HAND_CRANK_MAX_WORK]. */
    private double storedWork = 0;
    private long lastWindGameTime = Long.MIN_VALUE;
    private int windingAnimTicks = 0;
    private boolean consumedThisTick = false;
    private boolean winding = false;
    private boolean unwinding = false;
    private int lastSyncedBucket = -1;
    private boolean lastSyncedWinding = false;
    private boolean lastSyncedUnwinding = false;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public HandCrankBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.HAND_CRANK.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.HAND_CRANK;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Crank handle and counterweight are procedurally animated by HandCrankRenderer.
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /**
     * Winds the crank proportionally to the elapsed time since the previous winding pulse, capped at one pulse
     * ({@link #WIND_GAIN_PER_PULSE}) per interaction so 15 pulses (~3s) wind the full 60s.
     *
     * @return the number of wind-equivalent ticks added
     */
    public int wind(long gameTime, @Nullable Player player) {
        long elapsed = this.lastWindGameTime == Long.MIN_VALUE
                ? WIND_PULSE_TICKS
                : Math.max(0L, gameTime - this.lastWindGameTime);
        if (elapsed == 0L) {
            return 0;
        }
        int gain = (int) Math.min(WIND_GAIN_PER_PULSE, elapsed * WIND_GAIN_PER_TICK);
        double before = this.storedWork;
        this.storedWork = Math.min(MotionConstants.HAND_CRANK_MAX_WORK, this.storedWork + gain * WORK_PER_WIND_TICK);
        this.lastWindGameTime = gameTime;
        this.windingAnimTicks = 8;

        int added = (int) Math.round((this.storedWork - before) / WORK_PER_WIND_TICK);
        if (this.level != null && !this.level.isClientSide()) {
            if (added > 0) {
                this.level.playSound(null, this.worldPosition, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS,
                        0.35F, 0.75F + 0.45F * this.getWindFraction());
                this.setChanged();
                this.syncToClients();
            } else {
                this.level.playSound(null, this.worldPosition, SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.BLOCKS,
                        0.25F, 0.6F);
            }
        }
        return added;
    }

    public void tickServer() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        boolean nowWinding = this.windingAnimTicks > 0;
        if (this.windingAnimTicks > 0) {
            this.windingAnimTicks--;
        }
        boolean nowUnwinding = this.consumedThisTick;
        this.consumedThisTick = false;

        this.winding = nowWinding;
        this.unwinding = nowUnwinding;

        MotionGroups.engineTicked(this.level, this.getBlockPos());

        int bucket = this.windSyncBucket();
        if (bucket != this.lastSyncedBucket
                || this.winding != this.lastSyncedWinding
                || this.unwinding != this.lastSyncedUnwinding) {
            this.syncToClients();
        }
    }

    private int windSyncBucket() {
        if (this.storedWork <= 0) {
            return 0;
        }
        if (this.storedWork >= MotionConstants.HAND_CRANK_MAX_WORK) {
            return MAX_WIND_TICKS;
        }
        int windTicks = (int) Math.floor(this.storedWork / WORK_PER_WIND_TICK);
        return (windTicks / WIND_SYNC_STEP_TICKS) * WIND_SYNC_STEP_TICKS;
    }

    private void syncToClients() {
        if (this.level != null && !this.level.isClientSide()) {
            this.lastSyncedBucket = this.windSyncBucket();
            this.lastSyncedWinding = this.winding;
            this.lastSyncedUnwinding = this.unwinding;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public double getStoredWork() {
        return this.storedWork;
    }

    /**
     * Sets the stored work in motion unit-ticks, clamped to the counterweight range. Intended for deterministic test
     * setup.
     */
    public void setStoredWork(double work) {
        this.storedWork = Math.max(0, Math.min(MotionConstants.HAND_CRANK_MAX_WORK, work));
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public int getWindTicks() {
        return (int) Math.floor(this.storedWork / WORK_PER_WIND_TICK + 1e-9);
    }

    public float getWindFraction() {
        return (float) (this.storedWork / MotionConstants.HAND_CRANK_MAX_WORK);
    }

    public int getRemainingSeconds() {
        return (int) Math.ceil((this.storedWork / WORK_PER_WIND_TICK) / 20.0);
    }

    public boolean isWinding() {
        return this.winding;
    }

    public boolean isUnwinding() {
        return this.unwinding;
    }

    public List<Component> describeStatus() {
        int seconds = this.getRemainingSeconds();
        if (this.getWindTicks() <= 0) {
            return List.of(Component.translatable("theurgy.apparatus.hand_crank.status.unwound").withStyle(ChatFormatting.YELLOW));
        }
        String key = this.unwinding
                ? "theurgy.apparatus.hand_crank.status.driving"
                : "theurgy.apparatus.hand_crank.status.idle";
        return List.of(Component.translatable(key, seconds, MAX_WIND_TICKS / 20).withStyle(ChatFormatting.GREEN));
    }

    @Override
    public double getMotionCapacity() {
        return MotionConstants.HAND_CRANK_CAPACITY;
    }

    @Override
    public boolean usesStoredWork() {
        return true;
    }

    @Override
    public double getFullFuelRate() {
        return MotionConstants.HAND_CRANK_CAPACITY;
    }

    @Override
    public boolean isSwitchedOff() {
        return false;
    }

    @Override
    public @Nullable Object getFuelPool(MotionContext context) {
        return this.getBlockPos();
    }

    @Override
    public double getAvailableFuel(MotionContext context) {
        return this.storedWork;
    }

    @Override
    public double getAvailableMotion(MotionContext context) {
        return Math.min(this.getMotionCapacity(), Math.max(0, this.storedWork));
    }

    @Override
    public void provideMotion(MotionContext context, double units) {
        if (units > 0 && this.storedWork > 0) {
            double delivered = Math.min(units, this.storedWork);
            this.storedWork = Math.max(0, this.storedWork - delivered);
            this.consumedThisTick = true;
            this.setApparatusActive(true);
            this.setChanged();
        } else {
            this.setApparatusActive(false);
        }
    }

    @Override
    public void stopMotion() {
        this.setApparatusActive(false);
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput out) {
        super.saveAdditional(out);
        out.putDouble("work", this.storedWork);
        out.putInt("windTicks", this.getWindTicks());
        out.putBoolean("winding", this.winding);
        out.putBoolean("unwinding", this.unwinding);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput in) {
        super.loadAdditional(in);
        in.read("work", Codec.DOUBLE).ifPresentOrElse(
                work -> this.storedWork = Math.max(0, Math.min(MotionConstants.HAND_CRANK_MAX_WORK, work)),
                () -> {
                    int legacyWindTicks = Math.max(0, Math.min(MAX_WIND_TICKS, in.getIntOr("windTicks", 0)));
                    this.storedWork = legacyWindTicks * WORK_PER_WIND_TICK;
                });
        this.winding = in.getBooleanOr("winding", false);
        this.unwinding = in.getBooleanOr("unwinding", false);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
