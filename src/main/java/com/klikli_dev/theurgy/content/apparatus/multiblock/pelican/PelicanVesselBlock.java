// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pelican;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.client.ApparatusWorkingSound;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.storage.SettableItemStorage;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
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
 * Left vessel of the 2-block side-by-side Pelican circulatory assembly ({@code pelican_vessel} + {@link PelicanSiphonBlock}).
 * <p>
 * Accepts solid solutes via right-click or pipes, couples directly to a {@link PelicanSiphonBlock} on its local East
 * face ({@code facing.getClockWise()}), and requires a direct brass pipe connection on its local West or South face.
 */
public class PelicanVesselBlock extends Block implements EntityBlock, ApparatusBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public PelicanVesselBlock(Properties properties) {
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
        Direction facing = state.getValue(FACING);
        return direction == facing.getClockWise()
                && neighbourState.getBlock() instanceof PelicanSiphonBlock
                && neighbourState.getValue(PelicanSiphonBlock.FACING) == facing;
    }

    @Override
    public boolean requiresPipeConnection() {
        return true;
    }

    @Override
    public Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return switch (localFace) {
            case WEST, SOUTH -> Set.of(PipeLane.onFace(localFace, 0, 0));
            default -> Set.of();
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        // Snap to couple with an adjacent lone siphon; onPlace rotates that siphon to match if needed.
        // An already-coupled siphon is skipped, leaving the player's facing untouched.
        Direction facing = PelicanPlacement.findLonePartner(level, context.getClickedPos(), true)
                .map(PelicanPlacement.LonePartner::requiredFacing)
                .orElseGet(() -> context.getHorizontalDirection().getOpposite());
        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(ACTIVE, false);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!(level.getBlockEntity(pos) instanceof PelicanVesselBlockEntity pelican)) {
            return InteractionResult.PASS;
        }

        SettableItemStorage target = pelican.inputInsertOnly;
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
            Component rejection = pelican.describeRejection(stack);
            if (rejection != null && !(stack.getItem() instanceof BlockItem)) {
                player.sendOverlayMessage(rejection);
                return InteractionResult.CONSUME;
            }
        }

        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            if (!player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof PelicanVesselBlockEntity pelican && !pelican.isEmpty()) {
                pelican.giveContentsTo(player);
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
            PelicanPlacement.rotateLonePartnerToMatch(level, pos, true, state.getValue(FACING));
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
                && level.getBlockEntity(pos) instanceof PelicanVesselBlockEntity pelican
                && !pelican.isPairComplete()) {
            pelican.setAssemblyActive(false);
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.PELICAN_VESSEL.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return (lvl, pos, blockState, be) -> {
                if (be instanceof PelicanVesselBlockEntity pelican && blockState.getValue(ACTIVE)) {
                    clientTick(lvl, pos, pelican);
                }
            };
        }
        return (lvl, pos, blockState, be) -> {
            if (!(be instanceof PelicanVesselBlockEntity pelican)) {
                return;
            }
            // The master can only freeze vessels still in its scan; when a pipe break drops the
            // vessel out of the network entirely, rescan unlinks it and the ticker freezes it here.
            if (pelican.getControllerPos() == null) {
                pelican.freeze();
            }
            if (pelican.isDraining()
                    && pelican.getDrainStartTickForTicker() >= 0
                    && lvl.getGameTime() - pelican.getDrainStartTickForTicker() >= PelicanVisual.DRAIN_TICKS) {
                pelican.clearDrainAfterExpiry();
            }
        };
    }

    private void clientTick(Level lvl, BlockPos pos, PelicanVesselBlockEntity pelican) {
        if (lvl instanceof ClientLevel clientLevel) {
            ApparatusWorkingSound.ensurePlaying(
                    clientLevel,
                    pos,
                    SoundRegistry.APPARATUS_PELICAN_WORK.get(),
                    () -> clientLevel.getBlockState(pos).is(this) && clientLevel.getBlockState(pos).getValue(ACTIVE)
            );
        }
        if (lvl.getGameTime() % 8 == 0) {
            var random = lvl.getRandom();
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.25;
            double y = pos.getY() + 0.92;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.25;
            lvl.addParticle(ParticleTypes.BUBBLE_POP, x, y, z, 0.0, 0.02, 0.0);
            if (random.nextInt(3) == 0) {
                lvl.addParticle(ParticleTypes.SPLASH, x, y, z, 0.0, 0.015, 0.0);
            }
        }
    }

}
