// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.grinder;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.client.ApparatusWorkingSound;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyHost;
import com.klikli_dev.theurgy.content.storage.SettableItemStorage;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Grinder of a calcination machine. Items go in through the top (hopper) or by right-click. Ground items calcine faster.
 */
public class GrinderBlock extends Block implements EntityBlock, ApparatusBlock, PulleyHost {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public GrinderBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH));
    }

    @Override
    public Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return switch (localFace) {
            case EAST, WEST -> Set.of(PipeLane.onFace(localFace, 0, 0));
            default -> Set.of();
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        //client side block entities are separate objects, see PyromanticBrazierBlock
        if (!(level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder)) {
            return InteractionResult.PASS;
        }
        SettableItemStorage target = grinder.inputInsertOnly;
        try (var tx = Transaction.openRoot()) {
            var remainder = ItemUtil.insertItemReturnRemaining(target, 0, stack, false, tx);
            if (remainder.getCount() != stack.getCount()) {
                tx.commit();
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, stack.copyWithCount(remainder.getCount()));
                }
                return InteractionResult.SUCCESS;
            }
        }
        if (!level.isClientSide() && !player.isShiftKeyDown()) {
            Component rejection = grinder.describeRejection(stack);
            if (rejection != null && (grinder.hasAnyMachineRecipe(stack) || !(stack.getItem() instanceof BlockItem))) {
                player.sendOverlayMessage(rejection);
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            if (level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder
                    && !player.isShiftKeyDown() && !grinder.isEmpty()) {
                grinder.giveContentsTo(player);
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

    /**
     * Every side except the top (item input) and the two pipe ports on the east and west faces.
     */
    @Override
    public boolean allowsPulleyOn(BlockState state, Direction side) {
        return side == PulleyHost.worldFace(state, Direction.NORTH)
                || side == PulleyHost.worldFace(state, Direction.SOUTH);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.GRINDER.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return (lvl, pos, blockState, be) -> {
                if (lvl instanceof ClientLevel clientLevel && be instanceof GrinderBlockEntity grinder && grinder.getLoad() > 0) {
                    ApparatusWorkingSound.ensurePlaying(
                            clientLevel,
                            pos,
                            SoundRegistry.APPARATUS_GRINDER_WORK.get(),
                            () -> clientLevel.getBlockEntity(pos) instanceof GrinderBlockEntity g && g.getLoad() > 0,
                            () -> 0.85 + 0.30 * (grinder.getLoad() / 100.0)
                    );
                }
            };
        }
        return (lvl, pos, blockState, be) -> {
            if (be instanceof GrinderBlockEntity grinder) {
                grinder.tickServer();
            }
        };
    }
}
