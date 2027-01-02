// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.render;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

import java.util.function.BiConsumer;

/**
 * Draws the {@code crystal} bone of the mercury flux connector full-bright when inactive, preserving the look of the
 * previous OBJ crystal model ({@code emissive_ambient: true}, {@code shade_quads: false}, {@code Ka 1 1 1}).
 * When active, {@code ConditionalGlowingGeoLayer} renders the active glowmask at full brightness instead.
 */
public class LogisticsConnectorInactiveCrystalLayer<T extends GeoAnimatable, O, R extends GeoRenderState>
        extends GeoRenderLayer<T, O, R> {

    private static final String CRYSTAL_BONE = "crystal";

    public LogisticsConnectorInactiveCrystalLayer(GeoRenderer<T, O, R> renderer) {
        super(renderer);
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<R> renderPassInfo, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
        if (!renderPassInfo.willRender()
                || renderPassInfo.renderState().getOrDefaultGeckolibData(ApparatusGeoModel.ACTIVE, false)) {
            return;
        }
        renderPassInfo.model().getBone(CRYSTAL_BONE)
                .ifPresent(bone -> consumer.accept(bone, this::renderCrystal));
    }

    private void renderCrystal(RenderPassInfo<R> renderPassInfo, GeoBone bone, SubmitNodeCollector renderTasks) {
        Identifier texture = this.renderer.getTextureLocation(renderPassInfo.renderState());
        RenderType renderType = AutoGlowingGeoLayer.EmissiveRenderType.getRenderType(texture, false, false, false);
        int packedOverlay = renderPassInfo.packedOverlay();
        int renderColor = renderPassInfo.renderColor();

        renderTasks.submitCustomGeometry(renderPassInfo.poseStack(), renderType, (pose, buffer) -> {
            PoseStack poseStack = renderPassInfo.poseStack();
            poseStack.pushPose();
            poseStack.last().set(pose);
            bone.translateAwayFromPivotPoint(poseStack);
            bone.render(renderPassInfo, poseStack, buffer, LightCoordsUtil.FULL_SKY, packedOverlay, renderColor);
            poseStack.popPose();
        });
    }
}
