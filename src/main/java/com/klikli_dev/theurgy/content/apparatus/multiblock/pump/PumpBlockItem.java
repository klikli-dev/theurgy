// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pump;

import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

/**
 * BlockItem for the pump: places on top of surface water sources (like lily pads) instead of replacing the water.
 */
public class PumpBlockItem extends ApparatusGeoBlockItem {

    public PumpBlockItem(Block block, Properties properties) {
        super(block, properties, () -> ApparatusGeoModel.single("pump"), false, false);
    }

    private static boolean isSurfaceWaterSource(Level level, BlockPos pos) {
        FluidState fluid = level.getFluidState(pos);
        if (!fluid.is(Tags.Fluids.WATER) || !fluid.isSource()) {
            return false;
        }
        BlockPos above = pos.above();
        return level.getFluidState(above).isEmpty() && level.getBlockState(above).canBeReplaced();
    }

    private @Nullable InteractionResult tryPlaceOnWater(Level level, Player player, InteractionHand hand) {
        BlockHitResult fluidHit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (fluidHit.getType() == HitResult.Type.BLOCK && isSurfaceWaterSource(level, fluidHit.getBlockPos())) {
            BlockHitResult aboveHit = new BlockHitResult(fluidHit.getLocation(), Direction.UP, fluidHit.getBlockPos().above(), false);
            return super.useOn(new UseOnContext(player, hand, aboveHit));
        }
        return null;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null) {
            InteractionResult waterResult = this.tryPlaceOnWater(context.getLevel(), player, context.getHand());
            if (waterResult != null) {
                return waterResult;
            }
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        InteractionResult waterResult = this.tryPlaceOnWater(level, player, hand);
        if (waterResult != null) {
            return waterResult;
        }
        return super.use(level, player, hand);
    }
}
