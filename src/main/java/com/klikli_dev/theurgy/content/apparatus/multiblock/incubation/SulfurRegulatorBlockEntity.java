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
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity for the incubation multiblock's sulfur regulator.
 * <p>
 * Stores no items; it only holds the selected sulfur aspect and the 1..4 dial setting.
 * Legacy saved NBT containing {@code locked} preserves the aspect; legacy {@code inventory} is discarded.
 */
public class SulfurRegulatorBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    /** Client-side dial animation state (time-based easing, no global renderer map). */
    public static final float DIAL_ANIM_TICKS = 4.0F;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<SulfurRegulatorBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("sulfur_regulator", true);

    @Nullable
    private SulfurAspect aspect;
    private int dial = IncubationConstants.MIN_DIAL;
    private float dialStartDeg = -135.0F;
    private float dialTargetDeg = -135.0F;
    private long dialChangedTick = Long.MIN_VALUE;

    public SulfurRegulatorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.SULFUR_REGULATOR.get(), pos, state);
    }

    /**
     * Needle target angle in degrees around the Z axis (positive Z = clockwise seen from front):
     * 1 = -135° (lower left), 2 = -45° (upper left), 3 = +45° (upper right), 4 = +135° (lower right).
     */
    public static float dialAngleDegrees(int dial) {
        return switch (dial) {
            case 1 -> -135.0F;
            case 2 -> -45.0F;
            case 3 -> 45.0F;
            case 4 -> 135.0F;
            default -> -135.0F;
        };
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.SULFUR_REGULATOR;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<SulfurRegulatorBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.isApparatusActive())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable SulfurAspect getAspect() {
        return this.aspect;
    }

    public void setAspect(@Nullable SulfurAspect aspect) {
        if (this.aspect == aspect) {
            return;
        }
        this.aspect = aspect;
        this.notifyMasterProfileChanged();
        this.syncNow();
    }

    public int getTintColor() {
        return this.aspect != null ? this.aspect.color() : 0xFFFFFF;
    }

    public int getDial() {
        return this.dial;
    }

    /**
     * Returns the interpolated dial needle angle in radians for the given render {@code partialTick},
     * eased over {@link #DIAL_ANIM_TICKS} game ticks using {@link Mth#wrapDegrees} so every step
     * (including 4 -> 1) takes the short 90° clockwise arc.
     */
    public float getInterpolatedDialAngleRadians(float partialTick) {
        float target = dialAngleDegrees(this.dial);
        if (this.level == null || this.dialChangedTick == Long.MIN_VALUE) {
            return target * Mth.DEG_TO_RAD;
        }
        float elapsed = (this.level.getGameTime() - this.dialChangedTick) + partialTick;
        if (elapsed >= DIAL_ANIM_TICKS) {
            return target * Mth.DEG_TO_RAD;
        }
        float t = Mth.clamp(elapsed / DIAL_ANIM_TICKS, 0.0F, 1.0F);
        float eased = t * t * (3.0F - 2.0F * t);
        float delta = Mth.wrapDegrees(this.dialTargetDeg - this.dialStartDeg);
        return (this.dialStartDeg + delta * eased) * Mth.DEG_TO_RAD;
    }

    private void recordDialAnimation(int oldDial, int newDial) {
        if (this.level != null && this.level.isClientSide() && oldDial != newDial) {
            this.dialStartDeg = dialAngleDegrees(oldDial);
            this.dialTargetDeg = dialAngleDegrees(newDial);
            this.dialChangedTick = this.level.getGameTime();
        }
    }

    public void setDial(int dial) {
        int clamped = Mth.clamp(dial, IncubationConstants.MIN_DIAL, IncubationConstants.MAX_DIAL);
        if (this.dial == clamped) {
            return;
        }
        int previous = this.dial;
        this.dial = clamped;
        this.recordDialAnimation(previous, clamped);
        this.notifyMasterProfileChanged();
        this.syncNow();
    }

    public void cycleDial() {
        int next = this.dial >= IncubationConstants.MAX_DIAL ? IncubationConstants.MIN_DIAL : this.dial + 1;
        this.setDial(next);
    }

    @Override
    public void setApparatusActive(boolean active) {
        super.setApparatusActive(active);
        if (this.level == null) {
            return;
        }
        // Read the live world state so pipe connection bits updated in onPlace/updateShape are never overwritten.
        BlockState state = this.level.getBlockState(this.getBlockPos());
        if (state.hasProperty(SulfurRegulatorBlock.ACTIVE)
                && state.getValue(SulfurRegulatorBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(SulfurRegulatorBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private static @Nullable SulfurAspect parseAspect(String name) {
        if (name.isEmpty()) {
            return null;
        }
        for (SulfurAspect aspect : SulfurAspect.values()) {
            if (aspect.getSerializedName().equals(name)) {
                return aspect;
            }
        }
        return null;
    }

    private void notifyMasterProfileChanged() {
        BlockPos controllerPos = this.getControllerPos();
        if (this.level != null && !this.level.isClientSide() && controllerPos != null && this.level.hasChunkAt(controllerPos)
                && this.level.getBlockEntity(controllerPos) instanceof IncubationPedestalBlockEntity chamber) {
            IncubationPedestalBlockEntity master = chamber.getMasterChamber();
            if (master != null) {
                master.invalidateProfile();
            }
        }
    }

    private void syncNow() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }
    }

    public Component getHudLabel() {
        if (this.aspect == null) {
            return Component.translatable("theurgy.apparatus.incubation.hud.regulator_unset");
        }
        return Component.translatable("theurgy.apparatus.incubation.hud.regulator",
                Component.translatable(this.aspect.translationKey()), this.dial);
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        if (this.aspect != null) {
            output.putString("aspect", this.aspect.getSerializedName());
        } else {
            output.discard("aspect");
        }
        output.putInt("dial", this.dial);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        // Support old saved regulators that stored "locked" (and safely ignore/discard legacy "inventory").
        String aspectName = input.getStringOr("aspect", "");
        if (aspectName.isEmpty()) {
            aspectName = input.getStringOr("locked", "");
        }
        this.aspect = parseAspect(aspectName);
        int previous = this.dial;
        this.dial = Mth.clamp(input.getIntOr("dial", IncubationConstants.MIN_DIAL),
                IncubationConstants.MIN_DIAL, IncubationConstants.MAX_DIAL);
        this.recordDialAnimation(previous, this.dial);
    }
}
