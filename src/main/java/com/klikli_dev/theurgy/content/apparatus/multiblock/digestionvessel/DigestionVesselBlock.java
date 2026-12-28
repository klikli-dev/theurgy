// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.WaterBathHost;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

import java.util.Optional;
import java.util.Set;

/**
 * Controller block of the digestion multiblock apparatus.
 * <p>
 * Sits directly above a {@link BoilerBlock} acting as a gentle water bath (balneum Mariae), which in turn sits
 * directly above a heater. Right-clicking the front face with an empty hand cycles the target domain
 * (through one-hop reachable domains when a salt is waiting in the input, or all six domains in tier order
 * otherwise); sneak-right-clicking the front clears it. Right-clicking any face (including the front) with
 * a salt inserts it into the input inventory.
 */
public class DigestionVesselBlock extends Block implements EntityBlock, ApparatusBlock, WaterBathHost {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public DigestionVesselBlock(Properties properties) {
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
        return direction == Direction.DOWN && neighbourState.getBlock() instanceof BoilerBlock;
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

    /**
     * Returns true when the hit lands on the block's horizontal front selector face.
     */
    public static boolean isFrontHit(BlockState state, BlockHitResult hit) {
        return hit.getDirection() == state.getValue(FACING);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!(level.getBlockEntity(pos) instanceof DigestionVesselBlockEntity vessel)) {
            return InteractionResult.PASS;
        }

        Optional<SaltDomain> salt = PrincipleLookup.saltOf(stack);
        if (salt.isPresent()) {
            DigestionVesselBlockEntity target = vessel.getMasterVessel();
            if (target == null) {
                target = vessel;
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
            player.sendOverlayMessage(Component.translatable("theurgy.apparatus.digestion.blocked.not_a_salt"));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DigestionVesselBlockEntity vessel)) {
            return InteractionResult.PASS;
        }
        if (isFrontHit(state, hit)) {
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide()) {
                    if (vessel.getTargetDomain() != null) {
                        vessel.setTargetDomainFromPlayer(null);
                        level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.5F, 0.9F);
                        player.sendOverlayMessage(Component.translatable("theurgy.apparatus.digestion.target_cleared"));
                    } else {
                        ApparatusDiagnostics.sendToPlayer(level, pos, player);
                    }
                }
                return InteractionResult.SUCCESS;
            }
            if (!level.isClientSide()) {
                SaltDomain next = vessel.cycleTargetDomainFromPlayer();
                level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F,
                        0.9F + 0.1F * next.tier());
                player.sendOverlayMessage(Component.translatable("theurgy.apparatus.digestion.status.target",
                        Component.translatable(next.translationKey())));
            }
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide()) {
            if (!player.isShiftKeyDown()) {
                // Always allow retrieving stranded items sitting in a non-master tower first.
                if (!ItemUtil.getStack(vessel.input, 0).isEmpty()) {
                    vessel.giveInputTo(player);
                    return InteractionResult.SUCCESS;
                }
                DigestionVesselBlockEntity master = vessel.getMasterVessel();
                if (master != null && master != vessel && !ItemUtil.getStack(master.input, 0).isEmpty()) {
                    master.giveInputTo(player);
                    return InteractionResult.SUCCESS;
                }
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
        return BlockEntityRegistry.DIGESTION_VESSEL.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return (lvl, pos, blockState, be) -> {
            if (be instanceof DigestionVesselBlockEntity vessel) {
                vessel.tickServer();
            }
        };
    }
}
