// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.grinder;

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
 * Renders the runner of the grinder: it turns around the vertical axis with the load.
 */
public class GrinderRenderer implements BlockEntityRenderer<GrinderBlockEntity, GrinderRenderer.GrinderRenderState> {

    /**
     * Runner pivot in model pixels, see grinder_runner.json.
     */
    private static final float PIVOT_X = 8;
    private static final float PIVOT_Y = 5;
    private static final float PIVOT_Z = 8;

    public GrinderRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public GrinderRenderState createRenderState() {
        return new GrinderRenderState();
    }

    @Override
    public void extractRenderState(
            GrinderBlockEntity blockEntity,
            GrinderRenderState state,
            float partialTick,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        Direction direction = blockEntity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        Matrix4f base = StandaloneModels.facingTransform(direction);
        StandaloneModels.setup(state.runner, StandaloneModels.GRINDER_RUNNER,
                StandaloneModels.rotateAroundPivot(base, PIVOT_X, PIVOT_Y, PIVOT_Z, 0, 1, 0, blockEntity.getRunnerDegrees(partialTick)));
    }

    @Override
    public void submit(GrinderRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        StandaloneModels.submitPart(state.runner, poseStack, submitNodeCollector, state.lightCoords);
    }

    public static class GrinderRenderState extends BlockEntityRenderState {
        public final BlockModelRenderState runner = new BlockModelRenderState();
    }
}
