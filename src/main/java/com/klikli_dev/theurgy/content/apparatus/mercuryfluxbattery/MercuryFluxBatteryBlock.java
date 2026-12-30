// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideMode;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverHost;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlock;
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
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A mercury flux battery block: a tall, narrow tank and the new bank-forming flux store. It stores its own share,
 * merges with face-adjacent batteries into a bank of any shape, has configurable side modes, redstone disabling,
 * light steps and an apparatus role.
 * <p>
 * The six boolean block state properties {@link #UP}, {@link #DOWN}, {@link #NORTH}, {@link #SOUTH}, {@link #EAST}
 * and {@link #WEST} mark direct battery neighbours for the baked multipart model. They are independent of the light
 * level steps and of the bank size limit: an oversized component still shows visual links between touching
 * batteries, while each block behaves as a single-block bank. Both sides of a shared face always compute the same
 * value from the same neighbour block state.
 * <p>
 * The legacy single-block {@code mercury_capacitor} is not an apparatus block and never links or exchanges flux with
 * a battery.
 */
public class MercuryFluxBatteryBlock extends Block implements EntityBlock, ApparatusBlock, MercuryFluxReceiverHost {

    public static final BooleanProperty ENABLED = BlockStateProperties.ENABLED;
    /**
     * 0..3; mapped to block light 0, 5, 10, 15 in the block properties registered in BlockRegistry.
     */
    public static final IntegerProperty LIGHT_LEVEL = IntegerProperty.create("light_level", 0, MercuryFluxBatteryBlockEntity.LIGHT_STEPS - 1);

    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;

    public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = Map.of(
            Direction.UP, UP,
            Direction.DOWN, DOWN,
            Direction.NORTH, NORTH,
            Direction.SOUTH, SOUTH,
            Direction.EAST, EAST,
            Direction.WEST, WEST
    );

    /**
     * 14 px wide, full block height: stacked batteries have no gap and the outline matches the collision shape.
     */
    public static final VoxelShape SHAPE = Shapes.box(1.0 / 16.0, 0.0, 1.0 / 16.0, 15.0 / 16.0, 1.0, 15.0 / 16.0);

    public MercuryFluxBatteryBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(ENABLED, true)
                .setValue(LIGHT_LEVEL, 0)
                .setValue(UP, false)
                .setValue(DOWN, false)
                .setValue(NORTH, false)
                .setValue(SOUTH, false)
                .setValue(EAST, false)
                .setValue(WEST, false));
    }

    @Override
    public boolean acceptsFluxReceiver(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
        if (state.getValue(PROPERTY_BY_DIRECTION.get(side))) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof MercuryFluxBatteryBlockEntity battery)) {
            return false;
        }
        if (battery.isInternalFace(side) || battery.isCapacitorIsolatedFace(side)) {
            return false;
        }
        SideMode mode = battery.getSideMode(side);
        return mode == SideMode.INPUT || mode == SideMode.BOTH;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /**
     * The jar is narrower than a full block, but its base and cap still support attachments on every face, so
     * emitters and relays can stand on a battery and connectors can attach to its side.
     */
    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    @Override
    public boolean connectsDirectlyTo(BlockState state, Direction direction, BlockState neighbourState) {
        return neighbourState.getBlock() instanceof MercuryFluxBatteryBlock
                || neighbourState.getBlock() instanceof ExcitationCoilBlock;
    }

    /**
     * Every connected face gets a pipe flange that reaches the block boundary, so brass pipes and side-touching
     * excitation coils end flush against it instead of reaching into the jar.
     */
    @Override
    public double getPipeInset(BlockState state, Direction face) {
        return 0.0;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        // The battery has no item interaction
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            ApparatusDiagnostics.sendToPlayer(level, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState().setValue(ENABLED, true).setValue(LIGHT_LEVEL, 0);
        return this.withConnections(state, context.getLevel(), context.getClickedPos());
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, orientation, isMoving);
        invalidateRenderCache(level, pos);
        if (level.isClientSide() && level.getBlockEntity(pos) instanceof MercuryFluxBatteryBlockEntity battery
                && battery.hasClientConnectionsChanged(level, pos, state)) {
            // The face parts are chosen by the dynamic model from the neighbours, so the chunk has to be meshed again.
            level.setBlocksDirty(pos, state, state);
        }
        this.checkPoweredState(level, pos, state, Block.UPDATE_INVISIBLE);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (!oldState.is(state.getBlock())) {
            this.checkPoweredState(level, pos, state, Block.UPDATE_CLIENTS);
            ApparatusNetwork.onChanged(level, pos);
            MercuryFluxBatteryBank.invalidateAround(level, pos);
            // Read the state back: checkPoweredState() may have disabled this block if it is powered.
            BlockState current = level.getBlockState(pos);
            BlockState withConnections = this.withConnections(current, level, pos);
            if (withConnections != current) {
                // Updates our state and tells neighbours to update their shared face in updateShape().
                level.setBlock(pos, withConnections, Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        ApparatusNetwork.onChanged(level, pos);
        MercuryFluxBatteryBank.invalidateAround(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction directionToNeighbour, BlockPos neighbourPos,
                                     BlockState neighbourState, RandomSource random) {
        BlockState base = super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
        return base.setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour), connectsTo(neighbourState));
    }

    private boolean connectsTo(BlockState neighbourState) {
        return neighbourState.getBlock() instanceof MercuryFluxBatteryBlock;
    }

    private BlockState withConnections(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState result = state;
        for (Direction direction : Direction.values()) {
            BlockPos neighbour = pos.relative(direction);
            boolean connected = level instanceof LevelReader levelReader && levelReader.hasChunkAt(neighbour)
                    ? this.connectsTo(levelReader.getBlockState(neighbour))
                    : false;
            result = result.setValue(PROPERTY_BY_DIRECTION.get(direction), connected);
        }
        return result;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState result = state;
        for (Direction oldDirection : Direction.values()) {
            result = result.setValue(
                    PROPERTY_BY_DIRECTION.get(rotation.rotate(oldDirection)),
                    state.getValue(PROPERTY_BY_DIRECTION.get(oldDirection))
            );
        }
        return result;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState result = state;
        for (Direction oldDirection : Direction.values()) {
            result = result.setValue(
                    PROPERTY_BY_DIRECTION.get(mirror.mirror(oldDirection)),
                    state.getValue(PROPERTY_BY_DIRECTION.get(oldDirection))
            );
        }
        return result;
    }

    private static void invalidateRenderCache(Level level, BlockPos pos) {
        if (level.hasChunkAt(pos)
                && level.getBlockEntity(pos) instanceof MercuryFluxBatteryBlockEntity battery) {
            battery.invalidateRenderCache();
        }
    }

    private void checkPoweredState(Level level, BlockPos pos, BlockState state, int flags) {
        boolean enabled = !level.hasNeighborSignal(pos);
        if (enabled != state.getValue(ENABLED)) {
            level.setBlock(pos, state.setValue(ENABLED, enabled), flags);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ENABLED, LIGHT_LEVEL, UP, DOWN, NORTH, SOUTH, EAST, WEST);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.MERCURY_FLUX_BATTERY.get().create(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return (lvl, pos, blockState, t) -> {
                if (t instanceof MercuryFluxBatteryBlockEntity blockEntity) {
                    blockEntity.tickClient();
                }
            };
        }
        return (lvl, pos, blockState, t) -> {
            if (t instanceof MercuryFluxBatteryBlockEntity blockEntity) {
                blockEntity.tickServer();
            }
        };
    }
}
