// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class FluidRegistry {
    public static final Identifier SAL_AMMONIAC_STILL = Theurgy.loc("block/sal_ammoniac/still");
    public static final Identifier SAL_AMMONIAC_FLOWING = Theurgy.loc("block/sal_ammoniac/flow");
    public static final Identifier SAL_AMMONIAC_OVERLAY = Theurgy.loc("block/sal_ammoniac/overlay");
    public static final int SAL_AMMONIAC_TINT = 0xFFFF00FF;

    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(BuiltInRegistries.FLUID, Theurgy.MODID);

    public static final DeferredHolder<Fluid, FlowingFluid> SAL_AMMONIAC = FLUIDS.register("sal_ammoniac",
            () -> new BaseFlowingFluid(
                    Fluid.Properties.of().bucketItem(ItemRegistry.SAL_AMMONIAC_BUCKET.getKey()),
                    BlockRegistry.SAL_AMMONIAC_FLUID
            ));
}
