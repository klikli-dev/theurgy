// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.bellows;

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
 * Renders the bellows: the board hinges at the nozzle end and opens by up to {@link BellowsBlockEntity#MAX_BOARD_DEGREES},
 * the leather scales with the opening, and is not drawn when closed.
 */
public class BellowsRenderer implements BlockEntityRenderer<BellowsBlockEntity, BellowsRenderer.BellowsRenderState> {

    /**
     * Hinge pivot in model pixels, see bellows_board.json and bellows_leather.json.
     */
    private static final float PIVOT_X = 8;
    private static final float PIVOT_Y = 6;
    private static final float PIVOT_Z = 5;

    public BellowsRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public BellowsRenderState createRenderState() {
        return new BellowsRenderState();
    }

    @Override
    public void extractRenderState(
            BellowsBlockEntity blockEntity,
            BellowsRenderState state,
            float partialTick,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        Direction direction = blockEntity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        Matrix4f base = StandaloneModels.facingTransform(direction);

        float degrees = blockEntity.getBoardDegrees();
        //open is a negative rotation around X: the board lifts away from the body
        StandaloneModels.setup(state.board, StandaloneModels.BELLOWS_BOARD,
                StandaloneModels.rotateAroundPivot(base, PIVOT_X, PIVOT_Y, PIVOT_Z, 1, 0, 0, -degrees));

        //the leather follows the opening: scale 0 when closed, 1 when fully open
        if (degrees > 0) {
            double scale = Math.tan(Math.toRadians(degrees)) / Math.tan(Math.toRadians(BellowsBlockEntity.MAX_BOARD_DEGREES));
            StandaloneModels.setup(state.leather, StandaloneModels.BELLOWS_LEATHER,
                    StandaloneModels.scaleAroundPivot(base, PIVOT_X, PIVOT_Y, PIVOT_Z, 1, (float) scale, 1));
        } else {
            state.leather.clear();
        }
    }

    @Override
    public void submit(BellowsRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        StandaloneModels.submitPart(state.board, poseStack, submitNodeCollector, state.lightCoords);
        StandaloneModels.submitPart(state.leather, poseStack, submitNodeCollector, state.lightCoords);
    }

    public static class BellowsRenderState extends BlockEntityRenderState {
        public final BlockModelRenderState board = new BlockModelRenderState();
        public final BlockModelRenderState leather = new BlockModelRenderState();
    }
}
