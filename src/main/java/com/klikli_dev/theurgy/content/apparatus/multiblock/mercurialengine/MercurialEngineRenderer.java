// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.render.TheurgyModelLayers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Renders the moving rings of the mercurial engine. The outer ring turns around Y, the inner ring around X, at 1.5 times
 * the speed and in the opposite direction. The static body, including the glowing mercury, is the block model.
 */
public class MercurialEngineRenderer implements BlockEntityRenderer<MercurialEngineBlockEntity, MercurialEngineRenderer.MercurialEngineRenderState> {

    private static final Identifier OUTER_TEXTURE = Theurgy.loc("textures/block/mercurial_engine_ring.png");
    private static final Identifier INNER_TEXTURE = Theurgy.loc("textures/block/mercurial_engine_ring_inner.png");

    private final ModelPart outerRing;
    private final ModelPart innerRing;

    public MercurialEngineRenderer(BlockEntityRendererProvider.Context context) {
        ModelPart root = context.bakeLayer(TheurgyModelLayers.MERCURIAL_ENGINE);
        this.outerRing = root.getChild(MercurialEngineModel.OUTER_RING);
        this.innerRing = root.getChild(MercurialEngineModel.INNER_RING);
    }

    @Override
    public MercurialEngineRenderState createRenderState() {
        return new MercurialEngineRenderState();
    }

    @Override
    public void extractRenderState(
            MercurialEngineBlockEntity blockEntity,
            MercurialEngineRenderState state,
            float partialTick,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        state.direction = blockEntity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        state.ringDegrees = blockEntity.getRingDegrees(partialTick);
    }

    @Override
    public void submit(MercurialEngineRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        poseStack.pushPose();
        //same facing transform as the block model rotation, see DigestionVatRenderer
        poseStack.translate(0.5D, 0.0D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.direction.toYRot()));
        poseStack.translate(-0.5D, 0.0D, -0.5D);

        poseStack.pushPose();
        this.translatePivot(poseStack, true);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.ringDegrees));
        this.translatePivot(poseStack, false);
        this.submitPart(this.outerRing, OUTER_TEXTURE, poseStack, submitNodeCollector, state);
        poseStack.popPose();

        poseStack.pushPose();
        this.translatePivot(poseStack, true);
        poseStack.mulPose(Axis.XP.rotationDegrees(-state.ringDegrees * 1.5F));
        this.translatePivot(poseStack, false);
        this.submitPart(this.innerRing, INNER_TEXTURE, poseStack, submitNodeCollector, state);
        poseStack.popPose();

        poseStack.popPose();
    }

    /**
     * Moves the origin to the ring pivot (or back), in block units.
     */
    private void translatePivot(PoseStack poseStack, boolean to) {
        float sign = to ? 1 : -1;
        poseStack.translate(sign * MercurialEngineModel.PIVOT_X / 16F, sign * MercurialEngineModel.PIVOT_Y / 16F, sign * MercurialEngineModel.PIVOT_Z / 16F);
    }

    private void submitPart(ModelPart part, Identifier texture, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, MercurialEngineRenderState state) {
        var renderType = RenderTypes.entitySolid(texture);
        submitNodeCollector.submitModelPart(part, poseStack, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, null, -1, state.breakProgress);
    }

    public static class MercurialEngineRenderState extends BlockEntityRenderState {
        public Direction direction = Direction.NORTH;
        public float ringDegrees = 0;
    }
}
