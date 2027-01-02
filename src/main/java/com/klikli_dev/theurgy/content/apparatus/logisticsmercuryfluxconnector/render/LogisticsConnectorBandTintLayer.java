// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.render;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Renders the greyscale {@code band} bone of the mercury flux connector with a dynamic ARGB tint colour.
 * The renderer skips {@code band} during the main pass so only the tinted copy is drawn.
 */
public class LogisticsConnectorBandTintLayer<T extends GeoAnimatable, O, R extends GeoRenderState>
        extends GeoRenderLayer<T, O, R> {

    public static final String BAND_BONE = "band";

    private final Function<R, Integer> tintProvider;

    public LogisticsConnectorBandTintLayer(GeoRenderer<T, O, R> renderer, Function<R, Integer> tintProvider) {
        super(renderer);
        this.tintProvider = tintProvider;
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<R> renderPassInfo, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
        if (!renderPassInfo.willRender()) {
            return;
        }
        renderPassInfo.model().getBone(BAND_BONE).filter(CuboidGeoBone.class::isInstance)
                .ifPresent(bone -> consumer.accept(bone, this::renderBand));
    }

    private void renderBand(RenderPassInfo<R> renderPassInfo, GeoBone bone, SubmitNodeCollector renderTasks) {
        Identifier texture = this.renderer.getTextureLocation(renderPassInfo.renderState());
        RenderType renderType = RenderTypes.entityCutout(texture);
        int packedLight = renderPassInfo.packedLight();
        int packedOverlay = renderPassInfo.packedOverlay();
        int tintColor = this.tintProvider.apply(renderPassInfo.renderState());

        renderTasks.submitCustomGeometry(renderPassInfo.poseStack(), renderType, (pose, buffer) -> {
            PoseStack poseStack = renderPassInfo.poseStack();
            poseStack.pushPose();
            poseStack.last().set(pose);
            bone.translateAwayFromPivotPoint(poseStack);
            for (GeoCube cube : ((CuboidGeoBone) bone).cubes) {
                poseStack.pushPose();
                renderCube(cube, poseStack, buffer, packedLight, packedOverlay, tintColor);
                poseStack.popPose();
            }
            poseStack.popPose();
        });
    }

    private static void renderCube(GeoCube cube, PoseStack poseStack, VertexConsumer vertexConsumer,
                                   int packedLight, int packedOverlay, int renderColor) {
        cube.translateToPivotPoint(poseStack);
        cube.rotate(poseStack);
        cube.translateAwayFromPivotPoint(poseStack);

        Matrix3f normalisedPoseState = poseStack.last().normal();
        Matrix4f poseState = new Matrix4f(poseStack.last().pose());

        for (GeoQuad quad : cube.quads()) {
            if (quad == null) {
                continue;
            }
            Vector3f normal = normalisedPoseState.transform(quad.normalVec());
            RenderUtil.fixInvertedFlatCube(cube, normal);
            for (GeoVertex vertex : quad.vertices()) {
                Vector4f vector4f = poseState.transform(new Vector4f(vertex.posX(), vertex.posY(), vertex.posZ(), 1));
                vertexConsumer.addVertex(vector4f.x(), vector4f.y(), vector4f.z(), renderColor,
                        vertex.texU(), vertex.texV(), packedOverlay, packedLight, normal.x(), normal.y(), normal.z());
            }
        }
    }
}
