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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Brass pipe: joins the functional parts of an apparatus into one network.
 * <p>
 * Each pipe occupies one lane of its block (see {@link PipeLane}) and connects to neighbouring pipes whose
 * in-plane lane matches, and to {@link ApparatusBlock}s that have an anchor at that lane on the touching face.
 * <p>
 * Interaction:
 * <ul>
 *     <li>Placing against a face snaps the hit position to the 3x3 lane grid of that face.</li>
 *     <li>Sneak + right-click with an empty hand (or with a pipe) cycles the lane in the plane of the clicked face.</li>
 *     <li>Right-click with an empty hand shows the status of the network.</li>
 * </ul>
 */
public class BrassPipeBlock extends Block {

    public static final EnumProperty<PipeLaneOffset> OFFSET_X = EnumProperty.create("offset_x", PipeLaneOffset.class);
    public static final EnumProperty<PipeLaneOffset> OFFSET_Y = EnumProperty.create("offset_y", PipeLaneOffset.class);
    public static final EnumProperty<PipeLaneOffset> OFFSET_Z = EnumProperty.create("offset_z", PipeLaneOffset.class);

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
        //Booleans default to true and enums to their first value, so set every property explicitly.
        BlockState defaultState = this.defaultBlockState()
                .setValue(OFFSET_X, PipeLaneOffset.CENTER)
                .setValue(OFFSET_Y, PipeLaneOffset.CENTER)
                .setValue(OFFSET_Z, PipeLaneOffset.CENTER);
        for (BooleanProperty connection : CONNECTIONS.values()) {
            defaultState = defaultState.setValue(connection, false);
        }
        this.registerDefaultState(defaultState);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OFFSET_X, OFFSET_Y, OFFSET_Z,
                BlockStateProperties.DOWN, BlockStateProperties.UP,
                BlockStateProperties.NORTH, BlockStateProperties.SOUTH,
                BlockStateProperties.WEST, BlockStateProperties.EAST);
    }

    public static PipeLane laneOf(BlockState state) {
        return new PipeLane(state.getValue(OFFSET_X), state.getValue(OFFSET_Y), state.getValue(OFFSET_Z));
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
     * @return whether a pipe in the given lane connects across the face in the given direction to the neighbour.
     */
    public static boolean canConnect(PipeLane lane, Direction direction, BlockState neighbour) {
        Direction.Axis axis = direction.getAxis();
        PipeLane inPlane = lane.inPlane(axis);
        Block block = neighbour.getBlock();
        if (block instanceof BrassPipeBlock) {
            return inPlane.equals(laneOf(neighbour).inPlane(axis));
        }
        if (block instanceof ApparatusBlock apparatus) {
            return apparatus.getPipeAnchors(neighbour, direction.getOpposite()).contains(inPlane);
        }
        return false;
    }

    /**
     * Snaps a hit position on a face to the pipe lane it selects.
     * The component along the face normal is inherited from an in-line neighbouring pipe, or centred.
     */
    public static PipeLane placementLane(LevelReader level, BlockPos pos, Direction face, Vec3 localHit) {
        Direction.Axis normal = face.getAxis();
        PipeLane snapped = new PipeLane(
                PipeLaneOffset.snap(localHit.x),
                PipeLaneOffset.snap(localHit.y),
                PipeLaneOffset.snap(localHit.z));

        PipeLaneOffset inherited = PipeLaneOffset.CENTER;
        //the clicked block first, then the block on the far side of the new pipe
        BlockPos[] inLine = {pos.relative(face.getOpposite()), pos.relative(face)};
        for (BlockPos neighbour : inLine) {
            if (level.hasChunkAt(neighbour) && level.getBlockState(neighbour).getBlock() instanceof BrassPipeBlock) {
                inherited = laneOf(level.getBlockState(neighbour)).get(normal);
                break;
            }
        }
        return snapped.with(normal, inherited);
    }

    /**
     * @return the default state with the given lane and connections computed from the current neighbours.
     */
    private BlockState buildState(LevelReader level, BlockPos pos, PipeLane lane) {
        BlockState state = this.defaultBlockState()
                .setValue(OFFSET_X, lane.x())
                .setValue(OFFSET_Y, lane.y())
                .setValue(OFFSET_Z, lane.z());
        for (Direction direction : Direction.values()) {
            BlockPos neighbourPos = pos.relative(direction);
            boolean connected = level.hasChunkAt(neighbourPos) && canConnect(lane, direction, level.getBlockState(neighbourPos));
            state = state.setValue(CONNECTIONS.get(direction), connected);
        }
        return state;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Vec3 localHit = context.getClickLocation().subtract(Vec3.atLowerCornerOf(pos));
        PipeLane lane = placementLane(context.getLevel(), pos, context.getClickedFace(), localHit);
        return this.buildState(context.getLevel(), pos, lane);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        boolean connected = canConnect(laneOf(state), directionToNeighbour, neighbourState);
        BlockState updated = state.setValue(CONNECTIONS.get(directionToNeighbour), connected);
        if (updated != state) {
            ApparatusNetwork.onChanged(level, pos);
        }
        return updated;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BrassPipeGeometry.shape(state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) {
            //Placing with setBlock does not run getStateForPlacement, so compute the connections from the neighbours here.
            BlockState connected = this.buildState(level, pos, laneOf(state));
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
        if (player.isShiftKeyDown() && stack.is(this.asItem())) {
            return this.cycleLane(state, level, pos, hit.getDirection());
        }
        //Returning PASS (instead of TRY_WITH_EMPTY_HAND) keeps the item usable, e.g. to place another pipe on this one.
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            return this.cycleLane(state, level, pos, hit.getDirection());
        }
        if (!level.isClientSide()) {
            ApparatusDiagnostics.sendToPlayer(level, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Moves the pipe to the next of the nine lanes in the plane of the given face and recomputes its connections.
     */
    private InteractionResult cycleLane(BlockState state, Level level, BlockPos pos, Direction face) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        Direction.Axis[] axes = PipeLane.inPlaneAxes(face.getAxis());
        PipeLane lane = laneOf(state);
        int next = (lane.get(axes[0]).ordinal() * 3 + lane.get(axes[1]).ordinal() + 1) % 9;
        PipeLane nextLane = lane
                .with(axes[0], PipeLaneOffset.values()[next / 3])
                .with(axes[1], PipeLaneOffset.values()[next % 3]);

        level.setBlock(pos, this.buildState(level, pos, nextLane), Block.UPDATE_ALL);
        return InteractionResult.SUCCESS;
    }
}
