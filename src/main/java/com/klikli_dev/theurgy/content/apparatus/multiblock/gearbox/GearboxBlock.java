// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox;

import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belts;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.relay.MotionRelayBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyHost;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Gearbox: passes motion between the pulleys mounted on its six sides. It has no wheel and takes no belt itself. Gearboxes
 * that touch face to face act as one relay, so a pulley on one of them reaches the pulleys of the others.
 * <p>
 * A gearbox is not an apparatus part: it never joins a pipe network. Touching an engine or a machine without a pulley
 * transfers nothing. Its pulleys drop with it, and each of their belts drops once, see {@link #affectNeighborsAfterRemoval}.
 */
public class GearboxBlock extends Block implements EntityBlock, PulleyHost, MotionRelayBlock {

    public GearboxBlock(Properties properties) {
        super(properties);
    }

    @Override
    public int openFaceMask(BlockState state) {
        return ALL_FACES;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.GEARBOX.get().create(pos, state);
    }

    /**
     * A pulley may go on any side of the gearbox that has no pulley yet.
     */
    @Override
    public boolean allowsPulleyOn(BlockState state, Direction side) {
        return true;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel serverLevel) {
            Belts.get(serverLevel).addGearbox(pos);
        }
    }

    /**
     * Forgets the gearbox in the topology, then removes the pulleys on its sides. Removing a pulley drops its belts once.
     */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        Belts.get(level).removeGearbox(pos);
        for (Direction side : Direction.values()) {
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
     * Held items are passed on to the item (a pulley places itself, a drive belt gets its hint), empty hands get the
     * diagnostics.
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
     * A gearbox is a full block: it occludes light and blocks movement like any solid block.
     */
    @Override
    public @NotNull PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }
}
