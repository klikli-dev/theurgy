// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.client.ApparatusWorkingSound;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationStillBlockEntity;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Crystallizer part of an apparatus. Each crystallizer speeds up the crystallization stage, with diminishing returns.
 */
public class CrystallizerBlock extends Block implements EntityBlock, ApparatusBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape COLLISION_SHAPE = Shapes.or(
            Block.box(0.0, 0.0, 0.0, 16.0, 4.5, 16.0),
            Block.box(0.0, 9.2, 0.0, 16.0, 16.0, 16.0)
    );

    public CrystallizerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION_SHAPE;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide()) {
            return null;
        }
        return (lvl, pos, blockState, be) -> {
            if (be instanceof CrystallizerBlockEntity crystallizer) {
                boolean active = crystallizer.isApparatusActive();
                if (active && lvl instanceof ClientLevel clientLevel) {
                    ApparatusWorkingSound.ensurePlaying(
                            clientLevel,
                            pos,
                            SoundRegistry.APPARATUS_CRYSTALLIZER_WORK.get(),
                            () -> clientLevel.getBlockEntity(pos) instanceof CrystallizerBlockEntity c && c.isApparatusActive()
                    );
                }
                boolean stageGrew = crystallizer.consumeClientStageIncrement();
                if (stageGrew || (active && lvl.getGameTime() % 12 == 0)) {
                    lvl.addParticle(ParticleTypes.FALLING_WATER, pos.getX() + 0.5, pos.getY() + 8.8 / 16.0, pos.getZ() + 0.5, 0.0, 0.0, 0.0);
                }
                if (active && lvl.getGameTime() % 24 == 0) {
                    lvl.addParticle(ParticleTypes.DRIPPING_WATER, pos.getX() + 0.5, pos.getY() + 8.95 / 16.0, pos.getZ() + 0.5, 0.0, 0.0, 0.0);
                }
                if (stageGrew) {
                    lvl.addParticle(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 4.7 / 16.0, pos.getZ() + 0.5, 0.0, 0.04, 0.0);
                }
            }
        };
    }

    @Override
    public Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return switch (localFace) {
            case UP -> Set.of(PipeLane.onFace(localFace, 0, 0));
            case EAST, WEST, SOUTH -> Set.of(PipeLane.onFace(localFace, 0, -4));
            default -> Set.of();
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
        var master = ReformationStillBlockEntity.findReformationMaster(level, pos);
        if (master == null) {
            // Outside a reformation network a held item changes nothing: the click still shows the diagnostics.
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        var sulfur = PrincipleLookup.sulfurOf(stack);
        if (sulfur.isPresent()) {
            if (!level.isClientSide()) {
                master.setTargetAspectFromPlayer(sulfur.get());
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5F, 1.15F);
                player.sendOverlayMessage(Component.translatable("theurgy.apparatus.reformation.status.target",
                        Component.translatable(sulfur.get().translationKey())));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CrystallizerBlockEntity crystallizer)) {
            return InteractionResult.PASS;
        }
        var master = ReformationStillBlockEntity.findReformationMaster(level, pos);
        if (master != null && isFrontHit(state, hit)) {
            if (!level.isClientSide()) {
                if (player.isShiftKeyDown()) {
                    if (master.getTargetAspect() != null || crystallizer.getTargetAspect() != null) {
                        master.setTargetAspectFromPlayer(null);
                        level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.5F, 0.9F);
                        player.sendOverlayMessage(Component.translatable("theurgy.apparatus.reformation.target_cleared"));
                    } else {
                        ApparatusDiagnostics.sendToPlayer(level, pos, player);
                    }
                } else {
                    SulfurAspect[] aspects = SulfurAspect.values();
                    SulfurAspect current = master.getTargetAspect() != null ? master.getTargetAspect() : crystallizer.getTargetAspect();
                    int index = current == null ? -1 : current.ordinal();
                    SulfurAspect next = aspects[(index + 1) % aspects.length];
                    master.setTargetAspectFromPlayer(next);
                    level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F,
                            0.9F + 0.1F * next.wheelIndex());
                    player.sendOverlayMessage(Component.translatable("theurgy.apparatus.reformation.status.target",
                            Component.translatable(next.translationKey())));
                }
            }
            return InteractionResult.SUCCESS;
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
        return BlockEntityRegistry.CRYSTALLIZER.get().create(pos, state);
    }
}
