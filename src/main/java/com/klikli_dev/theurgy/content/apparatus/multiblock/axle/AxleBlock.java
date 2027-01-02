// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.axle;

import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belts;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.relay.MotionRelayBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyHost;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Axle: a shaft on a wooden holder that joins two pulleys, so motion passes from one drive belt to another without a
 * gearbox. The holder sits on the floor, a wall or the ceiling and the axle runs along one of the two axes parallel to
 * that surface. Only its two ends are open: pulleys attach there, and other axles or gearboxes connect there when both
 * sides are open towards each other. The supporting block is only support, never a motion machine.
 */
public class AxleBlock extends Block implements EntityBlock, PulleyHost, MotionRelayBlock {

    /**
     * Direction from the axle to the block that carries its holder.
     */
    public static final EnumProperty<Direction> SURFACE = EnumProperty.create("surface", Direction.class);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    private static final List<AABB> BASE_BOXES = List.of(
            new AABB(5.5, 0, 3, 10.5, 2.5, 13),
            new AABB(5.9, 2.5, 3.4, 10.1, 10.1, 12.6),
            new AABB(6.3, 6.3, 0, 9.7, 9.7, 16)
    );

    private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    public AxleBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(SURFACE, Direction.DOWN)
                .setValue(AXIS, Direction.Axis.Z));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SURFACE, AXIS);
    }

    @Override
    public int openFaceMask(BlockState state) {
        Direction.Axis axis = state.getValue(AXIS);
        return MotionRelayBlock.bit(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE))
                | MotionRelayBlock.bit(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE));
    }

    /**
     * Pulleys attach only at the two ends of the axle.
     */
    @Override
    public boolean allowsPulleyOn(BlockState state, Direction side) {
        return side.getAxis() == state.getValue(AXIS);
    }

    public static List<Direction.Axis> possibleAxes(Direction surface) {
        Direction.Axis normal = surface.getAxis();
        List<Direction.Axis> axes = new ArrayList<>(2);
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (axis != normal) {
                axes.add(axis);
            }
        }
        return axes;
    }

    private static Direction.Axis defaultAxis(Direction surface) {
        if (surface.getAxis().isHorizontal()) {
            return surface.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        }
        return Direction.Axis.Z;
    }

    private static Direction.Axis otherAxis(BlockState state) {
        List<Direction.Axis> axes = possibleAxes(state.getValue(SURFACE));
        return axes.get(0) == state.getValue(AXIS) ? axes.get(1) : axes.get(0);
    }

    private static boolean hasSupport(LevelReader level, BlockPos pos, Direction surface) {
        BlockPos supportPos = pos.relative(surface);
        if (!level.hasChunkAt(supportPos)) {
            return true;
        }
        BlockState support = level.getBlockState(supportPos);
        return support.isFaceSturdy(level, supportPos, surface.getOpposite());
    }

    private static Direction.Axis initialAxis(LevelReader level, BlockPos pos, Direction surface, @Nullable Player player) {
        List<Direction.Axis> candidates = possibleAxes(surface);
        //a pulley next to the new axle first, then an axle in line, then a gearbox
        for (Direction.Axis axis : candidates) {
            for (Direction side : sidesOf(axis)) {
                BlockPos neighbour = pos.relative(side);
                if (level.hasChunkAt(neighbour) && level.getBlockState(neighbour).getBlock() instanceof PulleyBlock) {
                    return axis;
                }
            }
        }
        for (Direction.Axis axis : candidates) {
            for (Direction side : sidesOf(axis)) {
                BlockPos neighbour = pos.relative(side);
                if (level.hasChunkAt(neighbour)) {
                    BlockState state = level.getBlockState(neighbour);
                    if (state.getBlock() instanceof AxleBlock && state.getValue(AXIS) == axis) {
                        return axis;
                    }
                }
            }
        }
        for (Direction.Axis axis : candidates) {
            for (Direction side : sidesOf(axis)) {
                BlockPos neighbour = pos.relative(side);
                if (level.hasChunkAt(neighbour) && level.getBlockState(neighbour).getBlock() instanceof GearboxBlock) {
                    return axis;
                }
            }
        }
        if (player == null) {
            return defaultAxis(surface);
        }
        Vec3 look = player.getLookAngle();
        Direction.Axis best = defaultAxis(surface);
        double bestScore = 1e-3;
        for (Direction.Axis axis : candidates) {
            Direction direction = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
            Vec3 unit = Vec3.atLowerCornerOf(direction.getUnitVec3i());
            double score = Math.abs(look.dot(unit));
            if (score > bestScore) {
                bestScore = score;
                best = axis;
            }
        }
        return best;
    }

    private static Direction[] sidesOf(Direction.Axis axis) {
        return new Direction[]{
                Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE),
                Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE)
        };
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();
        Direction surface = clickedFace.getOpposite();
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (!level.hasChunkAt(pos.relative(surface)) || !hasSupport(level, pos, surface)) {
            return null;
        }
        Direction.Axis axis = initialAxis(level, pos, surface, context.getPlayer());
        return this.defaultBlockState()
                .setValue(SURFACE, surface)
                .setValue(AXIS, axis);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return hasSupport(level, pos, state.getValue(SURFACE));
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
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel serverLevel) {
            Belts.get(serverLevel).addRelay(pos, openFaceMask(state));
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        Belts.get(level).removeRelay(pos);
        for (Direction side : Direction.values()) {
            if (side.getAxis() != state.getValue(AXIS)) {
                continue;
            }
            BlockPos neighbour = pos.relative(side);
            if (level.hasChunkAt(neighbour)) {
                BlockState pulley = level.getBlockState(neighbour);
                if (pulley.getBlock() instanceof PulleyBlock && pulley.getValue(PulleyBlock.FACING) == side.getOpposite()) {
                    level.destroyBlock(neighbour, true);
                }
            }
        }
    }

    /**
     * Held items are passed on to the item (a pulley places itself, a drive belt gets its hint), empty hands turn the axle
     * or show its diagnostics.
     */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            if (player.isShiftKeyDown()) {
                PulleyDiagnostics.sendToPlayer(level, pos, player);
                return InteractionResult.SUCCESS;
            }
            if (hasPulleyAttached(level, pos, state)) {
                player.sendOverlayMessage(Component.translatable("theurgy.axle.pulley_attached"));
                return InteractionResult.SUCCESS;
            }
            BlockState turned = state.setValue(AXIS, otherAxis(state));
            level.setBlock(pos, turned, Block.UPDATE_ALL);
            if (level instanceof ServerLevel serverLevel) {
                Belts.get(serverLevel).addRelay(pos, openFaceMask(turned));
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean hasPulleyAttached(Level level, BlockPos pos, BlockState state) {
        for (Direction side : sidesOf(state.getValue(AXIS))) {
            BlockPos neighbour = pos.relative(side);
            if (!level.hasChunkAt(neighbour)) {
                continue;
            }
            BlockState neighbourState = level.getBlockState(neighbour);
            if (neighbourState.getBlock() instanceof PulleyBlock
                    && neighbourState.getValue(PulleyBlock.FACING) == side.getOpposite()) {
                return true;
            }
        }
        return false;
    }

    private static VoxelShape shapeFor(BlockState state) {
        Direction surface = state.getValue(SURFACE);
        Direction.Axis axis = state.getValue(AXIS);
        Quaternionf rotation = AxlePose.rotation(surface, axis);
        VoxelShape shape = Shapes.empty();
        for (AABB box : BASE_BOXES) {
            shape = Shapes.or(shape, rotateBox(box, rotation));
        }
        return shape.optimize();
    }

    private static VoxelShape rotateBox(AABB box, Quaternionf rotation) {
        Vector3f center = new Vector3f(8, 8, 8);
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        double[] xs = {box.minX, box.maxX};
        double[] ys = {box.minY, box.maxY};
        double[] zs = {box.minZ, box.maxZ};
        for (double x : xs) {
            for (double y : ys) {
                for (double z : zs) {
                    Vector3f point = new Vector3f((float) x, (float) y, (float) z).sub(center);
                    rotation.transform(point);
                    point.add(center);
                    minX = Math.min(minX, point.x);
                    minY = Math.min(minY, point.y);
                    minZ = Math.min(minZ, point.z);
                    maxX = Math.max(maxX, point.x);
                    maxY = Math.max(maxY, point.y);
                    maxZ = Math.max(maxZ, point.z);
                }
            }
        }
        return Block.box(minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPES.computeIfAbsent(state, AxleBlock::shapeFor);
    }

    @Override
    public @NotNull VoxelShape getCollisionShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return this.getShape(state, level, pos, context);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.AXLE.get().create(pos, state);
    }
}
