// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.item.mercurialwand;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideMode;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideModeSetter;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamTargets;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterLinkCheck;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterRange;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterSelectedPoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterStatus;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlockEntity;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorSideCycler;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsSideConfigurable;
import com.klikli_dev.theurgy.content.render.Color;
import com.klikli_dev.theurgy.content.render.itemhud.ItemHUDProvider;
import com.klikli_dev.theurgy.content.render.outliner.Outliner;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Acts directly on what it is pointed at: cycles the accessed side of logistics connectors, cycles the face mode of
 * mercury capacitors and batteries, and links mercury flux transmitters, relays, excitation coils and receivers.
 */
public class MercurialWandItem extends Item implements ItemHUDProvider {

    private static final Color LINK_OUTLINE_COLOR = new Color(0x78E8FF, false);

    public MercurialWandItem(Properties pProperties) {
        super(pProperties);
    }

    public static void onClientTick(Player player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof MercurialWandItem)) {
            stack = player.getOffhandItem();
            if (!(stack.getItem() instanceof MercurialWandItem)) {
                return;
            }
        }
        GlobalPos pending = getPendingLink(stack);
        if (pending == null || pending.dimension() != player.level().dimension()) {
            return;
        }
        Outliner.get().showAABB(pending, Shapes.block().bounds().move(pending.pos()), 1)
                .colored(LINK_OUTLINE_COLOR)
                .lineWidth(1 / 32f);
    }

    public static @Nullable GlobalPos getPendingLink(ItemStack stack) {
        return stack.get(DataComponentRegistry.MERCURIAL_WAND_LINK_POS.get());
    }

    public static void setPendingLink(ItemStack stack, @Nullable GlobalPos pos) {
        if (pos == null) {
            stack.remove(DataComponentRegistry.MERCURIAL_WAND_LINK_POS.get());
        } else {
            stack.set(DataComponentRegistry.MERCURIAL_WAND_LINK_POS.get(), pos);
        }
    }

    public static boolean isBeamSender(@Nullable BlockEntity blockEntity) {
        return blockEntity instanceof MercuryFluxTransporterBlockEntity
                || blockEntity instanceof ExcitationCoilBlockEntity;
    }

    public static boolean isBeamTarget(BlockState state) {
        return MercuryFluxBeamTargets.isValidTarget(state);
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (player.isShiftKeyDown() && getPendingLink(stack) != null) {
            setPendingLink(stack, null);
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_CANCELLED));
            }
            return InteractionResult.SUCCESS;
        }
        return super.use(level, player, usedHand);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        // onItemUseFirst is called BEFORE the block so we can configure or link the target without opening its GUI.
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        BlockEntity blockEntity = level.getBlockEntity(pos);
        Player player = context.getPlayer();

        // Sneak-click cancels any pending mercury flux link.
        if (player != null && player.isShiftKeyDown() && getPendingLink(stack) != null) {
            setPendingLink(stack, null);
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_CANCELLED));
            }
            return InteractionResult.SUCCESS;
        }

        // Mercury flux beam linking: transmitters, relays, excitation coils and receivers.
        boolean clickedSender = isBeamSender(blockEntity);
        boolean clickedTarget = isBeamTarget(state);
        GlobalPos pending = getPendingLink(stack);

        if (clickedSender || clickedTarget) {
            return this.handleBeamLinkClick(stack, level, pos, state, blockEntity, player, pending, clickedSender, clickedTarget);
        }

        if (pending != null && !(blockEntity instanceof LogisticsSideConfigurable)
                && pending.dimension() == level.dimension()
                && level.hasChunkAt(pending.pos())
                && isBeamSender(level.getBlockEntity(pending.pos()))
                && MercuryFluxBeamTargets.needsReceiver(level, pos, state)) {
            if (!level.isClientSide() && player != null) {
                player.sendOverlayMessage(MercuryFluxTransporterStatus.NEEDS_RECEIVER.displayName());
            }
            return InteractionResult.FAIL;
        }

        if (blockEntity instanceof LogisticsSideConfigurable sideConfigurable) {
            if (!level.isClientSide()) {
                var result = LogisticsConnectorSideCycler.cycle(sideConfigurable);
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

    private InteractionResult handleBeamLinkClick(ItemStack stack, Level level, BlockPos clickedPos, BlockState clickedState,
                                                  @Nullable BlockEntity clickedBe, @Nullable Player player,
                                                  @Nullable GlobalPos pending, boolean clickedSender, boolean clickedTarget) {
        if (pending == null) {
            setPendingLink(stack, GlobalPos.of(level.dimension(), clickedPos));
            if (!level.isClientSide() && player != null) {
                player.sendOverlayMessage(Component.translatable(
                        TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_START,
                        clickedState.getBlock().getName().withStyle(ChatFormatting.AQUA)
                ));
            }
            return InteractionResult.SUCCESS;
        }

        if (pending.dimension() != level.dimension()) {
            if (!level.isClientSide() && player != null) {
                player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_WRONG_DIMENSION)
                        .withStyle(ChatFormatting.RED));
            }
            return InteractionResult.FAIL;
        }

        BlockPos firstPos = pending.pos();
        if (firstPos.equals(clickedPos)) {
            setPendingLink(stack, null);
            if (!level.isClientSide() && player != null) {
                player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_CANCELLED));
            }
            return InteractionResult.SUCCESS;
        }

        if (!level.hasChunkAt(firstPos)) {
            setPendingLink(stack, GlobalPos.of(level.dimension(), clickedPos));
            if (!level.isClientSide() && player != null) {
                player.sendOverlayMessage(Component.translatable(
                        TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_START,
                        clickedState.getBlock().getName().withStyle(ChatFormatting.AQUA)
                ));
            }
            return InteractionResult.SUCCESS;
        }

        BlockState firstState = level.getBlockState(firstPos);
        BlockEntity firstBe = level.getBlockEntity(firstPos);
        boolean firstSender = isBeamSender(firstBe);
        boolean firstTarget = isBeamTarget(firstState);

        if (!firstSender && !firstTarget) {
            // The previously selected block was removed or replaced; start fresh with the new click.
            setPendingLink(stack, GlobalPos.of(level.dimension(), clickedPos));
            if (!level.isClientSide() && player != null) {
                player.sendOverlayMessage(Component.translatable(
                        TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_START,
                        clickedState.getBlock().getName().withStyle(ChatFormatting.AQUA)
                ));
            }
            return InteractionResult.SUCCESS;
        }

        BlockPos senderPos;
        BlockEntity senderBe;
        BlockState senderState;
        BlockPos targetPos;
        BlockState targetState;

        if (firstSender && clickedTarget) {
            senderPos = firstPos;
            senderBe = firstBe;
            senderState = firstState;
            targetPos = clickedPos;
            targetState = clickedState;
        } else if (firstTarget && clickedSender) {
            senderPos = clickedPos;
            senderBe = clickedBe;
            senderState = clickedState;
            targetPos = firstPos;
            targetState = firstState;
        } else {
            setPendingLink(stack, null);
            if (!level.isClientSide() && player != null) {
                player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_INVALID_PAIR)
                        .withStyle(ChatFormatting.RED));
            }
            return InteractionResult.FAIL;
        }

        if (!MercuryFluxTransporterRange.isInRange(senderPos, targetPos)) {
            if (!level.isClientSide() && player != null) {
                player.sendOverlayMessage(Component.translatable(
                        TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_OUT_OF_RANGE,
                        MercuryFluxTransporterBlockEntity.RANGE
                ).withStyle(ChatFormatting.RED));
            }
            return InteractionResult.FAIL;
        }

        if (senderBe instanceof MercuryFluxTransporterBlockEntity
                && MercuryFluxTransporterLinkCheck.wouldCreateLoop(level, senderPos, targetPos)) {
            if (!level.isClientSide() && player != null) {
                player.sendOverlayMessage(MercuryFluxTransporterStatus.LOOP.displayName());
            }
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide()) {
            if (senderBe instanceof MercuryFluxTransporterBlockEntity transporter) {
                transporter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(targetPos)));
            } else if (senderBe instanceof ExcitationCoilBlockEntity coil) {
                coil.setBeamTarget(targetPos);
            }
            if (player != null) {
                player.sendOverlayMessage(Component.translatable(
                        TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_SUCCESS,
                        senderState.getBlock().getName().withStyle(ChatFormatting.AQUA),
                        targetState.getBlock().getName().withStyle(ChatFormatting.GREEN)
                ));
            }
        }
        setPendingLink(stack, null);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull TooltipDisplay tooltipDisplay,
                                @NotNull Consumer<Component> tooltipAdder, @NotNull TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, tooltipFlag);
        GlobalPos pending = getPendingLink(stack);
        if (pending != null) {
            tooltipAdder.accept(Component.translatable(
                    TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_HUD_PENDING,
                    Component.literal("[" + pending.pos().toShortString() + "]").withStyle(ChatFormatting.AQUA)
            ).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void appendHUDText(Player pPlayer, HitResult pHitResult, ItemStack pStack, @Nullable Level pLevel, List<Component> pTooltipComponents) {
        if (pLevel == null || !(pHitResult instanceof BlockHitResult blockHitResult)) {
            return;
        }
        BlockPos pos = blockHitResult.getBlockPos();
        BlockState state = pLevel.getBlockState(pos);
        BlockEntity blockEntity = pLevel.getBlockEntity(pos);

        GlobalPos pending = getPendingLink(pStack);
        if (pending != null) {
            if (pending.dimension() != pLevel.dimension()) {
                pTooltipComponents.add(Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_WRONG_DIMENSION)
                        .withStyle(ChatFormatting.RED));
                return;
            }
            boolean inRange = MercuryFluxTransporterRange.isInRange(pending.pos(), pos);
            int distance = (int) Math.round(Math.sqrt(pending.pos().distSqr(pos)));
            pTooltipComponents.add(Component.translatable(
                    TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_HUD_PENDING,
                    Component.literal("[" + pending.pos().toShortString() + "] (" + distance + "/" + MercuryFluxTransporterBlockEntity.RANGE + ")")
                            .withStyle(inRange ? ChatFormatting.AQUA : ChatFormatting.RED)
            ));
            return;
        }

        if (isBeamSender(blockEntity) || isBeamTarget(state)) {
            pTooltipComponents.add(Component.translatable(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_HUD_PROMPT)
                    .withStyle(ChatFormatting.GRAY));
            return;
        }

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
