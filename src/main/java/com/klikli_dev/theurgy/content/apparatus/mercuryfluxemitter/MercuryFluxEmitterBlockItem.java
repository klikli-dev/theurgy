// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter;

import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterBlockItem;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.network.Networking;
import com.klikli_dev.theurgy.network.messages.MessageRequestMercuryFluxEmitterSelection;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * Legacy mercury flux emitter kept so existing worlds keep loading and working.
 *
 * @deprecated Use {@link MercuryFluxTransmitterBlockItem} with a Mercury Flux Receiver instead. Will be removed in a future version.
 */
@SuppressWarnings({"deprecation", "removal"})
@Deprecated(forRemoval = true)
public class MercuryFluxEmitterBlockItem extends BlockItem {
    public MercuryFluxEmitterBlockItem(Block pBlock, Properties pProperties) {
        super(pBlock, pProperties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Player player = ctx.getPlayer();
        if (player != null && player.isShiftKeyDown()) {
            return super.useOn(ctx);
        }
        if (this.getSelectionBehaviour().canCreate(level, pos, level.getBlockState(pos)))
            return InteractionResult.SUCCESS;
        return super.useOn(ctx);
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, Player player, ItemStack stack, BlockState state) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer)
            Networking.sendTo(serverPlayer, new MessageRequestMercuryFluxEmitterSelection(pos));
        return super.updateCustomBlockEntityTag(pos, level, player, stack, state);
    }

    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !this.getSelectionBehaviour().canCreate(level, pos, level.getBlockState(pos));
    }

    public MercuryFluxEmitterSelectionBehaviour getSelectionBehaviour() {
        return (MercuryFluxEmitterSelectionBehaviour) BlockRegistry.MERCURY_FLUX_EMITTER.get().selectionBehaviour();
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull TooltipDisplay tooltipDisplay, @NotNull Consumer<Component> tooltipAdder, @NotNull TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, tooltipFlag);
        if (stack.has(DataComponentRegistry.MERCURY_FLUX_STORAGE.get())) {
            int stored = stack.get(DataComponentRegistry.MERCURY_FLUX_STORAGE.get());
            int capacity = MercuryFluxEmitterBlockEntity.CAPACITY;
            tooltipAdder.accept(Component.translatable(TheurgyConstants.I18n.JEI.MERCURY_FLUX, stored + " / " + capacity).withStyle(ChatFormatting.GRAY));
        }
        tooltipAdder.accept(Component.translatable("block.theurgy.mercury_flux_emitter.tooltip.deprecated").withStyle(ChatFormatting.RED));
    }
}
