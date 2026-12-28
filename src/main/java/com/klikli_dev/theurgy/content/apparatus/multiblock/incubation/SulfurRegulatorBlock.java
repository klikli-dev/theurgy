// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.ApparatusPipe;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeGeometry;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Sulfur regulator for the incubation multiblock: a pipe-mounted dial plate that selects one sulfur
 * aspect and its part count (1..4) without storing any items. Connects as a pipe on all five faces
 * except its front dial face.
 */
public class SulfurRegulatorBlock extends Block implements EntityBlock, ApparatusBlock, ApparatusPipe {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    /** Distance from the block center to the front surface of the plate; everything beyond it is part of the dial. */
    private static final double PLATE_FRONT_OFFSET = 6.0 / 16.0;

    // North-facing front assembly in block pixels (0..16):
    // plate z=2..4, scale/pips z=1.6..2.0, rotating hand z=1.0..1.58, fixed sign x/y=5.5..10.5 z=0.4..1.0.
    private static final VoxelShape PLATE_NORTH = Shapes.or(
            Block.box(0, 0, 2, 16, 16, 4),
            Block.box(1, 1, 1.6, 15, 15, 2.0),
            Block.box(3, 3, 1.0, 13, 13, 1.58),
            Block.box(5.5, 5.5, 0.4, 10.5, 10.5, 1.0)
    );
    private static final VoxelShape PLATE_SOUTH = Shapes.or(
            Block.box(0, 0, 12, 16, 16, 14),
            Block.box(1, 1, 14.0, 15, 15, 14.4),
            Block.box(3, 3, 14.42, 13, 13, 15.0),
            Block.box(5.5, 5.5, 15.0, 10.5, 10.5, 15.6)
    );
    private static final VoxelShape PLATE_WEST = Shapes.or(
            Block.box(2, 0, 0, 4, 16, 16),
            Block.box(1.6, 1, 1, 2.0, 15, 15),
            Block.box(1.0, 3, 3, 1.58, 13, 13),
            Block.box(0.4, 5.5, 5.5, 1.0, 10.5, 10.5)
    );
    private static final VoxelShape PLATE_EAST = Shapes.or(
            Block.box(12, 0, 0, 14, 16, 16),
            Block.box(14.0, 1, 1, 14.4, 15, 15),
            Block.box(14.42, 3, 3, 15.0, 13, 13),
            Block.box(15.0, 5.5, 5.5, 15.6, 10.5, 10.5)
    );

    public SulfurRegulatorBlock(Properties properties) {
        super(properties);
        BlockState defaultState = this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ACTIVE, false);
        this.registerDefaultState(ApparatusPipe.withNoConnections(defaultState));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
        ApparatusPipe.addConnectionProperties(builder);
    }

    @Override
    public boolean canConnectOnFace(BlockState state, Direction direction) {
        return direction != state.getValue(FACING);
    }

    @Override
    public boolean requiresPipeConnection() {
        return false;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
        return ApparatusPipe.computeConnections(state, context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        boolean connected = ApparatusPipe.canConnect(state, directionToNeighbour, neighbourState);
        BlockState updated = state.setValue(ApparatusPipe.CONNECTIONS.get(directionToNeighbour), connected);
        if (updated != state) {
            ApparatusNetwork.onChanged(level, pos);
        }
        return updated;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape plate = switch (state.getValue(FACING)) {
            case NORTH -> PLATE_NORTH;
            case SOUTH -> PLATE_SOUTH;
            case WEST -> PLATE_WEST;
            case EAST -> PLATE_EAST;
            default -> PLATE_NORTH;
        };
        return Shapes.or(plate, BrassPipeGeometry.shape(level, pos, state));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this) || oldState.getValue(FACING) != state.getValue(FACING)) {
            // Placing with setBlock, replacing a pipe, or rotating facing recomputes connections from neighbours.
            BlockState connected = ApparatusPipe.computeConnections(state, level, pos);
            if (!connected.equals(state)) {
                level.setBlock(pos, connected, Block.UPDATE_ALL);
            }
            ApparatusNetwork.onChanged(level, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        ApparatusNetwork.onChanged(level, pos);
    }

    /**
     * Returns true if {@code hit} is anywhere on the front of the block. The scale, hand and sign stand out
     * from the plate, so a hit on their narrow side faces counts as the front as well.
     */
    public static boolean isFrontHit(BlockState state, BlockPos pos, BlockHitResult hit) {
        Direction facing = state.getValue(FACING);
        if (hit.getDirection() == facing) {
            return true;
        }
        Vec3 fromCenter = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        double towardsFront = fromCenter.x * facing.getStepX() + fromCenter.z * facing.getStepZ();
        return towardsFront > PLATE_FRONT_OFFSET + 1.0E-4;
    }

    private InteractionResult stepDial(Level level, BlockPos pos, SulfurRegulatorBlockEntity regulator) {
        if (!level.isClientSide()) {
            regulator.cycleDial();
            level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F,
                    0.9F + 0.1F * regulator.getDial());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!(level.getBlockEntity(pos) instanceof SulfurRegulatorBlockEntity regulator)) {
            return InteractionResult.PASS;
        }
        Optional<SulfurAspect> sulfur = PrincipleLookup.sulfurOf(stack);
        if (sulfur.isPresent()) {
            SulfurAspect incoming = sulfur.get();
            if (!level.isClientSide() && regulator.getAspect() != incoming) {
                regulator.setAspect(incoming);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5F, 1.15F);
            }
            return InteractionResult.SUCCESS;
        }
        if (isFrontHit(state, pos, hit)) {
            return this.stepDial(level, pos, regulator);
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SulfurRegulatorBlockEntity regulator)) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            if (regulator.getAspect() != null) {
                if (!level.isClientSide()) {
                    regulator.setAspect(null);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.5F, 0.9F);
                }
                return InteractionResult.SUCCESS;
            }
            if (!level.isClientSide()) {
                ApparatusDiagnostics.sendToPlayer(level, pos, player);
            }
            return InteractionResult.SUCCESS;
        }
        if (isFrontHit(state, pos, hit)) {
            return this.stepDial(level, pos, regulator);
        }
        if (!level.isClientSide()) {
            ApparatusDiagnostics.sendToPlayer(level, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.SULFUR_REGULATOR.get().create(pos, state);
    }
}
