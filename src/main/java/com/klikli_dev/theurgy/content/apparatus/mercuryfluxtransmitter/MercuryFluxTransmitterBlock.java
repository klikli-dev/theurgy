// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlock;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorInteractions;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MercuryFluxTransmitterBlock extends MercuryFluxTransporterBlock implements HasWireEndPoint {
    public static final MapCodec<MercuryFluxTransmitterBlock> CODEC = simpleCodec(MercuryFluxTransmitterBlock::new);

    public MercuryFluxTransmitterBlock(Properties pProperties) {
        super(pProperties);
    }

    @Override
    public String selectionSummaryKey() {
        return TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_MERCURY_FLUX_TRANSMITTER;
    }

    @Override
    public String selectionSummaryNoSelectionKey() {
        return TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_MERCURY_FLUX_TRANSMITTER_NO_SELECTION;
    }

    @Override
    protected VoxelShape shapeFor(Direction facing) {
        return MercuryFluxTransmitterGeometry.shapeFor(facing);
    }

    @Override
    public @NotNull Vec3 getWireAttachment(BlockState state) {
        return MercuryFluxTransmitterGeometry.wireTerminalLocal(state.getValue(FACING));
    }

    @Override
    protected @NotNull InteractionResult useItemOn(@NotNull ItemStack pStack, @NotNull BlockState pState,
                                                   @NotNull Level pLevel, @NotNull BlockPos pPos,
                                                   @NotNull Player pPlayer, @NotNull InteractionHand pHand,
                                                   @NotNull BlockHitResult pHitResult) {
        if (pLevel.getBlockEntity(pPos) instanceof MercuryFluxTransmitterBlockEntity emitter) {
            var result = LogisticsConnectorInteractions.trySetColour(pStack, pPlayer, emitter);
            if (result != InteractionResult.PASS) {
                return result;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public void neighborChanged(BlockState pState, Level pLevel, BlockPos pPos, Block pBlock,
                                Orientation pOrientation, boolean pIsMoving) {
        super.neighborChanged(pState, pLevel, pPos, pBlock, pOrientation, pIsMoving);
        if (pLevel.getBlockState(pPos).is(this)
                && pLevel.getBlockEntity(pPos) instanceof MercuryFluxTransmitterBlockEntity emitter) {
            emitter.neighborChangedRedstone();
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return BlockEntityRegistry.MERCURY_FLUX_TRANSMITTER.get().create(pPos, pState);
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }
}
