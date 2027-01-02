// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pulley;

import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Pulley: a wheel attached to one free side of a {@link PulleyHost}. {@link #FACING} points from the pulley to its host.
 * A pulley also offers a socket on its back face (opposite {@link #FACING}), so a second pulley can be stacked on it and
 * both turn together. A stack holds at most two pulleys.
 * <p>
 * A pulley is a belt endpoint, not a part of the brass pipe network. It drops when its host is gone, and the belts at it
 * drop with it, see {@link BeltRules#breakAt}.
 */
public class PulleyBlock extends Block implements EntityBlock, PulleyHost {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    /**
     * Most pulleys in one stack: the pulley on the host and one pulley on its back.
     */
    public static final int MAX_STACK = 2;

    public PulleyBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /**
     * A pulley takes another pulley on its back face, opposite its host.
     */
    @Override
    public boolean allowsPulleyOn(BlockState state, Direction side) {
        return side == state.getValue(FACING).getOpposite();
    }

    /**
     * {@inheritDoc}
     * <p>
     * A front pulley that already sits on another pulley cannot take a second one, which limits a stack to
     * {@link #MAX_STACK} pulleys. Unloaded hosts are not judged.
     */
    @Override
    public boolean allowsPulleyOn(LevelReader level, BlockPos hostPos, BlockState state, Direction side) {
        if (!this.allowsPulleyOn(state, side)) {
            return false;
        }
        BlockPos ownHost = hostPos.relative(state.getValue(FACING));
        if (!level.hasChunkAt(ownHost)) {
            return true;
        }
        Block hostBlock = level.getBlockState(ownHost).getBlock();
        //an axle takes one pulley per end, never a stack behind it
        return !(hostBlock instanceof PulleyBlock) && !(hostBlock instanceof AxleBlock);
    }

    /**
     * A pulley stacked on this pulley serves the same motion machine as this pulley's own host.
     */
    @Override
    public @Nullable BlockPos motionMachineOf(LevelReader level, BlockPos hostPos, BlockState hostState) {
        BlockPos parentHost = hostPos.relative(hostState.getValue(FACING));
        if (!level.hasChunkAt(parentHost)) {
            return null;
        }
        BlockState parentState = level.getBlockState(parentHost);
        if (!(parentState.getBlock() instanceof PulleyHost host)) {
            return null;
        }
        return host.motionMachineOf(level, parentHost, parentState);
    }

    /**
     * The pulley goes on the clicked face of the host. Returns null (no placement) if the host does not allow it there.
     */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();
        Direction towardsHost = clickedFace.getOpposite();
        BlockPos hostPos = context.getClickedPos().relative(towardsHost);
        if (!context.getLevel().hasChunkAt(hostPos)) {
            return null;
        }
        BlockState hostState = context.getLevel().getBlockState(hostPos);
        if (!(hostState.getBlock() instanceof PulleyHost host)
                || !host.allowsPulleyOn(context.getLevel(), hostPos, hostState, clickedFace)) {
            return null;
        }
        return this.defaultBlockState().setValue(FACING, towardsHost);
    }

    /**
     * @return true if the host of this pulley still accepts it. Unloaded hosts are not judged.
     */
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction towardsHost = state.getValue(FACING);
        BlockPos hostPos = pos.relative(towardsHost);
        if (!level.hasChunkAt(hostPos)) {
            return true;
        }
        BlockState hostState = level.getBlockState(hostPos);
        return hostState.getBlock() instanceof PulleyHost host
                && host.allowsPulleyOn(level, hostPos, hostState, towardsHost.getOpposite());
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston) {
        if (!level.isClientSide() && !this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BeltRules.breakAt(level, pos);
    }

    /**
     * Held items are passed on to the item (e.g. drive belts), empty hands get the diagnostics.
     */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            PulleyDiagnostics.sendToPlayer(level, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Shapes per facing (the side the pulley's host is on). The wheel is a disc of 4.75 px radius and 6 px thickness, and it
     * tilts up to 90 degrees about the block centre, so the box is 11 px in every direction: 2.5 px in from each block edge
     * on all three axes. The mount is a 4 px post from the host face to that box. The model is hosted from NORTH unrotated.
     */
    private static final VoxelShape BOX = Block.box(2.5, 2.5, 2.5, 13.5, 13.5, 13.5);
    private static final VoxelShape SHAPE_NORTH = Shapes.or(BOX, Block.box(6, 6, 0, 10, 10, 2.5));
    private static final VoxelShape SHAPE_SOUTH = Shapes.or(BOX, Block.box(6, 6, 13.5, 10, 10, 16));
    private static final VoxelShape SHAPE_EAST = Shapes.or(BOX, Block.box(13.5, 6, 6, 16, 10, 10));
    private static final VoxelShape SHAPE_WEST = Shapes.or(BOX, Block.box(0, 6, 6, 2.5, 10, 10));
    private static final VoxelShape SHAPE_UP = Shapes.or(BOX, Block.box(6, 13.5, 6, 10, 16, 10));
    private static final VoxelShape SHAPE_DOWN = Shapes.or(BOX, Block.box(6, 0, 6, 10, 2.5, 10));

    private static VoxelShape shapeFor(BlockState state) {
        return switch (state.getValue(FACING)) {
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case EAST -> SHAPE_EAST;
            case WEST -> SHAPE_WEST;
            case UP -> SHAPE_UP;
            case DOWN -> SHAPE_DOWN;
        };
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    public @NotNull VoxelShape getCollisionShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.PULLEY.get().create(pos, state);
    }
}
