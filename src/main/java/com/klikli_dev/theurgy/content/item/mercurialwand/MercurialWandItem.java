// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.item.mercurialwand;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideMode;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideModeSetter;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorSideCycler;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsSideConfigurable;
import com.klikli_dev.theurgy.content.render.itemhud.ItemHUDProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Acts directly on what it is pointed at: cycles the accessed side of logistics connectors and the face mode of
 * mercury capacitors. Any other block keeps its normal interaction.
 */
public class MercurialWandItem extends Item implements ItemHUDProvider {
    public MercurialWandItem(Properties pProperties) {
        super(pProperties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        //onItemUseFirst is called BEFORE the block so we can configure the target without opening its GUI.
        var level = context.getLevel();
        var blockEntity = level.getBlockEntity(context.getClickedPos());

        if (blockEntity instanceof LogisticsSideConfigurable sideConfigurable) {
            if (!level.isClientSide()) {
                var result = LogisticsConnectorSideCycler.cycle(sideConfigurable);
                var player = context.getPlayer();
                if (player != null) {
                    player.sendOverlayMessage(LogisticsConnectorSideCycler.resultMessage(result, sideConfigurable));
                }
            }
            return InteractionResult.SUCCESS;
        }

        if (blockEntity instanceof SideModeSetter sideModeSetter) {
            if (!level.isClientSide()) {
                var side = context.getClickedFace();
                var newMode = sideModeSetter.cycleSideMode(side);
                var player = context.getPlayer();
                if (player != null) {
                    player.sendOverlayMessage(Component.translatable(
                            TheurgyConstants.I18n.Message.MERCURIAL_WAND_CAPACITOR_SIDE_SUCCESS,
                            LogisticsConnectorSideCycler.sideName(side).withStyle(ChatFormatting.AQUA),
                            sideModeName(newMode).withStyle(ChatFormatting.GREEN)
                    ));
                }
            }
            return InteractionResult.SUCCESS;
        }

        return super.onItemUseFirst(stack, context);
    }

    @Override
    public void appendHUDText(Player pPlayer, HitResult pHitResult, ItemStack pStack, @Nullable Level pLevel, List<Component> pTooltipComponents) {
        if (pLevel == null || !(pHitResult instanceof BlockHitResult blockHitResult)) {
            return;
        }
        var blockEntity = pLevel.getBlockEntity(blockHitResult.getBlockPos());
        if (blockEntity instanceof LogisticsSideConfigurable sideConfigurable) {
            pTooltipComponents.add(LogisticsConnectorSideCycler.summaryMessage(sideConfigurable));
        } else if (blockEntity instanceof SideModeSetter sideModeSetter) {
            var side = blockHitResult.getDirection();
            var currentMode = sideModeSetter.getSideMode(side);
            var newMode = currentMode.next();
            pTooltipComponents.add(Component.translatable(
                    TheurgyConstants.I18n.Message.MERCURIAL_WAND_CAPACITOR_SIDE,
                    LogisticsConnectorSideCycler.sideName(side).withStyle(ChatFormatting.AQUA),
                    sideModeName(currentMode).withStyle(currentMode != newMode ? ChatFormatting.YELLOW : ChatFormatting.GREEN),
                    sideModeName(newMode).withStyle(ChatFormatting.GREEN)
            ));
        }
    }

    public static MutableComponent sideModeName(SideMode mode) {
        return Component.translatable("theurgy.side_mode." + mode.name().toLowerCase());
    }
}
