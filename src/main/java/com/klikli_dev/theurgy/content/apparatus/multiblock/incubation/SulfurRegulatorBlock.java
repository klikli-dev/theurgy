// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Sulfur regulator for the incubation multiblock: a pipe-mounted control that selects one sulfur aspect and its part
 * count (1..4) without storing any items. Right-click on the centre icon frame cycles the sulfur aspect; right-click
 * anywhere else advances the parts pointer. Sneak-right-click clears the aspect.
 */
public class SulfurRegulatorBlock extends RegulatorBlock {

    /** Half width/height of the centre icon frame in block space (5.5..10.5 px is 5 px wide, half is 2.5 px). */
    public static final double ICON_FRAME_HALF_SIZE = 2.5 / 16.0;
    private static final double HIT_EPSILON = 1.0E-4;

    public SulfurRegulatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public String hudHintPrefix() {
        return "theurgy.apparatus.incubation.hud.regulator_hint";
    }

    @Override
    public List<String> hudHintSuffixes() {
        return List.of("set", "dial", "clear");
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.SULFUR_REGULATOR.get().create(pos, state);
    }

    /**
     * Returns true if the exact hit position lies on the front centre icon frame, in any horizontal facing: the hit
     * must be on the front and both its height and its sideways distance from the block center must be within 2.5 px.
     */
    public boolean isIconFrameHit(BlockState state, BlockPos pos, BlockHitResult hit) {
        if (!this.isFrontHit(state, pos, hit)) {
            return false;
        }
        Vec3 fromCenter = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        Direction right = state.getValue(FACING).getClockWise();
        double sideways = Math.abs(fromCenter.x * right.getStepX() + fromCenter.z * right.getStepZ());
        double vertical = Math.abs(fromCenter.y);
        return sideways <= ICON_FRAME_HALF_SIZE + HIT_EPSILON
                && vertical <= ICON_FRAME_HALF_SIZE + HIT_EPSILON;
    }

    @Override
    protected InteractionResult useControl(BlockState state, Level level, BlockPos pos, Player player,
                                           BlockHitResult hit, RegulatorBlockEntity<?> regulator) {
        if (!(regulator instanceof SulfurRegulatorBlockEntity sulfurRegulator)) {
            return InteractionResult.PASS;
        }
        if (this.isIconFrameHit(state, pos, hit)) {
            return this.cycleType(level, pos, sulfurRegulator);
        }
        return this.stepDial(level, pos, sulfurRegulator);
    }
}
