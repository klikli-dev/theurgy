// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.divination;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.item.divinationrod.DivinationRodItem;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Controller block of the divination cradle multiblock apparatus. Right-click with an attunable divination rod to
 * insert it, right-click with an empty hand to take it out again, shift-right-click for diagnostics.
 */
public class DivinationCradleBlock extends Block implements EntityBlock, ApparatusBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private static final double[][] NORTH_BOXES = {
            {0.5, 0.0, 0.5, 15.5, 5.0, 15.5},
            {0.0, 5.0, 4.0, 16.0, 11.0, 16.0},
            {1.5, 11.0, 6.0, 14.5, 16.0, 10.0}
    };

    private static final Map<Direction, VoxelShape> SHAPES = buildShapes();

    public DivinationCradleBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ACTIVE, false));
    }

    private static Map<Direction, VoxelShape> buildShapes() {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] box : NORTH_BOXES) {
                double x1 = box[0];
                double y1 = box[1];
                double z1 = box[2];
                double x2 = box[3];
                double y2 = box[4];
                double z2 = box[5];
                double rx1;
                double rz1;
                double rx2;
                double rz2;
                switch (facing) {
                    case SOUTH -> {
                        rx1 = 16.0 - x2;
                        rz1 = 16.0 - z2;
                        rx2 = 16.0 - x1;
                        rz2 = 16.0 - z1;
                    }
                    case WEST -> {
                        rx1 = z1;
                        rz1 = 16.0 - x2;
                        rx2 = z2;
                        rz2 = 16.0 - x1;
                    }
                    case EAST -> {
                        rx1 = 16.0 - z2;
                        rz1 = x1;
                        rx2 = 16.0 - z1;
                        rz2 = x2;
                    }
                    default -> {
                        rx1 = x1;
                        rz1 = z1;
                        rx2 = x2;
                        rz2 = z2;
                    }
                }
                shape = Shapes.or(shape, Block.box(rx1, y1, rz1, rx2, y2, rz2));
            }
            shapes.put(facing, shape);
        }
        return shapes;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public boolean isNetworkNode(BlockState state) {
        return true;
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
        builder.add(FACING, ACTIVE);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(ACTIVE, false);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (stack.getItem() instanceof BlockItem) {
            return InteractionResult.PASS;
        }
        if (!(stack.getItem() instanceof DivinationRodItem)) {
            return InteractionResult.PASS;
        }
        if (!(level.getBlockEntity(pos) instanceof DivinationCradleBlockEntity cradle)) {
            return InteractionResult.PASS;
        }
        if (!DivinationCradleBlockEntity.isAttunableRod(stack)) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(
                        Component.translatable(TheurgyConstants.I18n.Message.DIVINATION_ROD_ATTUNING_NOT_ALLOWED)
                );
            }
            return InteractionResult.FAIL;
        }
        if (!cradle.getRod().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack remainder = cradle.insertRodFromPlayer(stack);
        if (remainder.getCount() != stack.getCount()) {
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, remainder);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                ApparatusDiagnostics.sendToPlayer(level, pos, player);
            }
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DivinationCradleBlockEntity cradle) {
            ItemStack taken = cradle.extractRodForPlayer();
            if (!taken.isEmpty()) {
                if (!player.addItem(taken)) {
                    player.drop(taken, false);
                }
                return InteractionResult.SUCCESS;
            }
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
        return BlockEntityRegistry.DIVINATION_CRADLE.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return (lvl, pos, blockState, be) -> {
            if (be instanceof DivinationCradleBlockEntity cradle) {
                cradle.tickServer();
            }
        };
    }
}
