// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.ApparatusPipe;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TriState;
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
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shared base block for the incubation multiblock's pipe-mounted principle controls: the salt selector, the mercury
 * selector and the sulfur regulator. They only select a principle type without storing any items. Connects as a pipe
 * on all five faces except the front face.
 */
public abstract class RegulatorBlock extends Block implements EntityBlock, ApparatusBlock, ApparatusPipe {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    /** Sulfur regulator front offset: everything beyond 6 px from the block center is part of the front plate. */
    private static final double SULFUR_PLATE_FRONT_OFFSET = 6.0 / 16.0;
    /** Selector front offset: its frame front zone starts 4 px from the block center. */
    private static final double SELECTOR_PLATE_FRONT_OFFSET = 4.0 / 16.0;

    // Sulfur regulator, north-facing in block pixels (0..16):
    // plate z=2..4, scale/pips z=1.6..2.0, rotating hand z=1.0..1.58, fixed sign x/y=5.5..10.5 z=0.4..1.0.
    private static final VoxelShape SULFUR_PLATE_NORTH = Shapes.or(
            Block.box(0, 0, 2, 16, 16, 4),
            Block.box(1, 1, 1.6, 15, 15, 2.0),
            Block.box(3, 3, 1.0, 13, 13, 1.58),
            Block.box(5.5, 5.5, 0.4, 10.5, 10.5, 1.0)
    );
    private static final VoxelShape SULFUR_PLATE_SOUTH = Shapes.or(
            Block.box(0, 0, 12, 16, 16, 14),
            Block.box(1, 1, 14.0, 15, 15, 14.4),
            Block.box(3, 3, 14.42, 13, 13, 15.0),
            Block.box(5.5, 5.5, 15.0, 10.5, 10.5, 15.6)
    );
    private static final VoxelShape SULFUR_PLATE_WEST = Shapes.or(
            Block.box(2, 0, 0, 4, 16, 16),
            Block.box(1.6, 1, 1, 2.0, 15, 15),
            Block.box(1.0, 3, 3, 1.58, 13, 13),
            Block.box(0.4, 5.5, 5.5, 1.0, 10.5, 10.5)
    );
    private static final VoxelShape SULFUR_PLATE_EAST = Shapes.or(
            Block.box(12, 0, 0, 14, 16, 16),
            Block.box(14.0, 1, 1, 14.4, 15, 15),
            Block.box(14.42, 3, 3, 15.0, 13, 13),
            Block.box(15.0, 5.5, 5.5, 15.6, 10.5, 10.5)
    );

    // Selector, north-facing in block pixels (0..16): frame z=2.9..4, mount z=4..5, mount collar z=5..6.
    private static final VoxelShape SELECTOR_PLATE_NORTH = Shapes.or(
            Block.box(4, 4, 2.9, 12, 12, 4),
            Block.box(4.5, 4.5, 4, 11.5, 11.5, 5),
            Block.box(5.4, 5.4, 5, 10.6, 10.6, 6)
    );
    private static final VoxelShape SELECTOR_PLATE_SOUTH = Shapes.or(
            Block.box(4, 4, 12, 12, 12, 13.1),
            Block.box(4.5, 4.5, 11, 11.5, 11.5, 12),
            Block.box(5.4, 5.4, 10, 10.6, 10.6, 11)
    );
    private static final VoxelShape SELECTOR_PLATE_WEST = Shapes.or(
            Block.box(2.9, 4, 4, 4, 12, 12),
            Block.box(4, 4.5, 4.5, 5, 11.5, 11.5),
            Block.box(5, 5.4, 5.4, 6, 10.6, 10.6)
    );
    private static final VoxelShape SELECTOR_PLATE_EAST = Shapes.or(
            Block.box(12, 4, 4, 13.1, 12, 12),
            Block.box(11, 4.5, 4.5, 12, 11.5, 11.5),
            Block.box(10, 5.4, 5.4, 11, 10.6, 10.6)
    );

    protected RegulatorBlock(Properties properties) {
        super(properties);
        BlockState defaultState = this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ACTIVE, false);
        this.registerDefaultState(ApparatusPipe.withNoConnections(defaultState));
    }

    /**
     * Translation key prefix for the control hints shown in the crosshair HUD (without the hint suffixes).
     */
    public abstract String hudHintPrefix();

    /**
     * Hint suffixes under {@link #hudHintPrefix()} shown in the HUD, in order. A {@code ".debug"} hint is appended by
     * the HUD when it is appropriate.
     */
    public abstract List<String> hudHintSuffixes();

    /**
     * By default, sneak-right-click with an item in hand bypasses the block interaction. The regulators ignore the held
     * item, so force block interaction to let sneak-right-click clear the setting with any item in hand.
     */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        var player = event.getEntity();
        if (player != null && player.isShiftKeyDown()
                && !event.getItemStack().isEmpty()
                && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof RegulatorBlock) {
            event.setUseBlock(TriState.TRUE);
        }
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

    /** Whether this block uses the selector plate shape instead of the sulfur regulator plate shape. */
    protected boolean usesSelectorShape() {
        return false;
    }

    private VoxelShape plateFor(Direction facing) {
        if (this.usesSelectorShape()) {
            return switch (facing) {
                case NORTH -> SELECTOR_PLATE_NORTH;
                case SOUTH -> SELECTOR_PLATE_SOUTH;
                case WEST -> SELECTOR_PLATE_WEST;
                case EAST -> SELECTOR_PLATE_EAST;
                default -> SELECTOR_PLATE_NORTH;
            };
        }
        return switch (facing) {
            case NORTH -> SULFUR_PLATE_NORTH;
            case SOUTH -> SULFUR_PLATE_SOUTH;
            case WEST -> SULFUR_PLATE_WEST;
            case EAST -> SULFUR_PLATE_EAST;
            default -> SULFUR_PLATE_NORTH;
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.or(this.plateFor(state.getValue(FACING)), BrassPipeGeometry.shape(level, pos, state));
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

    private double plateFrontOffset() {
        return this.usesSelectorShape() ? SELECTOR_PLATE_FRONT_OFFSET : SULFUR_PLATE_FRONT_OFFSET;
    }

    /**
     * Returns true if {@code hit} is anywhere on the front of the block. The frame stands out from the pipe hub, so a
     * hit on its narrow side faces counts as the front as well.
     */
    public boolean isFrontHit(BlockState state, BlockPos pos, BlockHitResult hit) {
        Direction facing = state.getValue(FACING);
        if (hit.getDirection() == facing) {
            return true;
        }
        Vec3 fromCenter = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        double towardsFront = fromCenter.x * facing.getStepX() + fromCenter.z * facing.getStepZ();
        return towardsFront > this.plateFrontOffset() + 1.0E-4;
    }

    protected InteractionResult stepDial(Level level, BlockPos pos, SulfurRegulatorBlockEntity regulator) {
        if (!level.isClientSide()) {
            regulator.cycleDial();
            level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F,
                    0.9F + 0.1F * regulator.getDial());
        }
        return InteractionResult.SUCCESS;
    }

    protected InteractionResult cycleType(Level level, BlockPos pos, RegulatorBlockEntity<?> regulator) {
        if (!level.isClientSide()) {
            regulator.cycleType();
            level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Handles a normal (non-sneaking) click on the control. The held item is ignored.
     */
    protected abstract InteractionResult useControl(BlockState state, Level level, BlockPos pos, Player player,
                                                    BlockHitResult hit, RegulatorBlockEntity<?> regulator);

    private InteractionResult handleUse(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof RegulatorBlockEntity<?> regulator)) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            if (regulator.getPrinciple() != null) {
                if (!level.isClientSide()) {
                    regulator.setType(null);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.5F, 0.9F);
                }
            } else if (!level.isClientSide()) {
                ApparatusDiagnostics.sendToPlayer(level, pos, player);
            }
            return InteractionResult.SUCCESS;
        }
        return this.useControl(state, level, pos, player, hit, regulator);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        // The held item no longer matters: behave like an empty hand.
        return this.handleUse(state, level, pos, player, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return this.handleUse(state, level, pos, player, hit);
    }
}
