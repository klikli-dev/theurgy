// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyHost;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverHost;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Pedestal for a mercurial engine. Holds the mercury flux buffer, which other flux logistics can fill through the
 * mercury flux capability, and carries the pulley sockets of the engine directly above it on its local east and west
 * faces. It needs no brass pipe connection: the engine joins the apparatus network directly above it.
 */
public class MercurialEnginePedestalBlock extends Block implements EntityBlock, ApparatusBlock, PulleyHost, MercuryFluxReceiverHost {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public MercurialEnginePedestalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH));
    }

    @Override
    public boolean connectsDirectlyTo(BlockState state, Direction direction, BlockState neighbourState) {
        return direction == Direction.UP && neighbourState.getBlock() instanceof MercurialEngineBlock;
    }

    /**
     * The pulley sockets of the engine above, on the local east and west faces.
     */
    @Override
    public boolean allowsPulleyOn(BlockState state, Direction side) {
        return side == PulleyHost.worldFace(state, Direction.EAST)
                || side == PulleyHost.worldFace(state, Direction.WEST);
    }

    /**
     * A side with a flux receiver has no room for a pulley.
     */
    @Override
    public boolean allowsPulleyOn(LevelReader level, BlockPos hostPos, BlockState state, Direction side) {
        return this.allowsPulleyOn(state, side) && !MercuryFluxReceiverBlock.hasReceiverAttachedOn(level, hostPos, side);
    }

    @Override
    public boolean acceptsFluxReceiver(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
        return side.getAxis().isHorizontal();
    }

    /**
     * North and south flux ports are always visible; east and west show the flux port instead of the drive socket
     * when a receiver sits on that world side.
     */
    public boolean showsFluxPort(LevelReader level, BlockPos pos, BlockState state, Direction localFace) {
        if (localFace == Direction.NORTH || localFace == Direction.SOUTH) {
            return true;
        }
        if (localFace != Direction.EAST && localFace != Direction.WEST) {
            return false;
        }
        return MercuryFluxReceiverBlock.hasReceiverAttachedOn(level, pos, PulleyHost.worldFace(state, localFace));
    }

    public boolean showsDriveSocket(LevelReader level, BlockPos pos, BlockState state, Direction localFace) {
        if (localFace != Direction.EAST && localFace != Direction.WEST) {
            return false;
        }
        return !MercuryFluxReceiverBlock.hasReceiverAttachedOn(level, pos, PulleyHost.worldFace(state, localFace));
    }

    /**
     * A pulley on the pedestal serves the mercurial engine directly above it, if one is present.
     */
    @Override
    public @Nullable BlockPos motionMachineOf(LevelReader level, BlockPos hostPos, BlockState hostState) {
        BlockPos above = hostPos.above();
        if (!level.hasChunkAt(above)) {
            return null;
        }
        return level.getBlockState(above).getBlock() instanceof MercurialEngineBlock ? above : null;
    }

    /**
     * No brass pipe anchors: the pedestal takes no pipes, flux comes through its capability.
     */
    @Override
    public Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return Set.of();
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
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
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston) {
        if (!level.isClientSide()
                && level.getBlockEntity(pos) instanceof MercurialEnginePedestalBlockEntity pedestal
                && !(level.getBlockEntity(pos.above()) instanceof MercurialEngineBlockEntity)) {
            pedestal.setApparatusActive(false);
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.MERCURIAL_ENGINE_PEDESTAL.get().create(pos, state);
    }
}
