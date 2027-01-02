// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.divination;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.util.RenderUtil;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Renders the three principle lamps above the cradle console one by one. The lamps are separate bones; the main
 * pass (and the resonant glowmask pass) hides them, and this layer draws each one either with the idle texture under
 * normal world lighting or with the active texture fully lit, according to the synced lamp mask.
 */
public class LampBoneLayer<T extends GeoAnimatable, O, R extends GeoRenderState> extends GeoRenderLayer<T, O, R> {

    private static final Identifier BASE_TEXTURE = Theurgy.loc("textures/block/divination_cradle.png");
    private static final Identifier ACTIVE_TEXTURE = Theurgy.loc("textures/block/divination_cradle_active.png");

    private static final Map<String, Integer> LAMP_BITS = Map.of(
            "lamp_salt", DivinationCradleBlockEntity.LAMP_SALT,
            "lamp_sulfur", DivinationCradleBlockEntity.LAMP_SULFUR,
            "lamp_mercury", DivinationCradleBlockEntity.LAMP_MERCURY
    );

    private final DataTicket<Integer> lampsTicket;

    public LampBoneLayer(GeoRenderer<T, O, R> renderer, DataTicket<Integer> lampsTicket) {
        super(renderer);
        this.lampsTicket = lampsTicket;
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<R> renderPassInfo, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
        if (!renderPassInfo.willRender()) {
            return;
        }
        for (String boneName : LAMP_BITS.keySet()) {
            renderPassInfo.model().getBone(boneName).filter(CuboidGeoBone.class::isInstance)
                    .ifPresent(bone -> consumer.accept(bone, this::renderLamp));
        }
    }

    private void renderLamp(RenderPassInfo<R> renderPassInfo, GeoBone bone, SubmitNodeCollector renderTasks) {
        int lamps = renderPassInfo.renderState().getOrDefaultGeckolibData(this.lampsTicket,
                DivinationCradleBlockEntity.LAMP_SALT | DivinationCradleBlockEntity.LAMP_SULFUR | DivinationCradleBlockEntity.LAMP_MERCURY);
        boolean lit = (lamps & LAMP_BITS.getOrDefault(bone.name(), 0)) != 0;
        Identifier texture = lit ? ACTIVE_TEXTURE : BASE_TEXTURE;
        RenderType renderType = RenderTypes.entityCutout(texture);
        int packedLight = lit ? LightCoordsUtil.FULL_BRIGHT : renderPassInfo.packedLight();
        int packedOverlay = renderPassInfo.packedOverlay();
        int renderColor = renderPassInfo.renderColor();

        renderTasks.submitCustomGeometry(renderPassInfo.poseStack(), renderType, (pose, buffer) -> {
            PoseStack poseStack = renderPassInfo.poseStack();
            poseStack.pushPose();
            poseStack.last().set(pose);
            bone.translateAwayFromPivotPoint(poseStack);
            for (GeoCube cube : ((CuboidGeoBone) bone).cubes) {
                poseStack.pushPose();
                renderCube(cube, poseStack, buffer, packedLight, packedOverlay, renderColor);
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
