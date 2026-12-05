// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.boiler;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.klikli_dev.theurgy.Theurgy;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import java.util.function.BiConsumer;

/**
 * Renders the dedicated 32x32 pressure gauge dial texture on the boiler's {@code gauge_dial} bone.
 */
public class BoilerGaugeLayer<T extends GeoAnimatable, O, R extends GeoRenderState> extends GeoRenderLayer<T, O, R> {

    public static final Identifier GAUGE_TEXTURE = Theurgy.loc("textures/block/boiler_gauge.png");
    private static final float HALF_SIZE = 2.0f / 16.0f;

    public BoilerGaugeLayer(GeoRenderer<T, O, R> renderer) {
        super(renderer);
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<R> renderPassInfo, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
        renderPassInfo.model().getBone("gauge_dial").ifPresent(bone -> consumer.accept(bone, this::renderDial));
    }

    private void renderDial(RenderPassInfo<R> renderPassInfo, GeoBone bone, SubmitNodeCollector renderTasks) {
        PoseStack poseStack = renderPassInfo.poseStack();
        int packedLight = renderPassInfo.packedLight();

        renderTasks.submitCustomGeometry(poseStack, RenderTypes.entityCutout(GAUGE_TEXTURE), (pose, builder) -> {
            putVertex(builder, pose, -HALF_SIZE, -HALF_SIZE, 0, 0, 1, packedLight);
            putVertex(builder, pose, -HALF_SIZE, HALF_SIZE, 0, 0, 0, packedLight);
            putVertex(builder, pose, HALF_SIZE, HALF_SIZE, 0, 1, 0, packedLight);
            putVertex(builder, pose, HALF_SIZE, -HALF_SIZE, 0, 1, 1, packedLight);
        });
    }

    private static void putVertex(VertexConsumer builder, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light) {
        builder.addVertex(pose.pose(), x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0, 0, -1);
    }
}
