// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pelican;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.klikli_dev.theurgy.content.render.RenderTypes;
import com.klikli_dev.theurgy.content.render.TiledFluidBox;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;

import java.util.function.BiConsumer;

/**
 * Renders the circulation gas inside the glass bulb on the vessel side of the siphon
 * {@code dipping_retort} bone, not across the whole swinging arm (the counterweight side stays
 * empty). Verified against {@code pelican_siphon.geo.json}: the bulb cube spans geo x 0.8..4.8,
 * y 7.6..11.6, z -2.2..2.2, so the gas box is inset to geo x 1.05..4.0, y 7.7..11.5, z -2.1..2.1.
 * <p>
 * GeckoLib's per-bone pose ({@code RenderUtil.transformToBone}) ends at the bone pivot (0, 9.5, 0)
 * with the bone's animated rotation and scale applied, so the box is given in bone-local
 * coordinates relative to the pivot. Cube baking negates x
 * ({@code GeometryCube.bake} multiplies the origin by (-1, 1, 1)), so local x is the negated geo x
 * and local y/z are the geo offsets from the pivot: x -4.0..-1.05, y -1.8..2.0, z -2.1..2.1.
 * {@link TiledFluidUv} tiles correctly for these negative coordinates: its fraction and split
 * use {@code Math.floor}, keeping every segment inside a single block.
 */
public class PelicanSiphonGasLayer<T extends GeoAnimatable, O, R extends GeoRenderState>
        extends GeoRenderLayer<T, O, R> {

    private static final float MIN_X = -4.0F / 16.0F;
    private static final float MAX_X = -1.05F / 16.0F;
    private static final float BOTTOM = -1.8F / 16.0F;
    private static final float TOP = 2.0F / 16.0F;
    private static final float MIN_Z = -2.1F / 16.0F;
    private static final float MAX_Z = 2.1F / 16.0F;

    public PelicanSiphonGasLayer(GeoRenderer<T, O, R> renderer) {
        super(renderer);
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<R> renderPassInfo, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
        renderPassInfo.model().getBone("dipping_retort").ifPresent(bone -> consumer.accept(bone, this::renderGas));
    }

    @SuppressWarnings("unchecked")
    private void renderGas(RenderPassInfo<R> renderPassInfo, GeoBone bone, SubmitNodeCollector renderTasks) {
        if (!(renderPassInfo.renderState() instanceof PelicanSiphonRenderer.RenderState state)
                || !state.visible || state.gasSprite == null || state.gasDensity <= 0.0F) {
            return;
        }
        PoseStack poseStack = renderPassInfo.poseStack();
        renderTasks.submitCustomGeometry(poseStack, RenderTypes.fluid(), (pose, builder) ->
                TiledFluidBox.renderTopAndSides(builder, pose, MIN_X, BOTTOM, MIN_Z, MAX_X, TOP, MAX_Z,
                        state.gasSprite, state.gasColor, state.gasLight));
    }
}
