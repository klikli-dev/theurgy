// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.render;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Renders a single named content bone (for example {@code liquid}) tinted with an RGB colour and scaled on the Y axis
 * around its own pivot (assumed to sit at the bottom of the bone).
 * <p>
 * Submitted in order bucket {@value #RENDER_ORDER} so it renders strictly behind
 * {@link ApparatusGlassLayer} (order bucket 10).
 */
public class ApparatusBoneTintLayer<T extends GeoAnimatable, O, R extends GeoRenderState>
        extends GeoRenderLayer<T, O, R> {

    /** Order bucket strictly before {@link ApparatusGlassLayer} (10). */
    public static final int RENDER_ORDER = 1;

    private final String boneName;
    private final DataTicket<Float> fillTicket;
    private final DataTicket<Integer> colorTicket;

    public ApparatusBoneTintLayer(
            GeoRenderer<T, O, R> renderer,
            String boneName,
            DataTicket<Float> fillTicket,
            DataTicket<Integer> colorTicket
    ) {
        super(renderer);
        this.boneName = boneName;
        this.fillTicket = fillTicket;
        this.colorTicket = colorTicket;
    }

    @Override
    protected Identifier getTextureResource(R renderState) {
        return this.renderer.getTextureLocation(renderState);
    }

    @Override
    public void submitRenderTask(RenderPassInfo<R> renderPassInfo, SubmitNodeCollector renderTasks) {
        if (!renderPassInfo.willRender() || renderPassInfo.model().isMissingno()) {
            return;
        }
        R state = renderPassInfo.renderState();
        float fill = Mth.clamp(state.getOrDefaultGeckolibData(this.fillTicket, 0.0F), 0.0F, 1.0F);
        if (fill <= 0.001F) {
            return;
        }
        GeoBone targetBone = renderPassInfo.model().getBone(this.boneName).orElse(null);
        if (targetBone == null) {
            return;
        }

        int rgb = state.getOrDefaultGeckolibData(this.colorTicket, 0xFFFFFF);
        int argb = 0xFF000000 | (rgb & 0xFFFFFF);
        RenderType renderType = RenderTypes.entityCutout(this.getTextureResource(state));
        int packedLight = renderPassInfo.packedLight();
        int packedOverlay = renderPassInfo.packedOverlay();

        List<GeoBone> chain = new ArrayList<>();
        for (GeoBone b = targetBone; b != null; b = b.parent()) {
            chain.add(b);
        }
        Collections.reverse(chain);

        renderTasks.order(RENDER_ORDER).submitCustomGeometry(renderPassInfo.poseStack(), renderType, (pose, vertexConsumer) -> {
            PoseStack poseStack = renderPassInfo.poseStack();
            poseStack.pushPose();
            poseStack.last().set(pose);
            renderPassInfo.renderPosed(() -> {
                var snapshot = targetBone.frameSnapshot;
                boolean wasHidden = snapshot != null && snapshot.isHidden();
                float prevScaleY = snapshot != null ? snapshot.getScaleY() : 1.0F;
                if (snapshot != null) {
                    snapshot.skipRender(false);
                    snapshot.setScaleY(prevScaleY * fill);
                }
                for (GeoBone bone : chain) {
                    poseStack.pushPose();
                    RenderUtil.prepMatrixForBoneAndUpdateListeners(poseStack, bone, renderPassInfo);
                }
                targetBone.render(renderPassInfo, poseStack, vertexConsumer, packedLight, packedOverlay, argb);
                for (int i = 0; i < chain.size(); i++) {
                    poseStack.popPose();
                }
                if (snapshot != null) {
                    snapshot.setScaleY(prevScaleY);
                    snapshot.skipRender(wasHidden);
                }
            });
            poseStack.popPose();
        });
    }
}
