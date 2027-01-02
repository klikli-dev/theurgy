// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPool;
import com.klikli_dev.theurgy.content.apparatus.multiblock.powerplant.PowerPlant;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Base class for the block entity of a machine's controller block.
 * <p>
 * A controller is also a part of its network (it has a role), so it extends {@link ApparatusPartBlockEntity}.
 * <p>
 * The controller scans its network when it is dirty (a neighbouring pipe or apparatus changed) and at least every
 * {@link #RESCAN_INTERVAL_TICKS} ticks as a safety net. If it is the master of its machine type, it links all parts
 * of the network to itself. Subclasses define the machine type via {@link #getMachineType()}; validity checks and
 * diagnostics come for free. Recipe and stage logic is added by subclasses.
 * <p>
 * Multiple controllers of the same machine type in one network are instances of the same machine (e.g. parallel
 * kilns). Only the master processes; the others delegate to it via {@link #getMaster()}.
 */
public abstract class ApparatusControllerBlockEntity extends ApparatusPartBlockEntity {

    public static final int RESCAN_INTERVAL_TICKS = 100;

    @Nullable
    private ApparatusNetwork lastScan;
    private boolean dirty = true;
    private int ticksSinceScan = 0;
    private boolean master = false;
    @Nullable
    private BlockPos masterPos;
    private Set<BlockPos> linkedParts = Collections.emptySet();

    public ApparatusControllerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * @return the status lines of the running machine (stage times, bottleneck, blockers). Shown by the diagnostics
     * after the validity report. Empty by default.
     */
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        return Collections.emptyList();
    }

    /**
     * @return overall crafting progress in {@code [0, 1]} for the crosshair HUD, or {@code -1} when idle.
     */
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        return -1.0F;
    }

    /**
     * @return an optional concise runtime blocker for {@code lookedAtPos} shown on the crosshair HUD when the machine is valid and stalled.
     */
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        return Optional.empty();
    }

    /**
     * @return true while this multiblock is actively operating (even in a stage that does not currently draw motion),
     * used to keep connected pulley branches visually running without adding demand or fuel burn.
     */
    public boolean isApparatusOperating(ApparatusNetwork network) {
        return false;
    }

    /**
     * @return the machine type this controller represents. Controllers of the same type in one network are instances
     * of the same machine (e.g. parallel kilns), and one of them is elected master.
     */
    public abstract ApparatusMachineType getMachineType();

    /**
     * Marks the network as changed; the controller rescans on its next tick.
     */
    public void markNetworkDirty() {
        this.dirty = true;
    }

    /**
     * General hook called by linked apparatus parts when their configuration or contents changed.
     * Forwards the notification to the elected master controller of the same machine type.
     */
    public void onApparatusPartChanged() {
        ApparatusControllerBlockEntity master = this.getMaster();
        if (master != null) {
            master.onMasterPartChanged();
        }
    }

    /**
     * Called on the elected master controller when any linked part changed. Subclasses with cached machine state
     * (for example a resolved recipe profile) override this to invalidate it.
     */
    protected void onMasterPartChanged() {
        this.markNetworkDirty();
    }

    public static void tickServer(Level level, BlockPos pos, BlockState state, ApparatusControllerBlockEntity controller) {
        controller.serverTick();
    }

    protected void serverTick() {
        this.ticksSinceScan++;
        if (this.dirty || this.ticksSinceScan >= RESCAN_INTERVAL_TICKS) {
            this.rescan();
        }

    }

    /**
     * Motion is not distributed by controllers, see {@link MotionGroups}.
     *
     * @return the result of the last motion group tick that included a part of this network, or null if none did
     */
    public @Nullable MotionPool.Result getLastMotion() {
        return this.lastScan == null ? null : MotionGroups.lastResultFor(this.level, this.lastScan.getParts());
    }

    /**
     * Scans the network, elects the master and links or unlinks parts accordingly.
     */
    public void rescan() {
        this.dirty = false;
        this.ticksSinceScan = 0;

        if (this.level == null || this.level.isClientSide()) {
            return;
        }

        ApparatusNetwork scan = ApparatusNetwork.scan(this.level, List.of(this.getBlockPos()), ApparatusNetwork.MAX_SIZE);
        this.lastScan = scan;
        this.master = scan.isMasterController(this.getMachineType().id(), this.getBlockPos());
        this.masterPos = scan.hasMixedMachines() ? null : scan.getMasterController(this.getMachineType().id()).orElse(null);

        Set<BlockPos> newLinks = this.master ? new HashSet<>(scan.getParts()) : Collections.emptySet();
        for (BlockPos oldPart : this.linkedParts) {
            if (!newLinks.contains(oldPart)) {
                this.unlinkPart(oldPart);
            }
        }
        for (BlockPos part : newLinks) {
            this.linkPart(part);
        }
        this.linkedParts = newLinks;
    }

    @Override
    public void setRemoved() {
        for (BlockPos part : this.linkedParts) {
            this.unlinkPart(part);
        }
        this.linkedParts = Collections.emptySet();
        super.setRemoved();
    }

    private void linkPart(BlockPos partPos) {
        if (this.level != null && this.level.hasChunkAt(partPos) && this.level.getBlockEntity(partPos) instanceof ApparatusPart part) {
            part.setControllerPos(this.getBlockPos());
        }
    }

    private void unlinkPart(BlockPos partPos) {
        if (this.level != null && this.level.hasChunkAt(partPos) && this.level.getBlockEntity(partPos) instanceof ApparatusPart part
                && this.getBlockPos().equals(part.getControllerPos())) {
            part.setControllerPos(null);
        }
    }

    public boolean isMaster() {
        return this.master;
    }

    /**
     * @return true if the given master controller is actively driving this controller in a complete,
     * unmixed network that includes this controller's position under its apparatus role.
     * Non-master controllers should only reset their own active state when this returns false.
     */
    protected boolean isDrivenByMaster(@Nullable ApparatusControllerBlockEntity master) {
        if (master == null || this.level == null) {
            return false;
        }
        ApparatusNetwork masterScan = master.getLastScan();
        return masterScan != null && masterScan.isComplete() && !masterScan.hasMixedMachines()
                && masterScan.getPartsWithRole(this.getApparatusRole()).contains(this.worldPosition);
    }

    /**
     * @return the elected master controller of this machine type in the same network, or null if there is none
     * (not scanned yet, mixed machines, or the master is not loaded). Returns this controller if it is the master.
     */
    public @Nullable ApparatusControllerBlockEntity getMaster() {
        if (this.masterPos == null) {
            return null;
        }
        if (this.masterPos.equals(this.getBlockPos())) {
            return this;
        }
        if (this.level == null || !this.level.hasChunkAt(this.masterPos)) {
            return null;
        }
        return this.level.getBlockEntity(this.masterPos) instanceof ApparatusControllerBlockEntity controller
                && controller.getMachineType().id().equals(this.getMachineType().id()) ? controller : null;
    }

    /**
     * @return the result of the last scan, or null if the controller has not scanned yet
     */
    public @Nullable ApparatusNetwork getLastScan() {
        return this.lastScan;
    }

    /**
     * Checks the network against the machine type.
     *
     * @return the status with all problems found
     */
    public ApparatusStatus evaluate(ApparatusNetwork network) {
        ApparatusMachineType type = this.getMachineType();
        List<Component> problems = new ArrayList<>();

        switch (network.getStatus()) {
            case NOT_LOADED -> problems.add(Component.translatable("theurgy.apparatus.diagnostic.not_loaded").withStyle(ChatFormatting.RED));
            case TOO_LARGE -> problems.add(Component.translatable("theurgy.apparatus.diagnostic.too_large", ApparatusNetwork.MAX_SIZE).withStyle(ChatFormatting.RED));
            case COMPLETE -> {
            }
        }

        if (network.hasMixedMachines()) {
            boolean withPowerPlant = network.getMachineType(PowerPlant.ID).isPresent();
            if (withPowerPlant) {
                problems.add(Component.translatable(PowerPlant.MIXED_MESSAGE).withStyle(ChatFormatting.RED));
            } else {
                List<Component> names = new ArrayList<>();
                for (ApparatusMachineType other : network.getMachineTypes()) {
                    names.add(other.displayName());
                }
                problems.add(Component.translatable("theurgy.apparatus.diagnostic.mixed_machines", joinNames(names)).withStyle(ChatFormatting.RED));
            }
        }

        for (Map.Entry<ApparatusRole, Integer> required : type.requiredRoles().entrySet()) {
            int count = network.getPartsWithRole(required.getKey()).size();
            if (count < required.getValue()) {
                problems.add(Component.translatable("theurgy.apparatus.diagnostic.missing_role",
                        required.getKey().displayName(), count, required.getValue()).withStyle(ChatFormatting.RED));
            }
        }

        for (ApparatusMachineType.AdjacencyRule rule : type.adjacencyRules()) {
            Set<BlockPos> targets = network.getPartsWithRole(rule.target());
            for (BlockPos source : network.getPartsWithRole(rule.source())) {
                Direction worldDirection = (this.level != null && this.level.hasChunkAt(source))
                        ? rule.worldDirection(this.level.getBlockState(source))
                        : rule.direction();
                BlockPos neighbour = source.relative(worldDirection);
                if (!targets.contains(neighbour)) {
                    problems.add(Component.translatable("theurgy.apparatus.diagnostic.adjacency",
                            rule.source().displayName(), format(source), rule.target().displayName(), worldDirection.getSerializedName())
                            .withStyle(ChatFormatting.RED));
                }
            }
        }

        if (this.level != null) {
            List<BlockPos> sortedApparatus = new ArrayList<>(network.getApparatus());
            sortedApparatus.sort(Comparator.naturalOrder());
            for (BlockPos pos : sortedApparatus) {
                if (!this.level.hasChunkAt(pos)) {
                    continue;
                }
                BlockState state = this.level.getBlockState(pos);
                if (state.getBlock() instanceof ApparatusBlock apparatus
                        && apparatus.requiresPipeConnection()
                        && !ApparatusNetwork.hasDirectPipe(this.level, pos)) {
                    problems.add(Component.translatable("theurgy.apparatus.diagnostic.needs_pipe",
                            state.getBlock().getName(), format(pos)).withStyle(ChatFormatting.RED));
                }
            }
        }

        return new ApparatusStatus(problems.isEmpty(), problems);
    }

    private static Component joinNames(List<Component> names) {
        MutableComponent result = Component.empty();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                result.append(", ");
            }
            result.append(names.get(i));
        }
        return result;
    }

    static String format(BlockPos pos) {
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }

    /**
     * @param valid    true if the network is complete and has no problems
     * @param problems translatable descriptions of the problems, empty if valid
     */
    public record ApparatusStatus(boolean valid, List<Component> problems) {
    }
}
