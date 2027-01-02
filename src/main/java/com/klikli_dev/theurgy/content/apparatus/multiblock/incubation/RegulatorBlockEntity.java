// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Shared base block entity for the incubation multiblock's principle controls (salt selector, mercury selector and
 * sulfur regulator).
 * <p>
 * Stores no items; it only holds the selected principle type. The selectable types come from the matching principle
 * item tag, in stable principle order; items that do not map to a principle type are skipped.
 */
public abstract class RegulatorBlockEntity<T extends Enum<T> & StringRepresentable>
        extends ApparatusPartBlockEntity implements GeoBlockEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<RegulatorBlockEntity<T>> animationDriver;

    @Nullable
    private T type;

    protected RegulatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, String animationName) {
        super(type, pos, state);
        this.animationDriver = new ApparatusAnimationHelper.StateDriver<>(animationName, true);
    }

    /** Item tag whose entries are offered by this control. */
    protected abstract TagKey<Item> typeTag();

    /** Maps an item to a principle type, or null if the item does not represent one. */
    protected abstract @Nullable T typeFor(Item item);

    protected abstract @Nullable T parseType(String name);

    protected abstract @Nullable Item itemFor(T type);

    public abstract Component getHudLabel();

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<RegulatorBlockEntity<T>>("controller", 6,
                event -> this.animationDriver.handle(event, this.isApparatusActive())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable T getPrinciple() {
        return this.type;
    }

    public void setType(@Nullable T type) {
        if (this.type == type) {
            return;
        }
        this.type = type;
        this.notifyControllerPartChanged();
        this.syncNow();
    }

    /**
     * All selectable principle types from {@link #typeTag()}, in principle (enum) order. Entries that do not map to a
     * principle type through the lookup are skipped; duplicates are collapsed.
     */
    public List<T> selectableTypes() {
        List<T> types = new ArrayList<>();
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(this.typeTag())) {
            T mapped = this.typeFor(holder.value());
            if (mapped != null && !types.contains(mapped)) {
                types.add(mapped);
            }
        }
        types.sort(Comparator.comparingInt(type -> ((Enum<?>) type).ordinal()));
        return types;
    }

    /**
     * Cycles to the next available principle type: unset selects the first entry, the last entry wraps around to the
     * first. If the current type is no longer in the tag, the first entry is selected.
     */
    public void cycleType() {
        List<T> types = this.selectableTypes();
        if (types.isEmpty()) {
            this.setType(null);
            return;
        }
        int index = this.type == null ? -1 : types.indexOf(this.type);
        this.setType(types.get((index + 1) % types.size()));
    }

    /**
     * True when the renderer should use the active (colored) texture. Only the sulfur regulator uses an active texture
     * (its textures are identical, and the active texture plus glowmask make the corner lights glow).
     */
    public boolean shouldUseActiveTexture() {
        return false;
    }

    /** 1-based dial/pointer pip to show, or -1 when the model has none or is unset. */
    public int getSelectedPip() {
        return -1;
    }

    /** Dial needle angle in radians for the given render partial tick. */
    public float getInterpolatedDialAngleRadians(float partialTick) {
        return 0.0F;
    }

    public @Nullable Item getTypeItem() {
        return this.type != null ? this.itemFor(this.type) : null;
    }

    /** Saved NBT key for the selected type; sulfur regulators keep their original {@code aspect} key. */
    protected String typeTagName() {
        return "type";
    }

    /** Optional legacy fallback key for pre-existing saved types, or null. */
    protected @Nullable String legacyTypeTagName() {
        return null;
    }

    protected void syncNow() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        String key = this.typeTagName();
        if (this.type != null) {
            output.putString(key, this.type.getSerializedName());
        } else {
            output.discard(key);
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        String typeName = input.getStringOr(this.typeTagName(), "");
        if (typeName.isEmpty() && this.legacyTypeTagName() != null) {
            typeName = input.getStringOr(this.legacyTypeTagName(), "");
        }
        this.type = typeName.isEmpty() ? null : this.parseType(typeName);
    }

    @Override
    public void setApparatusActive(boolean active) {
        super.setApparatusActive(active);
        if (this.level == null) {
            return;
        }
        // Read the live world state so pipe connection bits updated in onPlace/updateShape are never overwritten.
        BlockState state = this.level.getBlockState(this.getBlockPos());
        if (state.hasProperty(RegulatorBlock.ACTIVE)
                && state.getValue(RegulatorBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(RegulatorBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }
}
