// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logistics.legacy;

import com.klikli_dev.theurgy.content.apparatus.DirectionalBlockShape;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Hidden old inserter/extractor block. It only exists so old worlds can load and convert their block entities
 * to the unified connectors. Remove this package in the next Minecraft version.
 */
@Deprecated(forRemoval = true)
// TODO remove in the next Minecraft version once legacy worlds no longer exist.
public class LegacyLogisticsConnectorBlock extends DirectionalBlock implements EntityBlock, HasWireEndPoint {
    public static final MapCodec<LegacyLogisticsConnectorBlock> CODEC =
            simpleCodec(p -> new LegacyLogisticsConnectorBlock(p, LegacyConnectorKind.ITEM_PUTS_IN));

    public static final BooleanProperty HAS_FILTER = LogisticsItemConnectorBlock.HAS_FILTER;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final DirectionalBlockShape SHAPE = new DirectionalBlockShape(2, 2, 8);

    protected final LegacyConnectorKind kind;

    public LegacyLogisticsConnectorBlock(Properties properties, LegacyConnectorKind kind) {
        super(properties);
        this.kind = kind;
        this.registerDefaultState(this.makeDefaultState());
    }

    protected BlockState makeDefaultState() {
        return this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(HAS_FILTER, false);
    }

    public LegacyConnectorKind kind() {
        return this.kind;
    }

    /**
     * Legacy blocks have no own item anymore; map block-based item lookups such as pick-block and self-drop
     * loot to the unified connector item.
     */
    @Override
    public Item asItem() {
        return this.kind.fluid() ? ItemRegistry.LOGISTICS_FLUID_CONNECTOR.get() : ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get();
    }

    @Override
    protected @NotNull MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pPos, @NotNull BlockState pState) {
        return LegacyLogisticsRegistry.createBlockEntity(this.kind, pPos, pState);
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState pState, @NotNull BlockGetter pLevel, @NotNull BlockPos pPos, @NotNull CollisionContext pContext) {
        return SHAPE.getShape(pState.getValue(FACING));
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState pState, @NotNull ServerLevel pLevel, @NotNull BlockPos pPos, boolean pMovedByPiston) {
        super.affectNeighborsAfterRemoval(pState, pLevel, pPos, pMovedByPiston);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, HAS_FILTER);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Direction direction = pContext.getClickedFace();
        BlockState blockstate = pContext.getLevel().getBlockState(pContext.getClickedPos().relative(direction.getOpposite()));
        return blockstate.is(this) && blockstate.getValue(FACING) == direction
                ? this.defaultBlockState().setValue(FACING, direction.getOpposite())
                : this.defaultBlockState().setValue(FACING, direction);
    }

    @Override
    public boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
        Direction direction = pState.getValue(FACING);
        BlockPos blockpos = pPos.relative(direction.getOpposite());
        return !pLevel.getBlockState(blockpos).isAir();
    }

    @Override
    public BlockState updateShape(BlockState pState, LevelReader pLevel, ScheduledTickAccess pTickAccess, BlockPos pCurrentPos, Direction pFacing, BlockPos pFacingPos, BlockState pFacingState, RandomSource pRandom) {
        return pFacing.getOpposite() == pState.getValue(FACING) && !pState.canSurvive(pLevel, pCurrentPos) ? Blocks.AIR.defaultBlockState() : pState;
    }
}
