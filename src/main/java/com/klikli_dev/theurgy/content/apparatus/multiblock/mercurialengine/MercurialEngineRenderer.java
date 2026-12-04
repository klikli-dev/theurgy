// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine;

import com.klikli_dev.theurgy.content.render.StandaloneModels;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Renders the moving rings of the mercurial engine from their JSON models. The outer ring turns around Y, the inner ring
 * around X at 1.5 times the speed in the opposite direction. The static body, including the glowing mercury, is the
 * block model.
 */
public class MercurialEngineRenderer implements BlockEntityRenderer<MercurialEngineBlockEntity, MercurialEngineRenderer.MercurialEngineRenderState> {

    /**
     * Ring pivot in model pixels, see mercurial_engine_ring_outer.json and mercurial_engine_ring_inner.json.
     */
    private static final float PIVOT_X = 8;
    private static final float PIVOT_Y = 9;
    private static final float PIVOT_Z = 8;

    public MercurialEngineRenderer(BlockEntityRendererProvider.Context context) {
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
        Direction direction = blockEntity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        Matrix4f base = StandaloneModels.facingTransform(direction);

        float degrees = blockEntity.getRingDegrees(partialTick);
        StandaloneModels.setup(state.outerRing, StandaloneModels.MERCURIAL_ENGINE_RING_OUTER,
                StandaloneModels.rotateAroundPivot(base, PIVOT_X, PIVOT_Y, PIVOT_Z, 0, 1, 0, degrees));
        StandaloneModels.setup(state.innerRing, StandaloneModels.MERCURIAL_ENGINE_RING_INNER,
                StandaloneModels.rotateAroundPivot(base, PIVOT_X, PIVOT_Y, PIVOT_Z, 1, 0, 0, -degrees * 1.5F));
    }

    @Override
    public void submit(MercurialEngineRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        StandaloneModels.submitPart(state.outerRing, poseStack, submitNodeCollector, state.lightCoords);
        StandaloneModels.submitPart(state.innerRing, poseStack, submitNodeCollector, state.lightCoords);
    }

    public static class MercurialEngineRenderState extends BlockEntityRenderState {
        public final BlockModelRenderState outerRing = new BlockModelRenderState();
        public final BlockModelRenderState innerRing = new BlockModelRenderState();
    }
}
