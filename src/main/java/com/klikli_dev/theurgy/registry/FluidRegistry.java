// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class FluidRegistry {
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(BuiltInRegistries.FLUID, Theurgy.MODID);

    private static BaseFlowingFluid.Properties salAmmoniacProperties() {
        return new BaseFlowingFluid.Properties(FluidTypeRegistry.SAL_AMMONIAC, SAL_AMMONIAC, SAL_AMMONIAC_FLOWING)
                .bucket(ItemRegistry.SAL_AMMONIAC_BUCKET)
                .block(BlockRegistry.SAL_AMMONIAC_FLUID);
    }

    public static final DeferredHolder<Fluid, FlowingFluid> SAL_AMMONIAC = FLUIDS.register("sal_ammoniac", () -> new BaseFlowingFluid.Source(salAmmoniacProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> SAL_AMMONIAC_FLOWING = FLUIDS.register("sal_ammoniac_flowing", () -> new BaseFlowingFluid.Flowing(salAmmoniacProperties()));

    /**
     * Steam has no bucket and no block: it is only moved through tanks and engines by the motion system.
     */
    private static BaseFlowingFluid.Properties steamProperties() {
        return new BaseFlowingFluid.Properties(FluidTypeRegistry.STEAM, STEAM, STEAM_FLOWING);
    }

    public static final DeferredHolder<Fluid, FlowingFluid> STEAM = FLUIDS.register("steam", () -> new BaseFlowingFluid.Source(steamProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> STEAM_FLOWING = FLUIDS.register("steam_flowing", () -> new BaseFlowingFluid.Flowing(steamProperties()));
}
