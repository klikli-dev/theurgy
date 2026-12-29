// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector;

import com.klikli_dev.theurgy.content.apparatus.DirectionalBlockShape;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorGeometry;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorInteractions;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class LogisticsFluidConnectorBlock extends DirectionalBlock implements EntityBlock, HasWireEndPoint, SimpleWaterloggedBlock {

    public static final MapCodec<LogisticsFluidConnectorBlock> CODEC = simpleCodec(LogisticsFluidConnectorBlock::new);

    public static final BooleanProperty HAS_FILTER = LogisticsItemConnectorBlock.HAS_FILTER;
    public static final BooleanProperty ACTIVE = LogisticsItemConnectorBlock.ACTIVE;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public static final DirectionalBlockShape SHAPE = new DirectionalBlockShape(7, 7, 15.0F);
    public static final DirectionalBlockShape TAKES_OUT_SHAPE = new DirectionalBlockShape(7, 7, 11.6F);
    public static final DirectionalBlockShape FILTER_SHAPE = new DirectionalBlockShape(11, 11, 1.2F);

    public LogisticsFluidConnectorBlock(Properties properties) {
        super(properties);

        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(HAS_FILTER, false)
                .setValue(ACTIVE, false)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected @NotNull MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pPos, @NotNull BlockState pState) {
        return BlockEntityRegistry.LOGISTICS_FLUID_CONNECTOR.get().create(pPos, pState);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level pLevel, @NotNull BlockState pState, @NotNull BlockEntityType<T> pBlockEntityType) {
        if (pLevel.isClientSide()) {
            return null;
        }
        return (lvl, pos, blockState, t) -> {
            if (t instanceof LogisticsFluidConnectorBlockEntity blockEntity) {
                blockEntity.tickServer();
            }
        };
    }

    @Override
    protected @NotNull InteractionResult useItemOn(@NotNull ItemStack pStack, @NotNull BlockState pState, @NotNull Level pLevel, @NotNull BlockPos pPos, @NotNull Player pPlayer, @NotNull InteractionHand pHand, @NotNull BlockHitResult pHitResult) {
        if (!(pLevel.getBlockEntity(pPos) instanceof LogisticsFluidConnectorBlockEntity blockEntity)) {
            return InteractionResult.PASS;
        }

        var result = blockEntity.filter().useItemOn(pStack, pState, pLevel, pPos, pPlayer, pHand, pHitResult);
        if (result != InteractionResult.PASS)
            return result;

        result = LogisticsConnectorInteractions.trySetColour(pStack, pPlayer, blockEntity);
        if (result != InteractionResult.PASS)
            return result;

        if (!pStack.isEmpty())
            return InteractionResult.PASS;

        if (pPlayer.isShiftKeyDown())
            return InteractionResult.PASS;

        if (!pLevel.isClientSide()) {
            var next = pState.getValue(LogisticsConnectorDirection.PROPERTY).opposite();
            pLevel.setBlock(pPos, pState.setValue(LogisticsConnectorDirection.PROPERTY, next), Block.UPDATE_ALL);
            blockEntity.switchDirection(next);
            pPlayer.sendOverlayMessage(LogisticsConnectorInteractions.directionMessage(next));
        }
        return InteractionResult.SUCCESS;
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState pState, Level pLevel, BlockPos pPos, Block pBlock, @Nullable Orientation pOrientation, boolean pIsMoving) {
        super.neighborChanged(pState, pLevel, pPos, pBlock, pOrientation, pIsMoving);
        if (pLevel.getBlockEntity(pPos) instanceof LogisticsFluidConnectorBlockEntity blockEntity) {
            blockEntity.neighborChangedRedstone();
        }
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState pState, @NotNull BlockGetter pLevel, @NotNull BlockPos pPos, @NotNull CollisionContext pContext) {
        Direction facing = pState.getValue(FACING);
        VoxelShape shape = pState.getValue(LogisticsConnectorDirection.PROPERTY) == LogisticsConnectorDirection.TAKES_OUT
                ? TAKES_OUT_SHAPE.getShape(facing)
                : SHAPE.getShape(facing);
        if (pState.getValue(HAS_FILTER)) {
            shape = Shapes.or(shape, FILTER_SHAPE.getShape(facing));
        }
        return shape;
    }

    @Override
    public Vec3 getWireAttachment(BlockState state) {
        return LogisticsConnectorGeometry.wireAttachmentLocal(state.getValue(FACING), LogisticsConnectorKind.FLUID,
                state.getValue(LogisticsConnectorDirection.PROPERTY));
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState pState, @NotNull ServerLevel pLevel, @NotNull BlockPos pPos, boolean pMovedByPiston) {
        Containers.updateNeighboursAfterDestroy(pState, pLevel, pPos);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, HAS_FILTER, ACTIVE, LogisticsConnectorDirection.PROPERTY, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Direction direction = pContext.getClickedFace();
        BlockState blockstate = pContext.getLevel().getBlockState(pContext.getClickedPos().relative(direction.getOpposite()));
        boolean waterlogged = pContext.getLevel().getFluidState(pContext.getClickedPos()).getType() == Fluids.WATER;
        return (blockstate.is(this) && blockstate.getValue(FACING) == direction
                ? this.defaultBlockState().setValue(FACING, direction.getOpposite())
                : this.defaultBlockState().setValue(FACING, direction))
                .setValue(WATERLOGGED, waterlogged);
    }

    @Override
    public boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
        //The item connector can be connected to any block that is not air.
        //that is because many machines do not offer solid faces.
        Direction direction = pState.getValue(FACING);
        BlockPos blockpos = pPos.relative(direction.getOpposite());
        return !pLevel.getBlockState(blockpos).isAir();
    }

    @Override
    public BlockState updateShape(BlockState pState, LevelReader pLevel, ScheduledTickAccess pTickAccess, BlockPos pCurrentPos, Direction pFacing, BlockPos pFacingPos, BlockState pFacingState, RandomSource pRandom) {
        if (pState.getValue(WATERLOGGED)) {
            pTickAccess.scheduleTick(pCurrentPos, Fluids.WATER, Fluids.WATER.getTickDelay(pLevel));
        }

        return pFacing.getOpposite() == pState.getValue(FACING) && !pState.canSurvive(pLevel, pCurrentPos) ? Blocks.AIR.defaultBlockState() : pState;
    }

    @Override
    protected @NotNull FluidState getFluidState(BlockState pState) {
        return pState.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(pState);
    }
}
