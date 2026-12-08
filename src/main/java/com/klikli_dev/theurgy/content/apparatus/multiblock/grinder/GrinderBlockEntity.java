// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.grinder;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConsumer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.recipe.CalcinationRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventExtractWrapper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Grinder part of an apparatus. Items go in through its top (hopper) or by right-click, the calcination machine grinds
 * them, and the ground item waits for a calcination tower.
 * <p>
 * Grinding is one stage of the machine: only the first grinder with work grinds, at the speed factor of all grinders
 * times the motion ratio. The grinder demands {@link #DEMAND} motion while it works. Ground items calcine faster, see
 * {@link CalcinationKilnBlockEntity}.
 */
public class GrinderBlockEntity extends ApparatusPartBlockEntity implements MotionConsumer, GeoBlockEntity {

    /**
     * Share of the recipe time spent grinding. Ground items calcine faster, the calcination stage is shortened.
     */
    public static final double GRIND_SHARE = 0.2;

    /**
     * Motion units the grinder needs while it works.
     */
    public static final double DEMAND = 4;

    /**
     * Items waiting to be ground. Accepts calcination ingredients only.
     */
    public final InputSlot input;
    /**
     * What the outside sees of the input: insertion only.
     */
    public final PreventExtractWrapper inputInsertOnly;
    /**
     * The ground item, waiting for a calcination tower. Only the machine takes from it.
     */
    public final MonitoredItemStackHandler ground;

    private double progress = 0;
    private double motionRatio = 0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.LoadDriver<GrinderBlockEntity> animDriver =
            new ApparatusAnimationHelper.LoadDriver<>("grinder", true);

    public GrinderBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.GRINDER.get(), pos, state);

        this.input = new InputSlot();
        this.inputInsertOnly = new PreventExtractWrapper(this.input);
        this.ground = new GroundSlot();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GrinderBlockEntity>("controller", 0,
                event -> this.animDriver.handle(event, this.load)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.GRINDER;
    }

    /**
     * @return true if the grinder has an item to grind and room for the result
     */
    public boolean hasWork() {
        return this.level != null && !ItemUtil.getStack(this.input, 0).isEmpty()
                && ItemUtil.getStack(this.ground, 0).isEmpty()
                && CalcinationKilnBlockEntity.findRecipe(this.level, ItemUtil.getStack(this.input, 0)).isPresent();
    }

    /**
     * @return the ticks one item needs to be ground at speed 1
     */
    public int groundTicks() {
        if (this.level == null) {
            return 1;
        }
        double time = CalcinationKilnBlockEntity.findRecipe(this.level, ItemUtil.getStack(this.input, 0))
                .map(holder -> holder.value().getTime())
                .orElse(CalcinationRecipe.DEFAULT_TIME);
        return Math.max(1, (int) Math.round(time * GRIND_SHARE));
    }

    /**
     * Grinds the item at the given speed, moves it to the ground slot once done.
     * Called by the machine master, only for the grinder that has work.
     *
     * @param speed progress per tick: the speed factor of the grinders times the motion ratio
     */
    public void grind(double speed) {
        if (!this.hasWork()) {
            this.progress = 0;
            return;
        }
        this.progress += speed;
        if (this.progress >= this.groundTicks()) {
            ItemStack stack = ItemUtil.getStack(this.input, 0);
            this.ground.set(0, ItemResource.of(stack), stack.getCount());
            this.input.set(0, ItemResource.of(ItemStack.EMPTY), 0);
            this.progress = 0;
            this.setChanged();
        }
        this.setChanged();
    }

    /**
     * @return the ground item waiting for a calcination tower, may be empty
     */
    public ItemStack getGround() {
        return ItemUtil.getStack(this.ground, 0);
    }

    /**
     * Takes ground items for a calcination job.
     */
    public void takeGround(int count) {
        ItemStack stack = this.getGround();
        ItemStack remaining = stack.copyWithCount(stack.getCount() - count);
        this.ground.set(0, ItemResource.of(remaining), remaining.getCount());
        this.setChanged();
    }

    /**
     * @return the first grinder of the network that has work, or null. Only that grinder grinds and demands motion.
     */
    public static @Nullable GrinderBlockEntity firstWithWork(ApparatusNetwork network, Level level) {
        for (BlockPos pos : network.getPartsWithRole(ApparatusRole.GRINDER).stream().sorted().toList()) {
            if (level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder && grinder.hasWork()) {
                return grinder;
            }
        }
        return null;
    }

    @Override
    public double getMotionDemand(MotionContext context) {
        return context.firstGrinderWithWork() == this ? DEMAND : 0;
    }

    @Override
    public void setMotionRatio(double ratio) {
        this.motionRatio = ratio;
        this.setLoad(this.hasWork() ? ratio : 0);
    }

    public double getMotionRatio() {
        return this.motionRatio;
    }

    private int load = 0;

    public int getLoad() {
        return this.load;
    }

    private void setLoad(double ratio) {
        int step = MotionConstants.LOAD_SYNC_STEP_PERCENT;
        int percent = (int) Math.round(ratio * 100 / step) * step;
        percent = Math.max(0, Math.min(100, percent));
        if (percent != this.load) {
            this.load = percent;
            this.setChanged();
            if (this.level != null) {
                this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) {
            return;
        }
        Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), ItemUtil.getStack(this.input, 0));
        Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), ItemUtil.getStack(this.ground, 0));
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putDouble("progress", this.progress);
        output.putInt("load", this.load);

        ValueOutput inputOutput = output.child("input");
        this.input.serialize(inputOutput);
        if (inputOutput.isEmpty()) {
            output.discard("input");
        }
        ValueOutput groundOutput = output.child("ground");
        this.ground.serialize(groundOutput);
        if (groundOutput.isEmpty()) {
            output.discard("ground");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.progress = input.getDoubleOr("progress", 0);
        this.load = input.getIntOr("load", 0);
        input.child("input").ifPresentOrElse(this.input::deserialize,
                () -> this.input.set(0, ItemResource.of(ItemStack.EMPTY), 0));
        input.child("ground").ifPresentOrElse(this.ground::deserialize,
                () -> this.ground.set(0, ItemResource.of(ItemStack.EMPTY), 0));
    }

    /**
     * The ground slot. Only the machine inserts and takes from it, it is not exposed as a capability.
     */
    public class GroundSlot extends MonitoredItemStackHandler {

        public GroundSlot() {
            super(1);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return true;
        }

        @Override
        protected void onContentsChanged(int slot) {
            GrinderBlockEntity.this.setChanged();
        }
    }

    /**
     * The input slot. Accepts calcination ingredients only.
     */
    public class InputSlot extends MonitoredItemStackHandler {

        public InputSlot() {
            super(1);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return GrinderBlockEntity.this.level != null
                    && CalcinationKilnBlockEntity.findRecipe(GrinderBlockEntity.this.level, resource.toStack(1)).isPresent();
        }

        @Override
        protected void onContentsChanged(int slot) {
            GrinderBlockEntity.this.setChanged();
        }
    }
}
