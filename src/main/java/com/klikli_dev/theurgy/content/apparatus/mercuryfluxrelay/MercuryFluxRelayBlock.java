// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlock;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class MercuryFluxRelayBlock extends MercuryFluxTransporterBlock {
    public static final MapCodec<MercuryFluxRelayBlock> CODEC = simpleCodec(MercuryFluxRelayBlock::new);

    public MercuryFluxRelayBlock(Properties properties) {
        super(properties);
    }

    @Override
    public String selectionSummaryKey() {
        return TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_MERCURY_FLUX_RELAY;
    }

    @Override
    public String selectionSummaryNoSelectionKey() {
        return TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_MERCURY_FLUX_RELAY_NO_SELECTION;
    }

    @Override
    protected VoxelShape shapeFor(Direction facing) {
        return MercuryFluxRelayGeometry.shapeFor(facing);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.MERCURY_FLUX_RELAY.get().create(pos, state);
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }
}
