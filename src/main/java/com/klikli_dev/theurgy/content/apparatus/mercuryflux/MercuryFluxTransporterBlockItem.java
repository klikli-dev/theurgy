// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import com.geckolib.model.GeoModel;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockItem;
import com.klikli_dev.theurgy.network.Networking;
import com.klikli_dev.theurgy.network.messages.MessageRequestMercuryFluxTransmitterSelection;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Shared GeckoLib block item for mercury flux transmitter and relay: target selection gesture, placement selection
 * hand-off and buffer tooltip.
 */
public abstract class MercuryFluxTransporterBlockItem extends ApparatusGeoBlockItem {

    protected MercuryFluxTransporterBlockItem(Block block, Properties properties,
                                              Supplier<GeoModel<ApparatusGeoBlockItem>> modelSupplier,
                                              Set<String> hiddenBones) {
        super(block, properties, modelSupplier, false, false, 1.0F, hiddenBones, null);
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
        boolean result = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
        if (!level.isClientSide() && player != null) {
            if (level.getBlockEntity(pos) instanceof MercuryFluxTransporterBlockEntity transporter) {
                transporter.markSelectionPending(player);
            }
            if (player instanceof ServerPlayer serverPlayer) {
                Networking.sendTo(serverPlayer, new MessageRequestMercuryFluxTransmitterSelection(pos));
            }
        }
        return result;
    }

    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !this.getSelectionBehaviour().canCreate(level, pos, level.getBlockState(pos));
    }

    public MercuryFluxTransporterSelectionBehaviour getSelectionBehaviour() {
        return MercuryFluxTransporterSelectionBehaviour.get();
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull TooltipDisplay tooltipDisplay, @NotNull Consumer<Component> tooltipAdder, @NotNull TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, tooltipFlag);
        if (stack.has(DataComponentRegistry.MERCURY_FLUX_STORAGE.get())) {
            int stored = stack.get(DataComponentRegistry.MERCURY_FLUX_STORAGE.get());
            int capacity = MercuryFluxTransporterBlockEntity.CAPACITY;
            tooltipAdder.accept(Component.translatable(TheurgyConstants.I18n.JEI.MERCURY_FLUX, stored + " / " + capacity).withStyle(ChatFormatting.GRAY));
        }
    }
}
