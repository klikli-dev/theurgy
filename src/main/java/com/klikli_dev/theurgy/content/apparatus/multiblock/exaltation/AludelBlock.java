// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilTarget;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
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
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Controller block of the Exaltation multiblock apparatus: the alchemists' sublimation vessel (aludel).
 * <p>
 * Sits directly on a heater; a centrifuge stack (motor, chamber, cap) driven by motion, a collector and brass pipes
 * complete the machine. Right-clicking any face with a valid mercury item inserts it into the master's input slot;
 * right-clicking the front face with an empty hand takes waiting input out.
 */
public class AludelBlock extends Block implements EntityBlock, ApparatusBlock, FluxCoilTarget {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public AludelBlock(Properties properties) {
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
        if (direction == Direction.DOWN) {
            return neighbourState.getBlock() instanceof AbstractHeaterBlock;
        }
        return direction.getAxis().isHorizontal()
                && neighbourState.getBlock() instanceof FluxCoilBlock
                && neighbourState.getValue(FluxCoilBlock.FACING) == direction.getOpposite();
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

    public static boolean isFrontHit(BlockState state, BlockHitResult hit) {
        return hit.getDirection() == state.getValue(FACING);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!(level.getBlockEntity(pos) instanceof AludelBlockEntity aludel)) {
            return InteractionResult.PASS;
        }

        if (AludelBlockEntity.findRecipe(level, stack).isPresent()) {
            AludelBlockEntity target = aludel.getMasterAludel();
            if (target == null) {
                target = aludel;
            }
            try (var tx = Transaction.openRoot()) {
                var remainder = ItemUtil.insertItemReturnRemaining(target.inputInsertOnly, 0, stack, false, tx);
                if (remainder.getCount() != stack.getCount()) {
                    tx.commit();
                    if (!player.getAbilities().instabuild) {
                        player.setItemInHand(hand, stack.copyWithCount(remainder.getCount()));
                    }
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.CONSUME;
        }

        if (!level.isClientSide() && !player.isShiftKeyDown() && !(stack.getItem() instanceof BlockItem)) {
            player.sendOverlayMessage(Component.translatable("theurgy.apparatus.exaltation.blocked.unknown_item"));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AludelBlockEntity aludel)) {
            return InteractionResult.PASS;
        }
        if (isFrontHit(state, hit) && !player.isShiftKeyDown() && !level.isClientSide()) {
            if (!ItemUtil.getStack(aludel.input, 0).isEmpty()) {
                aludel.giveInputTo(player);
                return InteractionResult.SUCCESS;
            }
            AludelBlockEntity master = aludel.getMasterAludel();
            if (master != null && master != aludel && !ItemUtil.getStack(master.input, 0).isEmpty()) {
                master.giveInputTo(player);
                return InteractionResult.SUCCESS;
            }
        }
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
        return BlockEntityRegistry.ALUDEL.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return (lvl, pos, blockState, be) -> {
            if (be instanceof AludelBlockEntity aludel) {
                aludel.tickServer();
            }
        };
    }
}
