// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation;

import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.client.ApparatusWorkingSound;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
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
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Excitation coil: the controller of the Mercury Catalyst (catalysation) multiblock. It accepts items matching the
 * catalysation recipes by hand, hopper or logistics and stores the generated mercury flux directly in the battery
 * bank(s) of its network.
 * <p>
 * North-facing model with pipe sockets on east, west and south. Touching a mercury flux battery directly also links it.
 */
public class ExcitationCoilBlock extends Block implements EntityBlock, ApparatusBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public static final BooleanProperty ENABLED = BlockStateProperties.ENABLED;

    public ExcitationCoilBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ACTIVE, false)
                .setValue(ENABLED, true));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public boolean connectsDirectlyTo(BlockState state, Direction direction, BlockState neighbourState) {
        return neighbourState.getBlock() instanceof MercuryFluxBatteryBlock;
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
        builder.add(FACING, ACTIVE, ENABLED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(ACTIVE, false)
                .setValue(ENABLED, !context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                   @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
        this.checkPoweredState(level, pos, state, Block.UPDATE_INVISIBLE);
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) {
            this.checkPoweredState(level, pos, state, Block.UPDATE_CLIENTS);
            ApparatusNetwork.onChanged(level, pos);
        }
    }

    private void checkPoweredState(Level level, BlockPos pos, BlockState state, int flags) {
        boolean enabled = !level.hasNeighborSignal(pos);
        if (state.hasProperty(ENABLED) && enabled != state.getValue(ENABLED)) {
            level.setBlock(pos, state.setValue(ENABLED, enabled), flags);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        ApparatusNetwork.onChanged(level, pos);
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
        if (!(level.getBlockEntity(pos) instanceof ExcitationCoilBlockEntity coil)) {
            return InteractionResult.PASS;
        }
        if (ExcitationCoilBlockEntity.findRecipe(level, stack).isPresent()) {
            ExcitationCoilBlockEntity target = coil.getMasterCoil();
            if (target == null) {
                target = coil;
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
            player.sendOverlayMessage(Component.translatable("theurgy.apparatus.catalysation.blocked.unknown_item"));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ExcitationCoilBlockEntity coil)) {
            return InteractionResult.PASS;
        }
        if (isFrontHit(state, hit) && !player.isShiftKeyDown() && !level.isClientSide()) {
            if (!ItemUtil.getStack(coil.input, 0).isEmpty()) {
                coil.giveInputTo(player);
                return InteractionResult.SUCCESS;
            }
            ExcitationCoilBlockEntity master = coil.getMasterCoil();
            if (master != null && master != coil && !ItemUtil.getStack(master.input, 0).isEmpty()) {
                master.giveInputTo(player);
                return InteractionResult.SUCCESS;
            }
        }
        if (!level.isClientSide()) {
            ApparatusDiagnostics.sendToPlayer(level, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.EXCITATION_COIL.get().create(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return (lvl, pos, blockState, be) -> {
                if (lvl instanceof ClientLevel clientLevel && be instanceof ExcitationCoilBlockEntity coil
                        && blockState.hasProperty(ACTIVE) && blockState.getValue(ACTIVE)) {
                    coil.tickClient();
                    ApparatusWorkingSound.ensurePlaying(
                            clientLevel,
                            pos,
                            SoundRegistry.APPARATUS_CENTRIFUGE_WORK.get(),
                            () -> clientLevel.getBlockState(pos).is(this)
                                    && clientLevel.getBlockState(pos).hasProperty(ACTIVE)
                                    && clientLevel.getBlockState(pos).getValue(ACTIVE),
                            () -> 0.85D
                    );
                }
            };
        }
        return (lvl, pos, blockState, be) -> {
            if (be instanceof ExcitationCoilBlockEntity coil) {
                coil.tickServer();
            }
        };
    }
}
