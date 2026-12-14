// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.digestionvat.DigestionVatItemRenderer;
import com.klikli_dev.theurgy.content.item.derivative.render.AlchemicalDerivativeRenderer;
import com.klikli_dev.theurgy.content.item.salt.render.AlchemicalSaltRenderer;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.neoforged.neoforge.registries.DeferredRegister;

public class TheurgySpecialModelRenderers {

    public static final DeferredRegister<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> SPECIAL_MODEL_RENDERERS =
            DeferredRegister.create(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, Theurgy.MODID);

    static {
        SPECIAL_MODEL_RENDERERS.register("digestion_vat", () -> DigestionVatItemRenderer.Unbaked.MAP_CODEC);
        SPECIAL_MODEL_RENDERERS.register("alchemical_derivative", () -> AlchemicalDerivativeRenderer.Unbaked.MAP_CODEC);
        SPECIAL_MODEL_RENDERERS.register("alchemical_salt", () -> AlchemicalSaltRenderer.Unbaked.MAP_CODEC);
    }
}
