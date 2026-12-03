// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine;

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
 * Renders the moving parts of the steam engine: the flywheel turns with the load, the piston follows the flywheel.
 * The static body is the block model.
 */
public class SteamEngineRenderer implements BlockEntityRenderer<SteamEngineBlockEntity, SteamEngineRenderer.SteamEngineRenderState> {

    private static final Identifier IRON_TEXTURE = Theurgy.loc("textures/block/apparatus_iron.png");
    private static final Identifier BRASS_TEXTURE = Theurgy.loc("textures/block/brass_trim.png");
    private static final Identifier STEEL_TEXTURE = Theurgy.loc("textures/block/apparatus_steel.png");

    private final ModelPart flywheelIron;
    private final ModelPart flywheelBrass;
    private final ModelPart piston;

    public SteamEngineRenderer(BlockEntityRendererProvider.Context context) {
        ModelPart root = context.bakeLayer(TheurgyModelLayers.STEAM_ENGINE);
        this.flywheelIron = root.getChild(SteamEngineModel.FLYWHEEL_IRON);
        this.flywheelBrass = root.getChild(SteamEngineModel.FLYWHEEL_BRASS);
        this.piston = root.getChild(SteamEngineModel.PISTON);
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
        state.direction = blockEntity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        state.flywheelDegrees = blockEntity.getFlywheelDegrees(partialTick);
    }

    @Override
    public void submit(SteamEngineRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        poseStack.pushPose();
        //same facing transform as the block model rotation, see DigestionVatRenderer
        poseStack.translate(0.5D, 0.0D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.direction.toYRot()));
        poseStack.translate(-0.5D, 0.0D, -0.5D);

        poseStack.pushPose();
        poseStack.translate(SteamEngineModel.PIVOT_X / 16F, SteamEngineModel.PIVOT_Y / 16F, SteamEngineModel.PIVOT_Z / 16F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(state.flywheelDegrees));
        poseStack.translate(-SteamEngineModel.PIVOT_X / 16F, -SteamEngineModel.PIVOT_Y / 16F, -SteamEngineModel.PIVOT_Z / 16F);
        this.submitPart(this.flywheelIron, IRON_TEXTURE, poseStack, submitNodeCollector, state);
        this.submitPart(this.flywheelBrass, BRASS_TEXTURE, poseStack, submitNodeCollector, state);
        poseStack.popPose();

        double angle = Math.toRadians(state.flywheelDegrees);
        float stroke = (float) (SteamEngineModel.STROKE * (1 - Math.cos(angle)));
        poseStack.pushPose();
        poseStack.translate(stroke / 16F, 0, 0);
        this.submitPart(this.piston, STEEL_TEXTURE, poseStack, submitNodeCollector, state);
        poseStack.popPose();

        poseStack.popPose();
    }

    private void submitPart(ModelPart part, Identifier texture, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, SteamEngineRenderState state) {
        var renderType = RenderTypes.entitySolid(texture);
        submitNodeCollector.submitModelPart(part, poseStack, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, null, -1, state.breakProgress);
    }

    public static class SteamEngineRenderState extends BlockEntityRenderState {
        public Direction direction = Direction.NORTH;
        public float flywheelDegrees = 0;
    }
}
