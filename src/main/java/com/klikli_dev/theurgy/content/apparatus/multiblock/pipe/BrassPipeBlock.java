// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pipe;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Brass pipe: joins the functional parts of an apparatus into one network.
 * <p>
 * Every pipe's main body sits at the centre of its block, so any two adjacent pipes connect regardless of which
 * apparatus ports they attach to. When adjacent to an {@link ApparatusBlock} with a port anchor on the touching face,
 * the pipe connects and dynamically routes its arm to the exact port offset.
 */
public class BrassPipeBlock extends Block implements EntityBlock {

    public static final Map<Direction, BooleanProperty> CONNECTIONS = Map.of(
            Direction.DOWN, BlockStateProperties.DOWN,
            Direction.UP, BlockStateProperties.UP,
            Direction.NORTH, BlockStateProperties.NORTH,
            Direction.SOUTH, BlockStateProperties.SOUTH,
            Direction.WEST, BlockStateProperties.WEST,
            Direction.EAST, BlockStateProperties.EAST
    );

    public BrassPipeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState defaultState = this.defaultBlockState();
        for (BooleanProperty connection : CONNECTIONS.values()) {
            defaultState = defaultState.setValue(connection, false);
        }
        this.registerDefaultState(defaultState);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(
                BlockStateProperties.DOWN, BlockStateProperties.UP,
                BlockStateProperties.NORTH, BlockStateProperties.SOUTH,
                BlockStateProperties.WEST, BlockStateProperties.EAST);
    }

    public static boolean isConnected(BlockState state, Direction direction) {
        return state.getValue(CONNECTIONS.get(direction));
    }

    /**
     * @return bit mask of connected directions, bit i is set for the direction with ordinal i
     */
    public static int connectionMask(BlockState state) {
        int mask = 0;
        for (Direction direction : Direction.values()) {
            if (isConnected(state, direction)) {
                mask |= 1 << direction.ordinal();
            }
        }
        return mask;
    }

    /**
     * @return whether a pipe connects across the face in the given direction to the neighbour.
     */
    public static boolean canConnect(Direction direction, BlockState neighbour) {
        Block block = neighbour.getBlock();
        if (block instanceof BrassPipeBlock) {
            return true;
        }
        if (block instanceof ApparatusBlock apparatus) {
            return !apparatus.getPipeAnchors(neighbour, direction.getOpposite()).isEmpty();
        }
        return false;
    }

    /**
     * @return the default state with connections computed from the current neighbours.
     */
    private BlockState buildState(LevelReader level, BlockPos pos) {
        BlockState state = this.defaultBlockState();
        for (Direction direction : Direction.values()) {
            BlockPos neighbourPos = pos.relative(direction);
            boolean connected = level.hasChunkAt(neighbourPos) && canConnect(direction, level.getBlockState(neighbourPos));
            state = state.setValue(CONNECTIONS.get(direction), connected);
        }
        return state;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.buildState(context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        boolean connected = canConnect(directionToNeighbour, neighbourState);
        BlockState updated = state.setValue(CONNECTIONS.get(directionToNeighbour), connected);
        if (updated != state) {
            ApparatusNetwork.onChanged(level, pos);
        }
        return updated;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BrassPipeGeometry.shape(level, pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BrassPipeBlockEntity(pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) {
            //Placing with setBlock does not run getStateForPlacement, so compute the connections from the neighbours here.
            BlockState connected = this.buildState(level, pos);
            if (!connected.equals(state)) {
                level.setBlock(pos, connected, Block.UPDATE_CLIENTS);
            }
            ApparatusNetwork.onChanged(level, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        ApparatusNetwork.onChanged(level, pos);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        // Returning PASS keeps held items usable (e.g. placing another pipe on this one) instead of showing diagnostics.
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            ApparatusDiagnostics.sendToPlayer(level, pos, player);
        }
        return InteractionResult.SUCCESS;
    }
}
