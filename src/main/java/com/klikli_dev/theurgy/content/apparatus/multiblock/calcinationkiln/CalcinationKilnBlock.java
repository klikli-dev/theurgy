// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.client.ApparatusWorkingSound;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.storage.SettableItemStorage;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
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
 * Calcination kiln: the controller of the calcination apparatus. Place it on top of a heater.
 * <p>
 * Right-clicking with an item inserts it into the machine's input. Empty-hand right-click shows the diagnostics.
 */
public class CalcinationKilnBlock extends Block implements EntityBlock, ApparatusBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /**
     * True while a tower of the machine is calcining. Selects the active model.
     */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public CalcinationKilnBlock(Properties properties) {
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
        return direction == Direction.DOWN && neighbourState.getBlock() instanceof AbstractHeaterBlock;
    }

    @Override
    public boolean requiresPipeConnection() {
        return true;
    }

    @Override
    public Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return switch (localFace) {
            case UP, EAST, WEST, SOUTH -> Set.of(PipeLane.onFace(localFace, 0, 0));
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
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        //We do not check for client side because client side BEs are separate objects, see PyromanticBrazierBlock.
        if (!(level.getBlockEntity(pos) instanceof CalcinationKilnBlockEntity kiln)) {
            return InteractionResult.PASS;
        }
        SettableItemStorage target = kiln.getItemCapability();
        if (target == null) {
            return InteractionResult.PASS;
        }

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
        if (!(level.getBlockEntity(pos) instanceof CalcinationKilnBlockEntity kiln)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (!player.isShiftKeyDown()) {
                // Always allow retrieving stranded items sitting in a non-master kiln first.
                if (!ItemUtil.getStack(kiln.input, 0).isEmpty()) {
                    kiln.giveInputTo(player);
                    return InteractionResult.SUCCESS;
                }
                CalcinationKilnBlockEntity master = kiln.getMasterKiln();
                if (master != null && master != kiln && !ItemUtil.getStack(master.input, 0).isEmpty()) {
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
        return BlockEntityRegistry.CALCINATION_KILN.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return (lvl, pos, blockState, be) -> {
                if (blockState.getValue(ACTIVE)) {
                    if (lvl instanceof ClientLevel clientLevel) {
                        ApparatusWorkingSound.ensurePlaying(
                                clientLevel,
                                pos,
                                SoundRegistry.APPARATUS_CALCINATION_KILN_WORK.get(),
                                () -> clientLevel.getBlockState(pos).is(this) && clientLevel.getBlockState(pos).getValue(ACTIVE)
                        );
                    }
                    var random = lvl.getRandom();
                    if (lvl.getGameTime() % 4 == 0) {
                        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.24;
                        double y = pos.getY() + 1.02;
                        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.24;
                        lvl.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.03, 0.0);
                        if (random.nextInt(3) == 0) {
                            lvl.addParticle(ParticleTypes.WHITE_ASH, x, y + 0.05, z, 0.0, 0.02, 0.0);
                        }
                    }
                    if (lvl.getGameTime() % 12 == 0 && random.nextInt(2) == 0) {
                        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.16;
                        double y = pos.getY() + 1.0;
                        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.16;
                        lvl.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0.0, 0.015, 0.0);
                    }
                }
            };
        }
        return (lvl, pos, blockState, be) -> {
            if (be instanceof CalcinationKilnBlockEntity kiln) {
                kiln.tickServer();
            }
        };
    }
}
