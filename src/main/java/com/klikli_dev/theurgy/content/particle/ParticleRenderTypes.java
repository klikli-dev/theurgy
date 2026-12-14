// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT


package com.klikli_dev.theurgy.content.particle;

import com.klikli_dev.theurgy.Theurgy;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

public class ParticleRenderTypes {

    public static final SingleQuadParticle.Layer EMBER_RENDER = SingleQuadParticle.Layer.TRANSLUCENT;
    public static final SingleQuadParticle.Layer EMBER_RENDER_NO_DEPTH = createNoDepthWriteLayer();

    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerDynamicPipelines((registrar, context) -> registrar.registerOit(ParticleRenderTypes::noDepthPipeline));
    }

    private static RenderPipeline noDepthPipeline(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(
                stage,
                Theurgy.MODID + ":particle_translucent_no_depth",
                oitStage -> {
                    RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                            .withBindGroupLayout(BindGroupLayouts.FOG)
                            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                            .withVertexShader("core/particle")
                            .withFragmentShader("core/particle")
                            .withVertexBinding(0, DefaultVertexFormat.PARTICLE)
                            .withPrimitiveTopology(PrimitiveTopology.QUADS);

                    if (oitStage != null) {
                        switch (oitStage) {
                            case DEPTH_BOUNDS -> builder.withSnippet(RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET);
                            case TRANSMITTANCE -> builder.withSnippet(RenderPipelines.OIT_TRANSMITTANCE_SNIPPET);
                            case ACCUMULATE -> builder.withSnippet(RenderPipelines.OIT_ACCUMULATE_SNIPPET)
                                    .withBindGroupLayout(BindGroupLayouts.SAMPLER2);
                        }
                    } else {
                        builder.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
                                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
                    }

                    builder.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false));
                    String prefix = oitStage != null ? "oit_" + oitStage.name().toLowerCase(Locale.ROOT) + "_" : "";
                    return builder.withLocation(Theurgy.loc("pipeline/" + prefix + "particle_translucent_no_depth"))
                            .build();
                }
        );
    }

    private static SingleQuadParticle.Layer createNoDepthWriteLayer() {
        return new SingleQuadParticle.Layer(true, TextureAtlas.LOCATION_PARTICLES, ParticleRenderTypes::noDepthPipeline);
    }
}
