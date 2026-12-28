// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.boiler;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.client.ApparatusWorkingSound;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.ParticleRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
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
 * Boiler: turns water into steam while its heater below is burning. Right-clicking with an empty hand shows the
 * network diagnostics.
 */
public class BoilerBlock extends Block implements EntityBlock, ApparatusBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /**
     * True while the boiler heats. Selects the active model.
     */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    /** Spawn one small steam wisp this often; 3 ticks keeps ~7 wisps alive given the 22 tick lifetime. */
    public static final int STEAM_SPAWN_PERIOD_TICKS = 3;
    public static final double STEAM_SPAWN_SPREAD_BLOCKS = 0.20;
    public static final double STEAM_SPAWN_HEIGHT_BLOCKS = 1.04;
    public static final double STEAM_RISE_SPEED_BLOCKS_PER_TICK = 0.012;
    public static final double STEAM_MAX_SIDEWAYS_DRIFT_BLOCKS_PER_TICK = 0.0025;

    public BoilerBlock(Properties properties) {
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
        return (direction == Direction.DOWN && neighbourState.getBlock() instanceof AbstractHeaterBlock)
                || (direction == Direction.UP && neighbourState.getBlock() instanceof WaterBathHost);
    }

    @Override
    public boolean requiresPipeConnection() {
        return true;
    }

    @Override
    public Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return switch (localFace) {
            case UP -> Set.of(PipeLane.onFace(localFace, 0, 0));
            case EAST, WEST, SOUTH -> Set.of(PipeLane.onFace(localFace, 0, -4));
            default -> Set.of();
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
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
        return BlockEntityRegistry.BOILER.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide()) {
            return (lvl, pos, blockState, be) -> {
                if (be instanceof BoilerBlockEntity boiler) {
                    boiler.serverTick();
                }
            };
        }
        return (lvl, pos, blockState, be) -> {
            if (blockState.getValue(ACTIVE)) {
                if (lvl instanceof ClientLevel clientLevel) {
                    ApparatusWorkingSound.ensurePlaying(
                            clientLevel,
                            pos,
                            SoundRegistry.APPARATUS_BOILER_WORK.get(),
                            () -> clientLevel.getBlockState(pos).is(this) && clientLevel.getBlockState(pos).getValue(ACTIVE)
                    );
                }
                var random = lvl.getRandom();
                // Steam only: boiling water does not make dark smoke (the heater below is a
                // separate block and has no smoke particles of its own).
                if (lvl.getGameTime() % STEAM_SPAWN_PERIOD_TICKS == 0) {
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
}
