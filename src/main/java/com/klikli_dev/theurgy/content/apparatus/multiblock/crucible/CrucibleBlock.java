// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crucible;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.client.ApparatusWorkingSound;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilTarget;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.ParticleRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Early-tier stone Crucible. Place it over a heat source (fire, lit campfire, lava, or a Heater) and refine raw ore
 * into ingots, or alloy copper and zinc into brass. Yield depends on heat tier, a connected Grinder adds +50% on
 * ground ore, and smelting aids from connected Salt and Mercury Vessels add +25% each on ground ore up to 250%.
 */
public class CrucibleBlock extends Block implements EntityBlock, ApparatusBlock, FluxCoilTarget {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public CrucibleBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ACTIVE, false));
    }

    /**
     * A Heater directly below joins the Crucible multiblock as an optional part; a Flux Coil beside the Crucible
     * facing it joins too, so it can provide sublimated heat.
     */
    @Override
    public boolean connectsDirectlyTo(BlockState state, Direction direction, BlockState neighbourState) {
        if (direction == Direction.DOWN) {
            return neighbourState.getBlock() instanceof AbstractHeaterBlock;
        }
        return direction.getAxis().isHorizontal()
                && neighbourState.getBlock() instanceof FluxCoilBlock
                && neighbourState.getValue(FluxCoilBlock.FACING) == direction.getOpposite();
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
        builder.add(FACING, ACTIVE);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(ACTIVE, false);
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @NotNull VoxelShape getCollisionShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!(level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible)) {
            return InteractionResult.PASS;
        }
        if (crucible.acceptsAnyInput(stack)) {
            try (var tx = Transaction.openRoot()) {
                ItemStack remaining = stack;
                // Prefer stacking onto an existing matching slot first.
                for (int slot = 0; slot < crucible.inputInsertOnly.size() && !remaining.isEmpty(); slot++) {
                    ItemStack existing = ItemUtil.getStack(crucible.inputInsertOnly, slot);
                    if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)) {
                        remaining = ItemUtil.insertItemReturnRemaining(crucible.inputInsertOnly, slot, remaining, false, tx);
                    }
                }
                for (int slot = 0; slot < crucible.inputInsertOnly.size() && !remaining.isEmpty(); slot++) {
                    if (ItemUtil.getStack(crucible.inputInsertOnly, slot).isEmpty()) {
                        remaining = ItemUtil.insertItemReturnRemaining(crucible.inputInsertOnly, slot, remaining, false, tx);
                    }
                }
                if (remaining.getCount() != stack.getCount()) {
                    tx.commit();
                    if (!player.getAbilities().instabuild) {
                        player.setItemInHand(hand, stack.copyWithCount(remaining.getCount()));
                    }
                    return InteractionResult.SUCCESS;
                }
            }
        }
        // Always let BlockItem placement (e.g. placing a pipe or machine next to it) proceed cleanly.
        if (stack.getItem() instanceof BlockItem) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && !player.isShiftKeyDown() && !crucible.acceptsAnyInput(stack)) {
            player.sendOverlayMessage(Component.translatable("theurgy.apparatus.crucible.rejected.no_recipe",
                    stack.getHoverName()).withStyle(ChatFormatting.RED));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible) {
            if (!player.isShiftKeyDown() && crucible.giveNextTo(player)) {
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

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE)) {
            return;
        }
        if (random.nextInt(3) == 0) {
            double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
            double y = pos.getY() + 0.95;
            double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
            level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.03, 0.0);
        }
        if (random.nextInt(6) == 0) {
            double x = pos.getX() + 0.35 + random.nextDouble() * 0.3;
            double y = pos.getY() + 0.15;
            double z = pos.getZ() + 0.35 + random.nextDouble() * 0.3;
            level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.01, 0.0);
        }
        if (random.nextInt(24) == 0) {
            Vec3 drip = CrucibleGeometry.dripLocal(state.getValue(FACING));
            level.addParticle(ParticleRegistry.MOLTEN_DRIP_TYPE.get(),
                    pos.getX() + drip.x, pos.getY() + drip.y, pos.getZ() + drip.z,
                    0.0, -0.02, 0.0);
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.CRUCIBLE.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return (lvl, pos, blockState, be) -> {
                if (lvl instanceof ClientLevel clientLevel && blockState.getValue(ACTIVE)) {
                    ApparatusWorkingSound.ensurePlaying(
                            clientLevel,
                            pos,
                            SoundRegistry.APPARATUS_CALCINATION_KILN_WORK.get(),
                            () -> clientLevel.getBlockState(pos).is(this) && clientLevel.getBlockState(pos).getValue(ACTIVE)
                    );
                }
            };
        }
        return (lvl, pos, blockState, be) -> {
            if (be instanceof CrucibleBlockEntity crucible) {
                crucible.tickServer();
            }
        };
    }
}
