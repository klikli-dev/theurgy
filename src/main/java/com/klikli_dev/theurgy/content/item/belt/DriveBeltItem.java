// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.item.belt;

import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.relay.MotionRelayBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belts;
import com.klikli_dev.theurgy.logistics.WireEndPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Drive belt: click one pulley, then another one to link them. Clicking the same pair again removes the belt and
 * gives the item back. Sneaking clears the selected first end.
 * <p>
 * Each belt uses one item. The first end is stored on the stack like a wire end point.
 */
public class DriveBeltItem extends Item {

    public DriveBeltItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (player == null) {
            return InteractionResult.PASS;
        }

        BlockPos clicked = context.getClickedPos();
        if (player.isShiftKeyDown()) {
            WireEndPoint.removeFrom(stack);
            this.message(level, player, "theurgy.belt.cleared");
            return InteractionResult.SUCCESS;
        }

        WireEndPoint stored = WireEndPoint.load(stack);
        if (level.getBlockState(clicked).getBlock() instanceof MotionRelayBlock relayBlock) {
            this.message(level, player, relayBlock instanceof AxleBlock ? "theurgy.belt.hint_axle" : "theurgy.belt.hint_gearbox");
            return InteractionResult.FAIL;
        }
        if (!BeltRules.isEndpoint(level, clicked)) {
            if (stored == null) {
                return InteractionResult.PASS;
            }
            this.message(level, player, BeltRules.Rejection.INVALID_TARGET.translationKey());
            return InteractionResult.FAIL;
        }

        if (stored == null) {
            if (!level.isClientSide()) {
                new WireEndPoint(clicked, level.dimension()).save(stack);
                this.message(level, player, "theurgy.belt.first_endpoint");
            }
            return InteractionResult.SUCCESS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        return this.link(serverLevel, player, stack, stored, clicked);
    }

    private InteractionResult link(ServerLevel level, Player player, ItemStack stack, WireEndPoint stored, BlockPos clicked) {
        if (!stored.level().equals(level.dimension()) || !BeltRules.isEndpoint(level, stored.pos())) {
            WireEndPoint.removeFrom(stack);
            this.message(level, player, BeltRules.Rejection.INVALID_TARGET.translationKey());
            return InteractionResult.FAIL;
        }

        BlockPos from = stored.pos();
        Belts belts = Belts.get(level);
        Belt existing = findBelt(belts, from, clicked);
        if (existing != null) {
            belts.remove(level, existing);
            WireEndPoint.removeFrom(stack);
            this.giveBack(player);
            this.message(level, player, "theurgy.belt.removed");
            return InteractionResult.SUCCESS;
        }

        BeltRules.Rejection rejection = BeltRules.validate(level, from, clicked);
        if (rejection != null) {
            this.message(level, player, rejection.translationKey());
            return InteractionResult.FAIL;
        }

        belts.add(level, new Belt(from, clicked));
        WireEndPoint.removeFrom(stack);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        this.message(level, player, "theurgy.belt.linked");
        return InteractionResult.SUCCESS;
    }

    /**
     * Gives one belt back to the player after a link is removed. The stack in hand keeps its count, so it can never grow
     * past its maximum. The belt goes to the inventory, or on the ground if the inventory is full.
     */
    public void giveBack(Player player) {
        if (player.getAbilities().instabuild) {
            return;
        }
        ItemStack belt = new ItemStack(this);
        if (!player.getInventory().add(belt)) {
            player.drop(belt, false);
        }
    }

    private static @Nullable Belt findBelt(Belts belts, BlockPos from, BlockPos to) {
        for (Belt belt : belts.at(from)) {
            if (belt.other(from).equals(to)) {
                return belt;
            }
        }
        return null;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            WireEndPoint.removeFrom(player.getItemInHand(hand));
            this.message(level, player, "theurgy.belt.cleared");
            return InteractionResult.SUCCESS;
        }
        return super.use(level, player, hand);
    }

    private void message(Level level, Player player, String key) {
        if (!level.isClientSide()) {
            player.sendOverlayMessage(Component.translatable(key));
        }
    }
}
