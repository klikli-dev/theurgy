// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render;

import com.klikli_dev.theurgy.Theurgy;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.function.Function;

public class RenderTypes {

    /**
     * Custom render pipeline for distance-scaled line rendering.
     * Mirrors the vanilla LINES pipeline but uses custom shaders that scale
     * line width based on camera distance so wires shrink with distance.
     */
    public static final RenderPipeline DISTANCE_LINES_PIPELINE = RenderPipelines.LINES.toBuilder()
            .withLocation(Theurgy.loc("pipeline/distance_lines"))
            .withVertexShader(Theurgy.loc("rendertype_distance_lines"))
            .withFragmentShader(Theurgy.loc("rendertype_distance_lines"))
            .build();
    /**
     * Translucent glass overlay pipeline derived from {@link RenderPipelines#ENTITY_TRANSLUCENT}
     * (keeps {@code PER_FACE_LIGHTING}, {@code ALPHA_CUTOUT} 0.1F, and no culling so a single
     * quad is lit properly from both sides), with depth testing {@code LESS_THAN_OR_EQUAL} and
     * depth writes disabled so front pane, fluid contents, and back pane never hide each other.
     */
    public static final RenderPipeline APPARATUS_GLASS_PIPELINE = RenderPipelines.ENTITY_TRANSLUCENT.toBuilder()
            .withLocation(Theurgy.loc("pipeline/apparatus_glass"))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();
    /**
     * Light that is added to what is behind it: no lighting, no culling, no depth writes, and dimmed by fog.
     * Vertices need a position, a texture coordinate and a colour. The order of the quads does not matter.
     */
    public static final RenderPipeline FLUX_LIGHT_PIPELINE = RenderPipelines.LIGHTNING.toBuilder()
            .withLocation(Theurgy.loc("pipeline/flux_light"))
            .withVertexShader(Theurgy.loc("rendertype_flux_light"))
            .withFragmentShader(Theurgy.loc("rendertype_flux_light"))
            .withSampler("Sampler0")
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(false)
            .build();
    /**
     * Additive glow for logistics connector effects. Derived from the entity translucent pipeline so it accepts the
     * standard entity vertex format and is submitted through the same custom geometry path. Writes no depth and passes
     * on equal depth.
     */
    public static final RenderPipeline LOGISTICS_GLOW_PIPELINE = RenderPipelines.ENTITY_TRANSLUCENT.toBuilder()
            .withLocation(Theurgy.loc("pipeline/logistics_glow"))
            .withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(true)
            .build();
    private static final Function<Identifier, RenderType> FLUX_LIGHT = Util.memoize((Identifier texture) ->
            RenderType.create(
                    "theurgy_flux_light",
                    RenderSetup.builder(FLUX_LIGHT_PIPELINE)
                            .withTexture("Sampler0", texture, () -> RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR))
                            .createRenderSetup()));
    private static final Function<Identifier, RenderType> APPARATUS_GLASS = Util.memoize((Identifier texture) ->
            RenderType.create(
                    "theurgy_apparatus_glass",
                    RenderSetup.builder(APPARATUS_GLASS_PIPELINE)
                            .withTexture("Sampler0", texture)
                            .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                            .useLightmap()
                            .useOverlay()
                            .sortOnUpload()
                            .createRenderSetup()));
    protected static final Function<Identifier, RenderType> ENTITY_TRANSLUCENT_CULL_NO_DEPTH = Util.memoize((Identifier texture) -> net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture));
    protected static final Function<Identifier, RenderType> PARTICLE_TRANSLUCENT = Util.memoize((Identifier texture) -> net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture, true));
    protected static final RenderType TRANSLUCENT_CULL_NO_DEPTH_BLOCK_SHEET = entityTranslucentCullNoDepth(TextureAtlas.LOCATION_BLOCKS);
    private static final RenderType DISTANCE_LINES = RenderType.create(
            "theurgy_distance_lines",
            RenderSetup.builder(DISTANCE_LINES_PIPELINE)
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .createRenderSetup());
    private static final Identifier BLANK_TEXTURE = Theurgy.loc("textures/misc/blank.png");
    private static final RenderType FLUID = net.minecraft.client.renderer.rendertype.RenderTypes.itemTranslucent(TextureAtlas.LOCATION_BLOCKS);
    private static final RenderType FLUID_OPAQUE = net.minecraft.client.renderer.rendertype.RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS);
    private static final RenderType OUTLINE_SOLID = net.minecraft.client.renderer.rendertype.RenderTypes.entitySolid(BLANK_TEXTURE);
    private static final Function<Identifier, RenderType> SRC_MINUS_ONE = Util.memoize((Identifier texture) -> net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture));

    private RenderTypes() {
    }

    public static RenderType entityTranslucentCullNoDepth(Identifier pLocation) {
        return ENTITY_TRANSLUCENT_CULL_NO_DEPTH.apply(pLocation);
    }

    public static RenderType particleTranslucent(Identifier pLocation) {
        return PARTICLE_TRANSLUCENT.apply(pLocation);
    }

    public static RenderType translucentCullNoDepthBlockSheet() {
        return TRANSLUCENT_CULL_NO_DEPTH_BLOCK_SHEET;
    }

    public static RenderType outlineSolid() {
        return OUTLINE_SOLID;
    }

    public static RenderType outlineTranslucent(Identifier texture, boolean cull) {
        return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture);
    }

    public static RenderType fluid() {
        return FLUID;
    }

    public static RenderType fluidOpaque() {
        return FLUID_OPAQUE;
    }

    public static RenderType srcMinusOne(Identifier location) {
        return SRC_MINUS_ONE.apply(location);
    }

    public static RenderType distanceLines() {
        return DISTANCE_LINES;
    }

    public static RenderType lines() {
        return net.minecraft.client.renderer.rendertype.RenderTypes.lines();
    }

    public static RenderType fluxLight(Identifier texture) {
        return FLUX_LIGHT.apply(texture);
    }

    public static RenderPipeline logisticsGlowPipeline() {
        return LOGISTICS_GLOW_PIPELINE;
    }

    public static RenderType apparatusGlass(Identifier texture) {
        return APPARATUS_GLASS.apply(texture);
    }
}
