// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.heater;

import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Furnace-fuel heater part of an apparatus: sits below a calcination kiln or boiler and provides heat on demand.
 * <p>
 * Right-clicking with fuel inserts it, empty-hand right-click shows the network diagnostics.
 */
public class HeaterBlock extends AbstractHeaterBlock {

    public HeaterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected SoundEvent workingSound() {
        return SoundRegistry.APPARATUS_HEATER_WORK.get();
    }

    /**
     * The furnace Heater has no brass pipe ports: it never used flux and joins an apparatus only directly below a heat
     * consumer and through its bellows. Only the Mercurial Heater keeps flanged ports for Mercury Flux Receivers.
     */
    @Override
    public Set<PipeLane> getLocalPipeAnchors(Direction localFace) {
        return Set.of();
    }

    @Override
    public boolean acceptsFluxReceiver(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
        return false;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        //We do not check for client side because client side BEs are separate objects, see PyromanticBrazierBlock.
        if (!(level.getBlockEntity(pos) instanceof HeaterBlockEntity heater)) {
            return InteractionResult.PASS;
        }
        if (!heater.isFuel(stack)) {
            return InteractionResult.PASS;
        }

        try (var tx = Transaction.openRoot()) {
            var remainder = ItemUtil.insertItemReturnRemaining(heater.fuel, 0, stack, false, tx);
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
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.HEATER.get().create(pos, state);
    }
}
