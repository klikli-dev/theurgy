// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector;

import com.klikli_dev.theurgy.content.apparatus.DirectionalBlockShape;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorGeometry;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorInteractions;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class LogisticsMercuryFluxConnectorBlock extends LogisticsItemConnectorBlock {

    public static final MapCodec<LogisticsMercuryFluxConnectorBlock> CODEC = simpleCodec(LogisticsMercuryFluxConnectorBlock::new);

    /**
     * The mercury flux connector has no item filter. ACTIVE is its own state property for the crystal glow and light
     * emission while flux is being forwarded.
     */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    /**
     * The mercury flux connector model is 7 px wide and reaches through its floating terminal at y = 15 px.
     */
    public static final DirectionalBlockShape MERCURY_FLUX_SHAPE = new DirectionalBlockShape(6, 6, 10.1F);

    public LogisticsMercuryFluxConnectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockState makeDefaultState() {
        return this.stateDefinition.any().setValue(FACING, Direction.UP).setValue(ACTIVE, false);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState pState, @NotNull BlockGetter pLevel, @NotNull BlockPos pPos, @NotNull CollisionContext pContext) {
        return MERCURY_FLUX_SHAPE.getShape(pState.getValue(FACING));
    }

    @Override
    public Vec3 getWireAttachment(BlockState state) {
        return LogisticsConnectorGeometry.wireAttachmentLocal(state.getValue(FACING), LogisticsConnectorKind.FLUX,
                LogisticsConnectorDirection.PUTS_IN);
    }

    @Override
    protected @NotNull InteractionResult useItemOn(@NotNull ItemStack pStack, @NotNull BlockState pState, @NotNull Level pLevel, @NotNull BlockPos pPos, @NotNull Player pPlayer, @NotNull InteractionHand pHand, @NotNull BlockHitResult pHitResult) {
        if (pLevel.getBlockEntity(pPos) instanceof LogisticsMercuryFluxConnectorBlockEntity blockEntity) {
            var result = LogisticsConnectorInteractions.trySetColour(pStack, pPlayer, blockEntity);
            if (result != InteractionResult.PASS) {
                return result;
            }
        }
        return InteractionResult.PASS;
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState pState, Level pLevel, BlockPos pPos, Block pBlock, @Nullable Orientation pOrientation, boolean pIsMoving) {
        super.neighborChanged(pState, pLevel, pPos, pBlock, pOrientation, pIsMoving);
        if (pLevel.getBlockEntity(pPos) instanceof LogisticsMercuryFluxConnectorBlockEntity blockEntity) {
            blockEntity.neighborChangedRedstone();
        }
    }

    @Override
    protected @NotNull MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pPos, @NotNull BlockState pState) {
        return BlockEntityRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get().create(pPos, pState);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level pLevel, @NotNull BlockState pState, @NotNull BlockEntityType<T> pBlockEntityType) {
        if (pLevel.isClientSide()) {
            return null;
        }
        return (lvl, pos, blockState, t) -> {
            if (t instanceof LogisticsMercuryFluxConnectorBlockEntity blockEntity) {
                blockEntity.tickServer();
            }
        };
    }
}
