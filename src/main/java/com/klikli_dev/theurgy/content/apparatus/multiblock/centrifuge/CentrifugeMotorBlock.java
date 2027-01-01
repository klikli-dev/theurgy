// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyHost;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.client.ApparatusWorkingSound;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Bottom block of the 3-block centrifuge assembly. Consumes motion from the network and drives the
 * {@link CentrifugeChamberBlock} above it. Requires a direct brass pipe connection.
 */
public class CentrifugeMotorBlock extends Block implements EntityBlock, ApparatusBlock, PulleyHost {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public CentrifugeMotorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /**
     * The north face (the world face of the model's front) and the bottom. The top holds the chamber, and the east, west
     * and south faces carry the pipe ports.
     */
    @Override
    public boolean allowsPulleyOn(BlockState state, Direction side) {
        return side == PulleyHost.worldFace(state, Direction.NORTH);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public boolean connectsDirectlyTo(BlockState state, Direction direction, BlockState neighbourState) {
        return direction == Direction.UP && neighbourState.getBlock() instanceof CentrifugeChamberBlock;
    }

    @Override
    public boolean requiresPipeConnection() {
        return true;
    }

    @Override
    public Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return switch (localFace) {
            case EAST, WEST, SOUTH -> Set.of(PipeLane.onFace(localFace, 0, 0));
            default -> Set.of();
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            ApparatusDiagnostics.sendToPlayer(level, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) {
            ApparatusNetwork.onChanged(level, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        ApparatusNetwork.onChanged(level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston) {
        if (!level.isClientSide()
                && level.getBlockEntity(pos) instanceof CentrifugeMotorBlockEntity motor
                && !motor.isStackComplete()) {
            motor.stop();
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.CENTRIFUGE_MOTOR.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide()) {
            return null;
        }
        return (lvl, pos, blockState, be) -> {
            if (lvl instanceof ClientLevel clientLevel && be instanceof CentrifugeMotorBlockEntity motor && motor.getLoad() > 0) {
                ApparatusWorkingSound.ensurePlaying(
                        clientLevel,
                        pos,
                        SoundRegistry.APPARATUS_CENTRIFUGE_WORK.get(),
                        () -> clientLevel.getBlockEntity(pos) instanceof CentrifugeMotorBlockEntity m && m.getLoad() > 0,
                        () -> 0.80 + 0.35 * (motor.getLoad() / 100.0)
                );
            }
        };
    }
}
