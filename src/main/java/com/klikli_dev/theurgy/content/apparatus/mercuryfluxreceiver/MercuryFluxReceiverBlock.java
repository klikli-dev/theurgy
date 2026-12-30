// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamTarget;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Small directional flux receiver that sits on a suitable face of a machine. FACING points away from the machine;
 * beams may target it, it buffers the received flux and pushes it into the attached machine through the capability with
 * the proper side context.
 */
public class MercuryFluxReceiverBlock extends DirectionalBlock implements EntityBlock, MercuryFluxBeamTarget {
    public static final MapCodec<MercuryFluxReceiverBlock> CODEC = simpleCodec(MercuryFluxReceiverBlock::new);
    public static final BooleanProperty ENABLED = BlockStateProperties.ENABLED;

    public MercuryFluxReceiverBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(ENABLED, false));
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos,
                                           @NotNull CollisionContext context) {
        return MercuryFluxReceiverGeometry.shapeFor(state.getValue(FACING));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction direction = context.getClickedFace();
        BlockState neighbour = context.getLevel().getBlockState(context.getClickedPos().relative(direction.getOpposite()));
        return neighbour.is(this) && neighbour.getValue(FACING) == direction
                ? this.defaultBlockState().setValue(FACING, direction.getOpposite())
                : this.defaultBlockState().setValue(FACING, direction);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation,
                                boolean isMoving) {
        super.neighborChanged(state, level, pos, block, orientation, isMoving);
        if (!this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
        } else if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MercuryFluxReceiverBlockEntity receiver) {
            receiver.neighborChanged();
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos supportPos = pos.relative(facing.getOpposite());
        BlockState supportState = level.getBlockState(supportPos);
        if (supportState.isAir()) {
            return false;
        }
        if (supportState.isFaceSturdy(level, pos, facing)) {
            return true;
        }
        //Machines such as flux connectors or directional transmitters have small outlines but still accept a receiver on
        //any face whose flux capability accepts flux, including on an unsuitable side.
        return level instanceof Level concreteLevel
                && concreteLevel.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, supportPos, supportState, null, facing) != null;
    }

    @SuppressWarnings("deprecation")
    @Override
    public @NotNull BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @SuppressWarnings("deprecation")
    @Override
    public @NotNull BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ENABLED);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.MERCURY_FLUX_RECEIVER.get().create(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return (lvl, pos, blockState, blockEntity) -> {
                if (blockEntity instanceof MercuryFluxReceiverBlockEntity receiver) {
                    receiver.tickClient();
                }
            };
        }
        return (lvl, pos, blockState, blockEntity) -> {
            if (blockEntity instanceof MercuryFluxReceiverBlockEntity receiver) {
                receiver.tickServer();
            }
        };
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    /**
     * @param state receiver state
     * @param side  the world face of the machine the receiver is attached to
     * @return true if this state is a receiver placed on that machine face, i.e. its facing points away from it
     */
    public static boolean isAttachedTo(BlockState state, Direction side) {
        return state.getBlock() instanceof MercuryFluxReceiverBlock
                && state.hasProperty(FACING)
                && state.getValue(FACING) == side;
    }

    public static boolean hasReceiverAttachedOn(LevelReader level, BlockPos machinePos, Direction side) {
        BlockPos receiverPos = machinePos.relative(side);
        if (!level.hasChunkAt(receiverPos)) {
            return false;
        }
        return isAttachedTo(level.getBlockState(receiverPos), side);
    }
}
