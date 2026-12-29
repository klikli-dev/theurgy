// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.item.wire;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasLeafNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import com.klikli_dev.theurgy.content.render.Color;
import com.klikli_dev.theurgy.content.render.itemhud.ItemHUDProvider;
import com.klikli_dev.theurgy.content.render.outliner.Outliner;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.Wire;
import com.klikli_dev.theurgy.logistics.WireEndPoint;
import com.klikli_dev.theurgy.logistics.WireLinkState;
import com.klikli_dev.theurgy.logistics.Wires;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public class WireItem extends Item implements ItemHUDProvider {

    private final int maxRange;

    public WireItem(Properties pProperties, int maxRange) {
        super(pProperties);
        this.maxRange = maxRange;
    }

    public static void onClientTick(Player player) {
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof WireItem))
            return;

        var wirePoint = WireEndPoint.load(stack);
        if (wirePoint == null || wirePoint.level() != player.level().dimension())
            return;

        Outliner.get().showAABB(wirePoint,
                Shapes.block().bounds().move(wirePoint.pos()), 1).colored(Color.YELLOW).lineWidth(1 / 32f);
    }

    public int maxRange() {
        return this.maxRange;
    }

    public static int distance(BlockPos from, BlockPos to) {
        return from.distManhattan(to);
    }

    @Override
    public @NotNull InteractionResult useOn(UseOnContext pContext) {
        var stack = pContext.getItemInHand();
        var player = Objects.requireNonNull(pContext.getPlayer());
        var level = pContext.getLevel();

        //Sneak-click cancels a chosen start point on any block, including another connector.
        if (player.isShiftKeyDown()) {
            if (WireEndPoint.load(stack) != null) {
                WireEndPoint.removeFrom(stack);
                if (!level.isClientSide()) {
                    player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.WIRE_CANCELLED));
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.FAIL;
        }

        if (!this.isWireEndPoint(pContext)) {
            return InteractionResult.FAIL;
        }

        var wirePoint = WireEndPoint.load(stack);
        if (wirePoint == null) {
            this.storeWireEndPoint(pContext);
            return InteractionResult.SUCCESS;
        }

        var pos = pContext.getClickedPos();
        var existingWire = this.getWire(pContext, wirePoint);
        var state = WireLinkState.forEndpoint(wirePoint.level(), level.dimension(), wirePoint.pos(), pos, existingWire, this.maxRange);
        return switch (state) {
            case WRONG_DIMENSION -> {
                if (!level.isClientSide()) {
                    player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.WIRE_WRONG_DIMENSION)
                            .withStyle(ChatFormatting.RED));
                }
                yield InteractionResult.FAIL;
            }
            case SAME_BLOCK -> {
                if (!level.isClientSide()) {
                    player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.WIRE_SAME_BLOCK)
                            .withStyle(ChatFormatting.RED));
                }
                yield InteractionResult.FAIL;
            }
            case OUT_OF_RANGE -> {
                if (!level.isClientSide()) {
                    int distance = distance(wirePoint.pos(), pos);
                    player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.WIRE_TOO_FAR,
                            distance, this.maxRange).withStyle(ChatFormatting.RED));
                }
                yield InteractionResult.FAIL;
            }
            case REMOVE -> this.disconnectWire(pContext, existingWire);
            case CONNECT -> this.connectWire(pContext, wirePoint);
        };
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand usedHand) {
        if (usedHand == InteractionHand.MAIN_HAND && player.isShiftKeyDown()) {
            var stack = player.getMainHandItem();
            if (WireEndPoint.load(stack) != null) {
                WireEndPoint.removeFrom(stack);
                if (!level.isClientSide()) {
                    player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.WIRE_CANCELLED));
                }
                return InteractionResult.SUCCESS;
            }
        }

        return super.use(level, player, usedHand);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull TooltipDisplay tooltipDisplay, @NotNull Consumer<Component> tooltipAdder, @NotNull TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, tooltipFlag);

        var wirePoint = WireEndPoint.load(stack);
        if (wirePoint != null) {
            tooltipAdder.accept(Component.translatable(
                    stack.getItem().getDescriptionId() + TheurgyConstants.I18n.Tooltip.DYNMIC_SUFFIX,
                    Component.literal("[" + wirePoint.pos().toShortString() + "]").withStyle(ChatFormatting.GREEN)
            ).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void appendHUDText(Player player, HitResult hitResult, ItemStack stack, @Nullable Level level, List<Component> lines) {
        if (level == null || !(stack.getItem() instanceof WireItem wireItem)) {
            return;
        }
        var wirePoint = WireEndPoint.load(stack);
        if (wirePoint == null) {
            return;
        }
        if (wirePoint.level() != level.dimension()) {
            lines.add(Component.translatable(TheurgyConstants.I18n.Message.WIRE_WRONG_DIMENSION).withStyle(ChatFormatting.RED));
            return;
        }
        if (hitResult instanceof BlockHitResult blockHitResult) {
            int distance = distance(wirePoint.pos(), blockHitResult.getBlockPos());
            lines.add(Component.translatable(TheurgyConstants.I18n.Message.WIRE_DISTANCE, distance, wireItem.maxRange)
                    .withStyle(distance <= wireItem.maxRange ? ChatFormatting.GRAY : ChatFormatting.RED));
        }
    }

    protected Wire getWire(UseOnContext pContext, WireEndPoint wireEndPoint) {
        if (wireEndPoint.level() != pContext.getLevel().dimension())
            return null; //theoretically we could have a wire in place in the same spot in another dimension

        return Wires.get(pContext.getLevel()).getWire(wireEndPoint.pos(), pContext.getClickedPos());
    }

    protected boolean isWireEndPoint(UseOnContext pContext) {
        var level = pContext.getLevel();
        var pos = pContext.getClickedPos();

        return level.getBlockState(pos).getBlock() instanceof HasWireEndPoint;
    }

    protected InteractionResult connectWire(UseOnContext pContext, WireEndPoint wireEndPoint) {
        var pos = pContext.getClickedPos();
        var stack = pContext.getItemInHand();
        var player = Objects.requireNonNull(pContext.getPlayer());
        WireEndPoint.removeFrom(stack);

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        var level = pContext.getLevel();
        Wires.get(level).addWire(new Wire(wireEndPoint.pos(), pos));

        if (!level.isClientSide()) {
            var posA = GlobalPos.of(level.dimension(), pos);
            var posB = GlobalPos.of(wireEndPoint.level(), wireEndPoint.pos());
            Logistics.get().add(posA, posB);

            if (level.getBlockEntity(posA.pos()) instanceof HasLeafNodeBehaviour<?, ?> blockEntity) {
                blockEntity.leafNodes().forEach(Logistics.get()::add);
            }

            if (level.getBlockEntity(posB.pos()) instanceof HasLeafNodeBehaviour<?, ?> blockEntity) {
                blockEntity.leafNodes().forEach(Logistics.get()::add);
            }

            player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.WIRE_CONNECTED,
                    distance(wireEndPoint.pos(), pos)).withStyle(ChatFormatting.GREEN));
        }

        return InteractionResult.SUCCESS;
    }

    protected InteractionResult disconnectWire(UseOnContext pContext, Wire wire) {
        var stack = pContext.getItemInHand();
        var player = Objects.requireNonNull(pContext.getPlayer());

        WireEndPoint.removeFrom(stack); //removing the wire should also remove the stored wire endpoint, otherwise our next click creates a new wire from the start of this old wire.

        if (!player.getAbilities().instabuild) {
            stack.grow(1); //return the wire item
        }

        var level = pContext.getLevel();

        Wires.get(level).removeWire(wire);
        if (!level.isClientSide()) {
            var posA = GlobalPos.of(level.dimension(), wire.from());
            var posB = GlobalPos.of(level.dimension(), wire.to());
            Logistics.get().remove(posA, posB);
            player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.WIRE_REMOVED)
                    .withStyle(ChatFormatting.GREEN));
        }

        return InteractionResult.SUCCESS;
    }

    protected InteractionResult storeWireEndPoint(UseOnContext pContext) {
        var stack = pContext.getItemInHand();
        var player = Objects.requireNonNull(pContext.getPlayer());
        var wirePoint = new WireEndPoint(pContext.getClickedPos(), pContext.getLevel().dimension());
        wirePoint.save(stack);

        if (!pContext.getLevel().isClientSide()) {
            player.sendOverlayMessage(Component.translatable(TheurgyConstants.I18n.Message.WIRE_START_CHOSEN,
                    wirePoint.pos().getX(), wirePoint.pos().getY(), wirePoint.pos().getZ()).withStyle(ChatFormatting.GREEN));
        }

        return InteractionResult.SUCCESS;
    }
}
