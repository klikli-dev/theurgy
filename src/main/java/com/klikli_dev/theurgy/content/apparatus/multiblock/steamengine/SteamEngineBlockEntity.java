// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionEngine;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;

/**
 * Steam engine: turns steam from the boilers and steam tanks of its network into motion.
 * <p>
 * Consumes {@link MotionConstants#STEAM_PER_MOTION_UNIT} steam per motion unit it provides. Its load is synced to clients
 * in steps, the flywheel animation speed follows the load.
 */
public class SteamEngineBlockEntity extends ApparatusPartBlockEntity implements MotionEngine, GeoBlockEntity {

    /**
     * Load in percent of the capacity, synced to clients.
     */
    private int load = 0;

    /**
     * Steam that is owed but not yet drawn, as fractions of a mB. Not persisted, at most one mB is lost on reload.
     */
    private double steamCarry = 0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.LoadDriver<SteamEngineBlockEntity> animDriver =
            new ApparatusAnimationHelper.LoadDriver<>("steam_engine", true);

    public SteamEngineBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.STEAM_ENGINE.get(), pos, state);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<SteamEngineBlockEntity>("controller", 12,
                event -> this.animDriver.handle(event, this.load)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.STEAM_ENGINE;
    }

    public int getLoad() {
        return this.load;
    }

    @Override
    public double getAvailableMotion(MotionContext context) {
        return Math.min(MotionConstants.STEAM_ENGINE_CAPACITY, context.availableSteam() / MotionConstants.STEAM_PER_MOTION_UNIT);
    }

    @Override
    public void provideMotion(MotionContext context, double units) {
        double need = units * MotionConstants.STEAM_PER_MOTION_UNIT + this.steamCarry;
        int amount = (int) Math.floor(need);
        int drawn = amount > 0 ? context.drainSteam(amount) : 0;
        this.steamCarry = drawn < amount ? 0 : need - amount;

        this.setApparatusActive(units > 0);
        this.setLoad(units / MotionConstants.STEAM_ENGINE_CAPACITY);
    }

    private void setLoad(double fraction) {
        int step = MotionConstants.LOAD_SYNC_STEP_PERCENT;
        int percent = (int) Math.round(fraction * 100 / step) * step;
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
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("load", this.load);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.load = input.getIntOr("load", 0);
    }
}
