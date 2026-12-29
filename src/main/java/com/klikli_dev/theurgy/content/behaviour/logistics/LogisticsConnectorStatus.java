// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.logistics;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.extractor.LogisticsFluidExtractorBehaviour;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.extractor.LogisticsItemExtractorBehaviour;
import com.klikli_dev.theurgy.content.storage.FluidStorageHelper;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.LogisticsNetwork;
import com.klikli_dev.theurgy.logistics.LogisticsTransferSync;
import com.klikli_dev.theurgy.logistics.Wires;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jetbrains.annotations.Nullable;

/**
 * Server-side, on-demand status evaluation for item and fluid connectors. It is only called when a player looks at a
 * connector (in-world HUD requests and Jade server data), never every tick for every connector.
 */
public final class LogisticsConnectorStatus {

    private LogisticsConnectorStatus() {
    }

    public enum IdleReason {
        REDSTONE_DISABLED("redstone_disabled"),
        LEGACY_DISABLED("legacy_disabled"),
        NO_WIRE("no_wire"),
        NO_TARGET_CAPABILITY("no_target_capability"),
        NO_MATCHING_CONNECTOR("no_matching_connector"),
        NOTHING_TO_MOVE("nothing_to_move"),
        FILTER_BLOCKED("filter_blocked"),
        DESTINATIONS_FULL("destinations_full"),
        WAITING("waiting");

        private final String key;

        IdleReason(String key) {
            this.key = TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + key;
        }

        public String translationKey(LogisticsConnectorKind kind) {
            if (this == NO_TARGET_CAPABILITY) {
                return kind == LogisticsConnectorKind.FLUID
                        ? TheurgyConstants.I18n.Message.CONNECTOR_STATUS_NO_TANK
                        : TheurgyConstants.I18n.Message.CONNECTOR_STATUS_NO_INVENTORY;
            }
            return this.key;
        }

        public MutableComponent displayName(LogisticsConnectorKind kind) {
            return Component.translatable(this.translationKey(kind));
        }
    }

    public record ConnectorState(boolean transferring, IdleReason idleReason) {
        public boolean isIdle() {
            return !this.transferring && this.idleReason != null;
        }

        public Component stateLine(LogisticsConnectorKind kind) {
            if (this.transferring) {
                return Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_TRANSFERRING)
                        .withStyle(ChatFormatting.GREEN);
            }
            return this.idleReason == null
                    ? Component.translatable(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_WAITING).withStyle(ChatFormatting.YELLOW)
                    : this.idleReason.displayName(kind).withStyle(ChatFormatting.YELLOW);
        }

        public String stateTranslationKey(LogisticsConnectorKind kind) {
            if (this.transferring) {
                return TheurgyConstants.I18n.Message.CONNECTOR_STATUS_TRANSFERRING;
            }
            return this.idleReason == null
                    ? TheurgyConstants.I18n.Message.CONNECTOR_STATUS_WAITING
                    : this.idleReason.translationKey(kind);
        }
    }

    public static ConnectorState evaluate(LogisticsItemConnectorBlockEntity connector) {
        var level = connector.getLevel();
        if (level == null || level.isClientSide()) {
            return new ConnectorState(false, IdleReason.WAITING);
        }
        var leaf = connector.leafNode();
        var common = commonIdleReason(level, connector, leaf);
        if (common != null) {
            return new ConnectorState(false, common);
        }
        var side = connector.currentTargetSide();
        var targetPos = connector.targetPos();
        var targetCap = level.getCapability(leaf.capabilityType(), targetPos, side);
        if (targetCap == null) {
            return new ConnectorState(false, IdleReason.NO_TARGET_CAPABILITY);
        }
        var network = Logistics.get().getNetwork(leaf.globalPos());
        if (network == null) {
            return new ConnectorState(false, IdleReason.NO_WIRE);
        }
        if (!(leaf instanceof LogisticsItemExtractorBehaviour)) {
            if (!hasMatchingNode(network, leaf.capabilityType(), leaf.colour(), LeafNodeMode.EXTRACT, leaf.globalPos())) {
                return new ConnectorState(false, IdleReason.NO_MATCHING_CONNECTOR);
            }
            if (isTransferring(level, connector)) {
                return new ConnectorState(true, null);
            }
            return new ConnectorState(false, canItemTargetAcceptAnything(level, targetPos, side)
                    ? IdleReason.NOTHING_TO_MOVE : IdleReason.DESTINATIONS_FULL);
        }

        var extractor = (LogisticsItemExtractorBehaviour) leaf;
        if (!hasMatchingNode(network, leaf.capabilityType(), leaf.colour(), LeafNodeMode.INSERT, leaf.globalPos())) {
            return new ConnectorState(false, IdleReason.NO_MATCHING_CONNECTOR);
        }
        if (isTransferring(level, connector)) {
            return new ConnectorState(true, null);
        }
        if (extractor.insertTargets().isEmpty()) {
            return new ConnectorState(false, IdleReason.NO_TARGET_CAPABILITY);
        }

        boolean sourceHasAny = false;
        boolean passedExtractorFilter = false;
        boolean matchedTargetFilter = false;
        boolean couldInsert = false;

        for (int slot = 0; slot < targetCap.size(); slot++) {
            ItemStack stack = ItemUtil.getStack(targetCap, slot);
            if (stack.isEmpty()) {
                continue;
            }
            sourceHasAny = true;
            if (!extractor.filter().test(level, stack)) {
                continue;
            }
            passedExtractorFilter = true;
            for (var insertTarget : extractor.insertTargets()) {
                if (!insertTarget.inserter().enabled()) {
                    continue;
                }
                if (!insertTarget.inserter().filter().test(level, stack)) {
                    continue;
                }
                matchedTargetFilter = true;
                var insertCap = insertTarget.capability().getCapability();
                if (insertCap == null) {
                    continue;
                }
                var remaining = ItemUtil.insertItemReturnRemaining(insertCap, stack.copy(), true, null);
                if (remaining.getCount() < stack.getCount()) {
                    couldInsert = true;
                    break;
                }
            }
            if (couldInsert) {
                break;
            }
        }

        if (!sourceHasAny) {
            return new ConnectorState(false, IdleReason.NOTHING_TO_MOVE);
        }
        if (couldInsert) {
            return new ConnectorState(false, IdleReason.WAITING);
        }
        if (!passedExtractorFilter || !matchedTargetFilter) {
            return new ConnectorState(false, IdleReason.FILTER_BLOCKED);
        }
        return new ConnectorState(false, IdleReason.DESTINATIONS_FULL);
    }

    public static ConnectorState evaluate(LogisticsFluidConnectorBlockEntity connector) {
        var level = connector.getLevel();
        if (level == null || level.isClientSide()) {
            return new ConnectorState(false, IdleReason.WAITING);
        }
        var leaf = connector.leafNode();
        var common = commonIdleReason(level, connector, leaf);
        if (common != null) {
            return new ConnectorState(false, common);
        }
        var side = connector.currentTargetSide();
        var targetPos = connector.targetPos();
        var targetCap = level.getCapability(leaf.capabilityType(), targetPos, side);
        var extractor = leaf instanceof LogisticsFluidExtractorBehaviour fluidExtractor ? fluidExtractor : null;
        boolean worldSource = extractor != null && isWorldFluidSource(level, targetPos);
        if (targetCap == null && !worldSource) {
            return new ConnectorState(false, IdleReason.NO_TARGET_CAPABILITY);
        }
        var network = Logistics.get().getNetwork(leaf.globalPos());
        if (network == null) {
            return new ConnectorState(false, IdleReason.NO_WIRE);
        }
        if (extractor == null) {
            if (!hasMatchingNode(network, leaf.capabilityType(), leaf.colour(), LeafNodeMode.EXTRACT, leaf.globalPos())) {
                return new ConnectorState(false, IdleReason.NO_MATCHING_CONNECTOR);
            }
            if (isTransferring(level, connector)) {
                return new ConnectorState(true, null);
            }
            return new ConnectorState(false, canFluidTargetAcceptAnything(level, targetPos, side)
                    ? IdleReason.NOTHING_TO_MOVE : IdleReason.DESTINATIONS_FULL);
        }

        if (!hasMatchingNode(network, leaf.capabilityType(), leaf.colour(), LeafNodeMode.INSERT, leaf.globalPos())) {
            return new ConnectorState(false, IdleReason.NO_MATCHING_CONNECTOR);
        }
        if (isTransferring(level, connector)) {
            return new ConnectorState(true, null);
        }
        if (extractor.insertTargets().isEmpty()) {
            return new ConnectorState(false, IdleReason.NO_TARGET_CAPABILITY);
        }

        FluidStack sourceStack;
        if (worldSource) {
            sourceStack = new FluidStack(level.getFluidState(targetPos).getType(), extractor.extractionAmount());
        } else {
            sourceStack = FluidStorageHelper.drain(targetCap, extractor.extractionAmount(), true);
        }
        if (sourceStack.isEmpty()) {
            return new ConnectorState(false, IdleReason.NOTHING_TO_MOVE);
        }
        if (!extractor.filter().test(level, sourceStack)) {
            return new ConnectorState(false, IdleReason.FILTER_BLOCKED);
        }

        boolean matchedTargetFilter = false;
        boolean couldInsert = false;
        for (var insertTarget : extractor.insertTargets()) {
            if (!insertTarget.inserter().enabled()) {
                continue;
            }
            if (!insertTarget.inserter().filter().test(level, sourceStack)) {
                continue;
            }
            matchedTargetFilter = true;
            var insertCap = insertTarget.capability().getCapability();
            if (insertCap == null) {
                continue;
            }
            if (FluidStorageHelper.fill(insertCap, sourceStack, true) > 0) {
                couldInsert = true;
                break;
            }
        }
        if (couldInsert) {
            return new ConnectorState(false, IdleReason.WAITING);
        }
        return new ConnectorState(false, matchedTargetFilter ? IdleReason.DESTINATIONS_FULL : IdleReason.FILTER_BLOCKED);
    }

    private static boolean isTransferring(Level level, BlockEntity connector) {
        return LogisticsTransferSync.get().isConnectorActive(level, connector.getBlockPos());
    }

    private static @Nullable IdleReason commonIdleReason(Level level, BlockEntity connector, LeafNodeBehaviour<?, ?> leaf) {
        if (leaf.legacyDisabled()) {
            return IdleReason.LEGACY_DISABLED;
        }
        if (!leaf.enabled() || level.hasNeighborSignal(connector.getBlockPos())) {
            return IdleReason.REDSTONE_DISABLED;
        }
        if (Wires.get(level).getWires(connector.getBlockPos()).isEmpty()) {
            return IdleReason.NO_WIRE;
        }
        return null;
    }

    private static <T, C> boolean hasMatchingNode(LogisticsNetwork network, BlockCapability<T, C> capability,
                                                   @Nullable DyeColor colour, LeafNodeMode mode, GlobalPos self) {
        for (GlobalPos other : network.getLeafNodes(capability, colour)) {
            if (other.equals(self)) {
                continue;
            }
            var node = Logistics.get().getLeafNode(other, capability);
            if (node != null && node.mode() == mode && node.enabled()) {
                return true;
            }
        }
        return false;
    }

    private static boolean canItemTargetAcceptAnything(Level level, BlockPos targetPos, Direction side) {
        var handler = level.getCapability(CapabilityRegistry.ITEM_HANDLER, targetPos, side);
        if (handler == null) {
            return false;
        }
        for (int slot = 0; slot < handler.size(); slot++) {
            ItemResource resource = handler.getResource(slot);
            long capacity = handler.getCapacityAsLong(slot, resource);
            if (capacity <= 0) {
                capacity = handler.getCapacityAsLong(slot, ItemResource.EMPTY);
            }
            if (handler.getAmountAsLong(slot) < capacity) {
                return true;
            }
        }
        return false;
    }

    private static boolean canFluidTargetAcceptAnything(Level level, BlockPos targetPos, Direction side) {
        var handler = level.getCapability(CapabilityRegistry.FLUID_HANDLER, targetPos, side);
        if (handler == null) {
            return false;
        }
        for (int tank = 0; tank < handler.size(); tank++) {
            FluidResource resource = handler.getResource(tank);
            long capacity = handler.getCapacityAsLong(tank, resource);
            if (capacity <= 0) {
                capacity = handler.getCapacityAsLong(tank, FluidResource.EMPTY);
            }
            if (handler.getAmountAsLong(tank) < capacity) {
                return true;
            }
        }
        return false;
    }

    private static boolean isWorldFluidSource(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            return false;
        }
        FluidState state = level.getFluidState(pos);
        return !state.isEmpty() && state.isSource();
    }
}
