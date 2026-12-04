// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine;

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
 * Renders the moving parts of the steam engine from their JSON models: the flywheel turns with the load, the piston
 * follows the flywheel. The static body is the block model.
 */
public class SteamEngineRenderer implements BlockEntityRenderer<SteamEngineBlockEntity, SteamEngineRenderer.SteamEngineRenderState> {

    /**
     * Flywheel pivot in model pixels, see steam_engine_flywheel.json.
     */
    private static final float PIVOT_X = 11;
    private static final float PIVOT_Y = 9;
    private static final float PIVOT_Z = 2;

    /**
     * The piston moves {@code STROKE * (1 - cos(flywheel angle))} model pixels along +X.
     */
    private static final float STROKE = 1.25F;

    public SteamEngineRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public SteamEngineRenderState createRenderState() {
        return new SteamEngineRenderState();
    }

    @Override
    public void extractRenderState(
            SteamEngineBlockEntity blockEntity,
            SteamEngineRenderState state,
            float partialTick,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        Direction direction = blockEntity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        Matrix4f base = StandaloneModels.facingTransform(direction);

        float degrees = blockEntity.getFlywheelDegrees(partialTick);
        StandaloneModels.setup(state.flywheel, StandaloneModels.STEAM_ENGINE_FLYWHEEL,
                StandaloneModels.rotateAroundPivot(base, PIVOT_X, PIVOT_Y, PIVOT_Z, 0, 0, 1, degrees));

        double angle = Math.toRadians(degrees);
        float stroke = (float) (STROKE * (1 - Math.cos(angle)));
        StandaloneModels.setup(state.piston, StandaloneModels.STEAM_ENGINE_PISTON,
                new Matrix4f(base).translate(stroke / 16F, 0, 0));
    }

    @Override
    public void submit(SteamEngineRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        StandaloneModels.submitPart(state.flywheel, poseStack, submitNodeCollector, state.lightCoords);
        StandaloneModels.submitPart(state.piston, poseStack, submitNodeCollector, state.lightCoords);
    }

    public static class SteamEngineRenderState extends BlockEntityRenderState {
        public final BlockModelRenderState flywheel = new BlockModelRenderState();
        public final BlockModelRenderState piston = new BlockModelRenderState();
    }
}
