// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.render;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * GeckoLib bone that renders cubes plus quads baked from a {@code poly_mesh}.
 * <p>
 * It extends {@link GeoBone} directly so animation, bone snapshots, hiding, render layers, tinting and item rendering
 * behave exactly like cuboid bones.
 */
public final class PolyMeshGeoBone extends GeoBone {

    private final GeoCube[] cubes;
    private final GeoQuad[] meshQuads;

    public PolyMeshGeoBone(@Nullable GeoBone parent, String name, GeoBone[] children, GeoLocator[] locators,
                           float pivotX, float pivotY, float pivotZ, float rotX, float rotY, float rotZ,
                           GeoCube[] cubes, GeoQuad[] meshQuads) {
        super(parent, name, children, locators, pivotX, pivotY, pivotZ, rotX, rotY, rotZ);
        this.cubes = cubes;
        this.meshQuads = meshQuads;
    }

    @Override
    public <R extends GeoRenderState> void render(RenderPassInfo<R> renderPassInfo, PoseStack poseStack,
                                                  VertexConsumer vertexConsumer, int packedLight, int packedOverlay,
                                                  int renderColor) {
        if (this.frameSnapshot != null && this.frameSnapshot.isHidden()) {
            return;
        }
        for (GeoCube cube : this.cubes) {
            poseStack.pushPose();
            cube.render(poseStack, vertexConsumer, packedLight, packedOverlay, renderColor);
            poseStack.popPose();
        }
        if (this.meshQuads.length == 0) {
            return;
        }
        Matrix3f normalPose = poseStack.last().normal();
        Matrix4f pose = new Matrix4f(poseStack.last().pose());
        for (GeoQuad quad : this.meshQuads) {
            Vector3f normal = normalPose.transform(quad.normalVec());
            quad.render(pose, normal, vertexConsumer, packedLight, packedOverlay, renderColor);
        }
    }
}
