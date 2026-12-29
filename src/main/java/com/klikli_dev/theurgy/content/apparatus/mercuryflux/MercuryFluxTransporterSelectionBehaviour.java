// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.behaviour.selection.SelectionBehaviour;
import com.klikli_dev.theurgy.network.Networking;
import com.klikli_dev.theurgy.network.messages.MessageMercuryFluxEmitterSelection;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.util.ArrayList;

/**
 * Shared client-side target selection for emitter and relay items and blocks. Both share one instance so a target
 * selected while holding either item can be placed as either transporter.
 */
public class MercuryFluxTransporterSelectionBehaviour extends SelectionBehaviour<MercuryFluxTransporterSelectedPoint> {
    private static final MercuryFluxTransporterSelectionBehaviour INSTANCE = new MercuryFluxTransporterSelectionBehaviour();

    public static MercuryFluxTransporterSelectionBehaviour get() {
        return INSTANCE;
    }

    @Override
    public boolean onRightClickBlock(Level level, Player player, InteractionHand hand, BlockPos pos, Direction direction) {
        if (player.isShiftKeyDown()) {
            return false;
        }
        //Natural retarget gesture: select the new target first, then right-click the placed transporter to apply it.
        if (level.isClientSide() && this.currentItem != null && !this.selectedPoints.isEmpty()
                && level.getBlockState(pos).getBlock() instanceof MercuryFluxTransporterBlock transporter) {
            var points = new ArrayList<>(this.selectedPoints);
            var target = points.getFirst();
            Networking.sendToServer(new MessageMercuryFluxEmitterSelection(pos, points));
            var targetState = level.getBlockState(target.getBlockPos());
            player.sendOverlayMessage(Component.translatable(transporter.selectionSummaryKey(),
                    targetState.getBlock().getName()).withStyle(ChatFormatting.WHITE));
            this.selectedPoints.clear();
            return true;
        }
        return super.onRightClickBlock(level, player, hand, pos, direction);
    }

    @Override
    protected void displaySummary(BlockPos pos, Player player) {
        var state = player.level().getBlockState(pos);
        var block = state.getBlock();
        String noSelectionKey = block instanceof MercuryFluxTransporterBlock transporter
                ? transporter.selectionSummaryNoSelectionKey()
                : TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_MERCURY_FLUX_EMITTER_NO_SELECTION;
        if (this.selectedPoints.isEmpty()) {
            player.sendOverlayMessage(Component.translatable(noSelectionKey).withStyle(ChatFormatting.RED));
        } else {
            var target = this.selectedPoints.getFirst();
            var targetState = target.getBlockState();
            String summaryKey = block instanceof MercuryFluxTransporterBlock transporter
                    ? transporter.selectionSummaryKey()
                    : TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_MERCURY_FLUX_EMITTER;
            player.sendOverlayMessage(Component.translatable(summaryKey, targetState.getBlock().getName()).withStyle(ChatFormatting.WHITE));
        }
    }

    @Override
    protected void sendPlacementPacket(BlockPos pos) {
        Networking.sendToServer(new MessageMercuryFluxEmitterSelection(pos, this.selectedPoints));
    }

    @Override
    protected boolean isWithinRange(BlockPos referencePos, BlockPos selectedPos) {
        return MercuryFluxTransporterRange.isInRange(referencePos, selectedPos);
    }

    @Override
    public int getBlockRange() {
        return MercuryFluxTransporterBlockEntity.RANGE;
    }

    @Override
    public boolean canCreate(Level level, BlockPos pos, BlockState state) {
        if (!level.isLoaded(pos)) return false;
        return level.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, pos, state, null, null) != null || level.getCapability(Capabilities.Energy.BLOCK, pos, state, null, null) != null;
    }

    @Override
    protected MercuryFluxTransporterSelectedPoint create(Level level, BlockPos pos, BlockState state) {
        if (!this.canCreate(level, pos, state)) return null;
        if (!this.selectedPoints.isEmpty()) this.selectedPoints.clear();
        return new MercuryFluxTransporterSelectedPoint(level, pos, state);
    }

    @Override
    protected boolean isSelectionItem(ItemStack stack) {
        return stack.getItem() instanceof MercuryFluxTransporterBlockItem;
    }
}
