// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.render;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logistics.render.LogisticsConnectorRenderer;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * GeckoLib renderer for {@link LogisticsMercuryFluxConnectorBlockEntity}. Draws the connector body with the
 * tinted {@code band} bone, emissive inactive crystal, and active glowmask, then delegates floating terminal and
 * beam effect rendering to {@link LogisticsConnectorRenderer}.
 */
public class LogisticsMercuryFluxConnectorRenderer
        extends ApparatusGeoBlockRenderer<LogisticsMercuryFluxConnectorBlockEntity> {

    public static final DataTicket<Integer> BAND_TINT = DataTicket.create("theurgy_flux_connector_band_tint", Integer.class);
    private static final Vector3f ROTATION_PIVOT = new Vector3f(0.0F, 0.5F, 0.0F);

    public LogisticsMercuryFluxConnectorRenderer(BlockEntityRendererProvider.Context context) {
        super(context,
                ApparatusGeoModel.activeTexture("logistics_mercury_flux_connector", "logistics_mercury_flux_connector_active"),
                LogisticsMercuryFluxConnectorBlockEntity::isActive,
                true, false, false);
        this.withRenderLayer(new LogisticsConnectorBandTintLayer<>(this,
                state -> state.getOrDefaultGeckolibData(BAND_TINT, LogisticsColours.UNCOLOURED_TINT)));
        this.withRenderLayer(new LogisticsConnectorInactiveCrystalLayer<>(this));
    }

    @Override
    public FluxRenderState createRenderState() {
        return new FluxRenderState();
    }

    @Override
    public int getViewDistance() {
        return LogisticsConnectorRenderer.VIEW_DISTANCE;
    }

    @Override
    protected @Nullable Direction getBlockStateDirection(LogisticsMercuryFluxConnectorBlockEntity animatable) {
        BlockState state = animatable.getBlockState();
        return state.hasProperty(LogisticsMercuryFluxConnectorBlock.FACING)
                ? state.getValue(LogisticsMercuryFluxConnectorBlock.FACING)
                : null;
    }

    @Override
    protected void tryRotateByBlockstate(RenderPassInfo<RenderState> passInfo, PoseStack poseStack) {
        Direction facing = passInfo.getGeckolibData(DIRECTION_FACING);
        if (facing == null || facing == Direction.UP) {
            return;
        }
        Quaternionf turn = MercuryFluxTransporterGeometry.rotationFor(facing);
        poseStack.translate(ROTATION_PIVOT.x, ROTATION_PIVOT.y, ROTATION_PIVOT.z);
        poseStack.mulPose(turn);
        poseStack.translate(-ROTATION_PIVOT.x, -ROTATION_PIVOT.y, -ROTATION_PIVOT.z);
    }

    @Override
    public void addRenderData(LogisticsMercuryFluxConnectorBlockEntity animatable, @Nullable Void relatedObject,
                              RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(BAND_TINT, LogisticsColours.tintColor(animatable.colour()));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        // Band is drawn tinted by LogisticsConnectorBandTintLayer, never untinted in the main or glowmask pass.
        snapshots.ifPresent(LogisticsConnectorBandTintLayer.BAND_BONE, bone -> bone.skipRender(true));
    }

    @Override
    public void extractRenderState(LogisticsMercuryFluxConnectorBlockEntity blockEntity, RenderState state,
                                   float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        if (state instanceof FluxRenderState fluxState) {
            fluxState.connectorState.lightCoords = state.lightCoords;
            LogisticsConnectorRenderer.extractVisualState(blockEntity, LogisticsConnectorKind.FLUX,
                    fluxState.connectorState, partialTick, cameraPosition);
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (state instanceof FluxRenderState fluxState) {
            LogisticsConnectorRenderer.submitVisuals(LogisticsConnectorKind.FLUX, fluxState.connectorState,
                    poseStack, submitNodeCollector);
        }
    }

    public static class FluxRenderState extends RenderState {
        public final LogisticsConnectorRenderer.RenderState connectorState = new LogisticsConnectorRenderer.RenderState();
    }
}
