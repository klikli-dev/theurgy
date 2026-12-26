// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.incubator;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.storage.SettableItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.Set;

/**
 * Base class of the incubator vessels. Vessels are parts of the incubator network and connect through brass pipes.
 * Players insert items by right-click and take them out by right-click with an empty hand.
 */
public abstract class IncubatorVesselBlock extends Block implements EntityBlock, ApparatusBlock {

    public IncubatorVesselBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean requiresPipeConnection() {
        return true;
    }

    @Override
    public Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return localFace.getAxis().isHorizontal() ? Set.of(PipeLane.onFace(localFace, 0, 0)) : Set.of();
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        //client side block entities are separate objects, see PyromanticBrazierBlock
        if (!(level.getBlockEntity(pos) instanceof IncubatorVesselBlockEntity vessel)) {
            return InteractionResult.PASS;
        }
        SettableItemStorage target = vessel.inputInsertOnly;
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
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            if (!player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof IncubatorVesselBlockEntity vessel && !vessel.isEmpty()) {
                vessel.giveContentsTo(player);
            } else {
                ApparatusDiagnostics.sendToPlayer(level, pos, player);
            }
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
    @SuppressWarnings("deprecation")
    public RenderShape getRenderShape(BlockState state) {
        //Why model for the top? because then we get the particle texture from destroying it.
        return RenderShape.INVISIBLE;
    }
}
