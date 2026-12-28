// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render;

import com.klikli_dev.theurgy.Theurgy;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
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

    public static RenderType apparatusGlass(Identifier texture) {
        return APPARATUS_GLASS.apply(texture);
    }
}
