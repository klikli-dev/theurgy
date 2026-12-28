// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Renders a single fill-level content bone (e.g. {@code salt_2}, {@code mercury_3}, {@code sulfur_4})
 * tinted with the locked principle's RGB color while leaving the rest of the model untinted.
 * <p>
 * Submitted in order bucket {@value #RENDER_ORDER} so it renders strictly behind
 * {@link com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGlassLayer} (order bucket 10).
 */
public class PrincipleContentTintLayer<T extends GeoAnimatable, O, R extends GeoRenderState>
        extends GeoRenderLayer<T, O, R> {

    /** Order bucket strictly before glass overlay (10). */
    public static final int RENDER_ORDER = 1;

    private final String bonePrefix;
    private final DataTicket<Integer> stageTicket;
    private final DataTicket<Integer> colorTicket;

    public PrincipleContentTintLayer(
            GeoRenderer<T, O, R> renderer,
            String bonePrefix,
            DataTicket<Integer> stageTicket,
            DataTicket<Integer> colorTicket
    ) {
        super(renderer);
        this.bonePrefix = bonePrefix;
        this.stageTicket = stageTicket;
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
        int stage = state.getOrDefaultGeckolibData(this.stageTicket, 0);
        if (stage <= 0) {
            return;
        }
        String boneName = this.bonePrefix + stage;
        GeoBone targetBone = renderPassInfo.model().getBone(boneName).orElse(null);
        if (targetBone == null) {
            return;
        }

        int rgb = state.getOrDefaultGeckolibData(this.colorTicket, 0xFFFFFF);
        int argb = 0xFF000000 | (rgb & 0xFFFFFF);
        Identifier texture = this.getTextureResource(state);
        RenderType renderType = RenderTypes.entityCutout(texture);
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
                if (snapshot != null) {
                    snapshot.skipRender(false);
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
                    snapshot.skipRender(wasHidden);
                }
            });
            poseStack.popPose();
        });
    }
}
