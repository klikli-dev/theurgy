// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.ItemTagRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity for the incubation multiblock's sulfur regulator.
 * <p>
 * Stores no items; it only holds the selected sulfur aspect and the 1..4 dial setting (parts count and pointer).
 * Legacy saved NBT containing {@code locked} preserves the aspect; legacy {@code inventory} is discarded.
 */
public class SulfurRegulatorBlockEntity extends RegulatorBlockEntity<SulfurAspect> {

    /** Client-side dial animation state (time-based easing, no global renderer map). */
    public static final float DIAL_ANIM_TICKS = 4.0F;

    private int dial = 1;
    private float dialStartDeg = -135.0F;
    private float dialTargetDeg = -135.0F;
    private long dialChangedTick = Long.MIN_VALUE;

    public SulfurRegulatorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.SULFUR_REGULATOR.get(), pos, state, "sulfur_regulator");
    }

    /**
     * Needle target angle in degrees around the Z axis (positive Z = clockwise seen from front) for the given
     * 1-based dial position among {@code positions} evenly spaced positions around the dial.
     */
    public static float dialAngleDegrees(int dial, int positions) {
        if (positions <= 0) {
            return -135.0F;
        }
        return -180.0F + (dial - 0.5F) * (360.0F / positions);
    }

    /**
     * Needle target angle in degrees around the Z axis (positive Z = clockwise seen from front):
     * 1 = -135° (lower left), 2 = -45° (upper left), 3 = +45° (upper right), 4 = +135° (lower right).
     */
    public static float dialAngleDegrees(int dial) {
        return dialAngleDegrees(dial, IncubationConstants.MAX_DIAL);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.SULFUR_REGULATOR;
    }

    @Override
    protected TagKey<Item> typeTag() {
        return ItemTagRegistry.PRINCIPLE_SULFURS;
    }

    @Override
    protected @Nullable SulfurAspect typeFor(Item item) {
        return PrincipleLookup.sulfurOf(item).orElse(null);
    }

    @Override
    protected @Nullable SulfurAspect parseType(String name) {
        for (SulfurAspect aspect : SulfurAspect.values()) {
            if (aspect.getSerializedName().equals(name)) {
                return aspect;
            }
        }
        return null;
    }

    @Override
    protected @Nullable Item itemFor(SulfurAspect type) {
        return PrincipleLookup.itemFor(type);
    }

    @Override
    public boolean shouldUseActiveTexture() {
        return true;
    }

    @Override
    protected String typeTagName() {
        return "aspect";
    }

    @Override
    protected @Nullable String legacyTypeTagName() {
        return "locked";
    }

    public @Nullable SulfurAspect getAspect() {
        return this.getPrinciple();
    }

    public void setAspect(@Nullable SulfurAspect aspect) {
        this.setType(aspect);
    }

    public int getDialPositions() {
        return IncubationConstants.MAX_DIAL;
    }

    public int getMinDial() {
        return 1;
    }

    public int getMaxDial() {
        return this.getDialPositions();
    }

    public int getDial() {
        return this.dial;
    }

    @Override
    public int getSelectedPip() {
        return this.dial;
    }

    /**
     * Effective pointer angle in degrees for the current 1..4 dial position.
     */
    public float getPointerAngleDegrees() {
        return dialAngleDegrees(this.dial, this.getDialPositions());
    }

    /**
     * Returns the interpolated dial needle angle in radians for the given render {@code partialTick},
     * eased over {@link #DIAL_ANIM_TICKS} game ticks using {@link Mth#wrapDegrees} so every step takes the short arc.
     */
    @Override
    public float getInterpolatedDialAngleRadians(float partialTick) {
        float target = this.getPointerAngleDegrees();
        if (this.level == null || this.dialChangedTick == Long.MIN_VALUE) {
            return target * Mth.DEG_TO_RAD;
        }
        float elapsed = (this.level.getGameTime() - this.dialChangedTick) + partialTick;
        if (elapsed >= DIAL_ANIM_TICKS) {
            return target * Mth.DEG_TO_RAD;
        }
        float t = Mth.clamp(elapsed / DIAL_ANIM_TICKS, 0.0F, 1.0F);
        float eased = t * t * (3.0F - 2.0F * t);
        float delta = this.pointerDeltaDegrees(this.dialStartDeg, this.dialTargetDeg);
        return (this.dialStartDeg + delta * eased) * Mth.DEG_TO_RAD;
    }

    private float pointerDeltaDegrees(float fromDeg, float toDeg) {
        float delta = toDeg - fromDeg;
        while (delta > 180.0F) {
            delta -= 360.0F;
        }
        while (delta < -180.0F) {
            delta += 360.0F;
        }
        // Exactly half a turn: step clockwise through the unset side rather than back across intermediate positions.
        if (delta == -180.0F) {
            delta = 180.0F;
        }
        return delta;
    }

    private void recordPointerAnimation(float oldAngleDeg, float newAngleDeg) {
        if (this.level != null && this.level.isClientSide()
                && this.pointerDeltaDegrees(oldAngleDeg, newAngleDeg) != 0.0F) {
            this.dialStartDeg = oldAngleDeg;
            this.dialTargetDeg = newAngleDeg;
            this.dialChangedTick = this.level.getGameTime();
        }
    }

    public void setDial(int dial) {
        int clamped = Mth.clamp(dial, this.getMinDial(), this.getMaxDial());
        if (this.dial == clamped) {
            return;
        }
        float oldAngle = this.getPointerAngleDegrees();
        this.dial = clamped;
        this.recordPointerAnimation(oldAngle, this.getPointerAngleDegrees());
        this.notifyControllerPartChanged();
        this.syncNow();
    }

    /** Advances the parts dial 1 -> 2 -> 3 -> 4 -> 1, also when no sulfur aspect is set. */
    public void cycleDial() {
        int next = this.dial >= this.getMaxDial() ? this.getMinDial() : this.dial + 1;
        this.setDial(next);
    }

    @Override
    public Component getHudLabel() {
        SulfurAspect aspect = this.getPrinciple();
        if (aspect == null) {
            return Component.translatable("theurgy.apparatus.incubation.hud.regulator_unset");
        }
        return Component.translatable("theurgy.apparatus.incubation.hud.regulator",
                Component.translatable(aspect.translationKey()), this.getDial());
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("dial", this.dial);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        float oldAngle = this.getPointerAngleDegrees();
        super.loadAdditional(input);
        this.dial = Mth.clamp(input.getIntOr("dial", this.getMinDial()), this.getMinDial(), this.getMaxDial());
        this.recordPointerAnimation(oldAngle, this.getPointerAngleDegrees());
    }
}
