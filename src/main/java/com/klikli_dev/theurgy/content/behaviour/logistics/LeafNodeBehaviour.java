// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.logistics;

import com.klikli_dev.theurgy.content.behaviour.filter.Filter;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.common.util.Lazy;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A leaf node in the logistics graph is a node that interfaces with one or more target block entities - or rather, their capabilities.
 */
public abstract class LeafNodeBehaviour<T, C> {
    protected BlockEntity blockEntity;
    protected Lazy<GlobalPos> globalPos;
    protected BlockCapability<T, C> capabilityType;
    protected Filter filter;

    /**
     * The block this node makes accessible to the network (e.g. by being attached to a block).
     * Child node behaviours can e.g. build insert/extract target lists from this list.
     * <p>
     * For the most basic leaf nodes the target list is simply the block they are attached to.
     */
    protected List<BlockPos> targets;

    /**
     * The colour sub-network this node belongs to. {@code null} is the uncoloured sub-network.
     */
    protected @Nullable DyeColor colour;

    /**
     * Optional override for the side of the target block that is accessed. If {@code null}, the block's
     * facing property is used.
     */
    protected @Nullable Direction directionOverride;

    /**
     * Legacy latch for nodes that were disabled with the removed wand toggle before colour-based connectors
     * replaced it. Such nodes stay switched off until they receive a redstone signal, so they never silently
     * start moving resources after conversion.
     */
    protected boolean legacyDisabled;

    /**
     * Cached redstone state at the block position. Updated by block entity neighbour/load hooks so
     * network invalidation during chunk unload never has to query the level (which could load chunks).
     */
    protected boolean redstonePowered;

    /**
     * Whether this node is currently registered as active in the logistics network. Used to detect
     * redstone on/off transitions and colour changes while disabled.
     */
    private boolean lastKnownEnabled = true;

    public LeafNodeBehaviour(BlockEntity blockEntity, BlockCapability<T, C> capabilityType) {
        this.blockEntity = blockEntity;
        this.globalPos = Lazy.of(() -> GlobalPos.of(this.level().dimension(), this.blockEntity.getBlockPos())); //will be initialized lazily
        this.capabilityType = capabilityType;
        this.targets = new ArrayList<>();
        this.colour = null;
        this.filter = Filter.empty();
    }

    public Level level() {
        return this.blockEntity.getLevel();
    }

    public GlobalPos globalPos() {
        return this.globalPos.get();
    }

    public Filter filter() {
        return this.filter;
    }

    public void filter(Filter filter) {
        this.filter = filter;
    }

    public boolean hasRedstoneSignal() {
        return this.redstonePowered;
    }

    public boolean updateRedstonePowered(boolean powered) {
        boolean changed = this.redstonePowered != powered;
        this.redstonePowered = powered;
        return changed;
    }

    /**
     * Whether this node is currently allowed to operate. A redstone signal switches it off, and a converted
     * legacy disabled node stays off until it receives a redstone signal.
     */
    public boolean enabled() {
        return !this.legacyDisabled && !this.hasRedstoneSignal();
    }

    public boolean legacyDisabled() {
        return this.legacyDisabled;
    }

    public void legacyDisabled(boolean legacyDisabled) {
        this.legacyDisabled = legacyDisabled;
    }

    /**
     * Clears the legacy disabled latch once the node receives a redstone signal. The node remains switched
     * off while that signal is present and resumes when the signal is removed.
     *
     * @return true if the latch was cleared and persistence should be updated.
     */
    public boolean clearLegacyDisabledIfPowered() {
        if (this.legacyDisabled && this.hasRedstoneSignal()) {
            this.legacyDisabled = false;
            return true;
        }
        return false;
    }

    /**
     * Re-evaluates the enabled state after a neighbour or chunk load change and updates network membership.
     */
    public void refreshEnabledState() {
        boolean enabled = this.enabled();
        if (enabled == this.lastKnownEnabled) {
            return;
        }
        this.lastKnownEnabled = enabled;
        if (enabled) {
            this.onBecameEnabled();
        } else {
            this.onBecameDisabled();
        }
    }

    protected void onBecameEnabled() {
        this.onLoad();
    }

    protected void onBecameDisabled() {
        Logistics.get().remove(this, false);
    }

    /**
     * Gets the capability type of this node.
     */
    public BlockCapability<T, C> capabilityType() {
        return this.capabilityType;
    }

    /**
     * The targets of this leaf node, i.e. the block positions of the block entities this leaf node interfaces with.
     */
    public List<BlockPos> targets() {
        return this.targets;
    }

    public @Nullable DyeColor colour() {
        return this.colour;
    }

    public void colour(@Nullable DyeColor colour) {
        if (Objects.equals(this.colour, colour)) {
            return;
        }
        boolean active = this.lastKnownEnabled;
        if (active) {
            Logistics.get().remove(this, false);
        }
        this.colour = colour;
        if (active) {
            Logistics.get().add(this);
        }
    }

    /**
     * Sets the colour without notifying the logistics network. Only use before the node is registered, or
     * when applying client-side state.
     */
    public void restoreColour(@Nullable DyeColor colour) {
        this.colour = colour;
    }

    public @Nullable Direction directionOverride() {
        return this.directionOverride;
    }

    public void directionOverride(@Nullable Direction directionOverride) {
        if (this.directionOverride == directionOverride) {
            return;
        }
        this.directionOverride = directionOverride;
        this.onDirectionOverrideChanged();
    }

    protected void onDirectionOverrideChanged() {
    }

    public ExtractorNodeBehaviour<T, C> asExtractor() {
        return (ExtractorNodeBehaviour<T, C>) this;
    }

    public InserterNodeBehaviour<T, C> asInserter() {
        return (InserterNodeBehaviour<T, C>) this;
    }

    /**
     * Call from BlockEntity.onLoad()
     * This is called before the first tick of the BE after a chunk was loaded.
     */
    public void onLoad() {
        this.lastKnownEnabled = this.enabled();
        if (!this.lastKnownEnabled) {
            return;
        }
        Logistics.get().add(this);
    }

    /**
     * Call from BlockEntity.onChunkUnload()
     * This is called when the chunk is unloaded.
     */
    public void onChunkUnload() {
        Logistics.get().remove(this, false);
    }

    /**
     * Call from Block.onRemove(), it is only called if a block is destroyed.
     * Do not call from BlockEntity.setRemoved()
     * -> that is also called on chunk unload and would permanently disconnect the node from its network.
     */
    public void onDestroyed() {
        Logistics.get().remove(this, true);
    }

    public void tickServer() {
    }

    public void saveAdditional(ValueOutput output) {
        this.writeNetwork(output);
    }

    public void loadAdditional(ValueInput input) {
        this.readNetwork(input);
    }

    public void writeNetwork(ValueOutput output) {
        output.storeNullable("colour", DyeColor.CODEC, this.colour);
        output.store("targets", Codec.LONG.listOf(), this.targets.stream().map(BlockPos::asLong).toList());
        if (this.directionOverride != null) {
            output.putInt("directionOverride", this.directionOverride.get3DDataValue());
        }
        if (this.legacyDisabled) {
            output.putBoolean("legacyDisabled", true);
        }
    }

    public void readNetwork(ValueInput input) {
        this.colour = input.read("colour", DyeColor.CODEC)
                .orElseGet(() -> input.getInt("frequency").map(LogisticsColours::fromLegacyFrequency).orElse(null));
        this.targets = new ArrayList<>();
        for (long target : input.read("targets", Codec.LONG.listOf()).orElse(List.of())) {
            this.targets.add(BlockPos.of(target));
        }
        this.directionOverride = input.getInt("directionOverride")
                .map(Direction::from3DDataValue)
                .orElse(null);
        boolean legacyDisabled = input.getBooleanOr("legacyDisabled", false);
        if (!input.getBooleanOr("enabled", true)) {
            legacyDisabled = true;
        }
        this.legacyDisabled = legacyDisabled;
    }

    /**
     * Copies the persisted node state when switching between insert and extract behaviour on the same position.
     */
    public void copyStateFrom(LeafNodeBehaviour<?, ?> other) {
        this.targets.clear();
        this.targets.addAll(other.targets);
        this.filter = other.filter;
        this.colour = other.colour;
        this.directionOverride = other.directionOverride;
        this.legacyDisabled = other.legacyDisabled;
        this.redstonePowered = other.redstonePowered;
    }

    /**
     * Restores persisted state without touching the logistics network. Used before the node is registered,
     * for example during legacy world conversion or load.
     */
    public void restoreState(@Nullable DyeColor colour, @Nullable Direction directionOverride, boolean legacyDisabled,
                             List<BlockPos> targets, Filter filter) {
        this.colour = colour;
        this.directionOverride = directionOverride;
        this.legacyDisabled = legacyDisabled;
        this.targets.clear();
        this.targets.addAll(targets);
        this.filter = filter;
    }

    /**
     * The mode of this leaf node, i.e. if it is an insert or extract node.
     */
    public abstract LeafNodeMode mode();

    public abstract C getTargetContext(BlockPos targetPos);

}
