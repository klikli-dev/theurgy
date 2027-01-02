// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.tank;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.behaviour.fluidhandler.FluidHandlerBehaviour;
import com.klikli_dev.theurgy.content.behaviour.fluidhandler.OneTankFluidHandlerBehaviour;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Tank part of an apparatus: stores fluid for the apparatus. Buckets can be used on it like on any fluid tank.
 */
public class TankBlock extends Block implements EntityBlock, ApparatusBlock {

    private final FluidHandlerBehaviour fluidHandlerBehaviour = new OneTankFluidHandlerBehaviour();

    public TankBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return switch (localFace) {
            case UP, DOWN -> Set.of(PipeLane.onFace(localFace, 0, 0));
            case NORTH, EAST, SOUTH, WEST -> Set.of(PipeLane.onFace(localFace, 0, -4));
        };
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (this.fluidHandlerBehaviour.useItemOn(stack, state, level, pos, player, hand, hit) == InteractionResult.SUCCESS) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof TankBlockEntity tank)) {
            return InteractionResult.PASS;
        }

        FluidStack fluid = tank.getLiquefiedFluid(stack);
        if (fluid.isEmpty()) {
            return InteractionResult.PASS;
        }

        Component rejection = tank.describeRejection(stack);
        if (rejection != null) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(rejection);
            }
            return InteractionResult.CONSUME;
        }

        if (!level.isClientSide()) {
            if (!tank.liquefyOne(stack)) {
                return InteractionResult.PASS;
            }
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, stack.copyWithCount(stack.getCount() - 1));
            }
            SoundEvent sound = fluid.getFluid().builtInRegistryHolder().is(FluidTags.LAVA)
                    ? SoundEvents.BUCKET_EMPTY_LAVA
                    : SoundEvents.BUCKET_EMPTY;
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.35F, 0.95F + level.getRandom().nextFloat() * 0.1F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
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
        return BlockEntityRegistry.TANK.get().create(pos, state);
    }
}
