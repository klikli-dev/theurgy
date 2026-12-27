// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.ParticleRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Top condensing bell and drip spire of the 2-block Sal Ammoniac Accumulator assembly.
 * Couples directly downwards to a {@link SalAmmoniacAccumulatorBlock} and has no pipe ports of its own.
 */
public class SalAmmoniacCondenserBlock extends Block implements EntityBlock, ApparatusBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    // Steam spawn bounds, chosen so the whole quad stays inside the glass interior
    // (x/z 4.2-11.8 px = 0.2625-0.7375 blocks, y 2.4-11.2 px = 0.15-0.70 blocks) for its
    // whole life. SteamParticle's max half-extent is 0.09375 blocks. Spawn centres are
    // within +/-0.09 of centre and friction 0.92 bounds total sideways travel below
    // 0.002 / (1 - 0.92) = 0.025 blocks, so x/z stays within [0.385, 0.615] and the quad
    // within [0.29125, 0.70875]. Rise is bounded by 0.0075 / (1 - 0.92) = 0.09375, so the
    // centre stays below 0.35 + 0.09375 and the quad top below 0.5375; the quad bottom
    // starts at 0.35 - 0.046875 = 0.303125, above the 0.15 interior floor.
    public static final int STEAM_SPAWN_PERIOD_TICKS = 10;
    public static final double STEAM_SPAWN_SPREAD_BLOCKS = 0.18;
    public static final double STEAM_SPAWN_HEIGHT_BLOCKS = 0.35;
    public static final double STEAM_RISE_SPEED_BLOCKS_PER_TICK = 0.0075;
    public static final double STEAM_MAX_SIDEWAYS_DRIFT_BLOCKS_PER_TICK = 0.002;

    public SalAmmoniacCondenserBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ACTIVE, false));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public boolean connectsDirectlyTo(BlockState state, Direction direction, BlockState neighbourState) {
        return direction == Direction.DOWN && neighbourState.getBlock() instanceof SalAmmoniacAccumulatorBlock;
    }

    @Override
    public Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return Set.of();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState belowState = context.getLevel().getBlockState(context.getClickedPos().below());
        Direction facing = belowState.getBlock() instanceof SalAmmoniacAccumulatorBlock
                ? belowState.getValue(SalAmmoniacAccumulatorBlock.FACING)
                : context.getHorizontalDirection().getOpposite();
        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(ACTIVE, false);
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
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.SAL_AMMONIAC_CONDENSER.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return (lvl, pos, blockState, be) -> {
                if (be instanceof SalAmmoniacCondenserBlockEntity condenser) {
                    condenser.advanceGasDrift();
                    // A few rising puffs while the gas is actually moving; nothing while paused
                    // or once the pool is just sitting there waiting for room in the accumulator.
                    if (condenser.isSeparating() && condenser.getProgressPerTick() > 0.0 && lvl.getGameTime() % STEAM_SPAWN_PERIOD_TICKS == 0) {
                        var random = lvl.getRandom();
                        lvl.addParticle(ParticleRegistry.STEAM_TYPE.get(),
                                pos.getX() + 0.5 + (random.nextDouble() - 0.5) * STEAM_SPAWN_SPREAD_BLOCKS,
                                pos.getY() + STEAM_SPAWN_HEIGHT_BLOCKS,
                                pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * STEAM_SPAWN_SPREAD_BLOCKS,
                                (random.nextDouble() - 0.5) * 2.0 * STEAM_MAX_SIDEWAYS_DRIFT_BLOCKS_PER_TICK,
                                STEAM_RISE_SPEED_BLOCKS_PER_TICK,
                                (random.nextDouble() - 0.5) * 2.0 * STEAM_MAX_SIDEWAYS_DRIFT_BLOCKS_PER_TICK);
                    }
                }
            };
        }
        return (lvl, pos, blockState, be) -> {
            if (!(be instanceof SalAmmoniacCondenserBlockEntity condenser)) {
                return;
            }
            if (!(lvl.getBlockEntity(pos.below()) instanceof SalAmmoniacAccumulatorBlockEntity accumulator)) {
                condenser.clearAll();
                if (blockState.getValue(ACTIVE)) {
                    lvl.setBlock(pos, blockState.setValue(ACTIVE, false), Block.UPDATE_CLIENTS);
                }
                return;
            }
            if (accumulator.getMasterAccumulator() == null) {
                condenser.freeze();
            } else {
                ApparatusNetwork scan = accumulator.getLastScan();
                if (scan == null || !scan.isComplete() || scan.hasMixedMachines()) {
                    condenser.freeze();
                }
            }
            if (condenser.isDraining()
                    && lvl.getGameTime() - condenser.getDrainStartTickForTicker() >= SalAmmoniacCondenserBlockEntity.DRAIN_TICKS) {
                condenser.clearSeparationAfterDrain();
            }
        };
    }
}
