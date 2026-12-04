// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pump;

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
 * Renders the beam of the pump: it swings around the X axis at its pivot.
 */
public class PumpRenderer implements BlockEntityRenderer<PumpBlockEntity, PumpRenderer.PumpRenderState> {

    /**
     * Beam pivot in model pixels, see pump_beam.json.
     */
    private static final float PIVOT_X = 8;
    private static final float PIVOT_Y = 13.5F;
    private static final float PIVOT_Z = 13.5F;

    public PumpRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public PumpRenderState createRenderState() {
        return new PumpRenderState();
    }

    @Override
    public void extractRenderState(
            PumpBlockEntity blockEntity,
            PumpRenderState state,
            float partialTick,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        Direction direction = blockEntity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        Matrix4f base = StandaloneModels.facingTransform(direction);
        StandaloneModels.setup(state.beam, StandaloneModels.PUMP_BEAM,
                StandaloneModels.rotateAroundPivot(base, PIVOT_X, PIVOT_Y, PIVOT_Z, 1, 0, 0, blockEntity.getBeamDegrees()));
    }

    @Override
    public void submit(PumpRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        StandaloneModels.submitPart(state.beam, poseStack, submitNodeCollector, state.lightCoords);
    }

    public static class PumpRenderState extends BlockEntityRenderState {
        public final BlockModelRenderState beam = new BlockModelRenderState();
    }
}
