// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pelican;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGlassLayer;
import com.klikli_dev.theurgy.content.render.FluidRenderer;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Siphon model plus the circulation gas inside its dipping retort. The gas state is not synced
 * on the siphon itself: it is read from the paired {@link PelicanVesselBlockEntity} (on the local
 * West face), which the master accumulator syncs. The gas box itself is drawn by
 * {@link PelicanSiphonGasLayer} as a per-bone render on {@code dipping_retort}, so it follows the
 * retort's tilt through the whole animation.
 */
public class PelicanSiphonRenderer extends GeoBlockRenderer<PelicanSiphonBlockEntity, PelicanSiphonRenderer.RenderState> {

    public PelicanSiphonRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.single("pelican_siphon"));
        this.withRenderLayer(new PelicanSiphonGasLayer<>(this));
        this.withRenderLayer(new ApparatusGlassLayer<>(this));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void addRenderData(PelicanSiphonBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        renderState.addGeckolibData(ApparatusGeoModel.ACTIVE, animatable.getBlockState().getValue(PelicanSiphonBlock.ACTIVE));
    }

    @Override
    public void extractRenderState(PelicanSiphonBlockEntity blockEntity, RenderState state,
                                   float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        state.visible = false;
        state.gasDensity = 0.0F;

        PelicanVesselBlockEntity vessel = pairedVessel(blockEntity);
        if (vessel == null) {
            return;
        }

        ClientLevel level = vessel.getLevel() instanceof ClientLevel clientLevel ? clientLevel : null;

        if (vessel.hasColorVisual() || vessel.hasColorDrain()) {
            float cJobDensity = 0.0F;
            int cJobGas = 0;
            if (vessel.hasColorVisual()) {
                double progress = vessel.interpolatedProgress(partialTick);
                int circulationTicks = vessel.getVisualCirculationTicks();
                cJobDensity = PelicanVisual.gasDensity(progress, circulationTicks, vessel.isVisualCirculated());
                float norm = PelicanVisual.normalizedProgress(progress, circulationTicks);
                int c = PelicanVisual.aspectLiquidColor(vessel.getVisualColors(), vessel.getVisualWeights(), norm);
                cJobGas = PelicanVisual.gasColor(c, c, 0.0F, false);
            }
            float cDrainDensity = 0.0F;
            int cDrainGas = 0;
            if (vessel.hasColorDrain()) {
                cDrainDensity = vessel.drainAlpha(partialTick);
                int c = vessel.getDrainColor();
                cDrainGas = PelicanVisual.gasColor(c, c, 0.0F, false);
            }
            float density = PelicanVisual.combinedGasDensity(cJobDensity, cDrainDensity);
            int alpha = Math.round(255.0F * density * 0.85F);
            if (density > 0.0F && alpha > 0) {
                int gas = PelicanVisual.combinedGasColor(cJobDensity, cJobGas, cDrainDensity, cDrainGas);
                state.visible = true;
                state.gasDensity = density;
                state.gasColor = (alpha << 24) | (gas & 0x00FFFFFF);
                FluidStack steamStack = new FluidStack(FluidRegistry.STEAM.get(), 1);
                state.gasSprite = FluidRenderer.getFluidTexture(steamStack, FluidRenderer.FluidTextureType.STILL);
                state.gasLight = state.lightCoords;
            }
            return;
        }

        // Job and draining gas overlap at hand-over: combine them, higher density wins with its
        // colour, so a fresh job starting with empty gas does not drop the draining gas at once.
        float jobDensity = 0.0F;
        int jobGas = 0;
        FluidStack jobFluid = null;
        if (vessel.hasVisualJob() && !vessel.getVisualResult().isEmpty()) {
            double progress = vessel.interpolatedProgress(partialTick);
            int circulationTicks = vessel.getVisualCirculationTicks();
            boolean hasEvaporant = !vessel.getVisualEvaporant().isEmpty();
            jobDensity = PelicanVisual.gasDensity(progress, circulationTicks, vessel.isVisualCirculated());
            int evaporantColor = hasEvaporant
                    ? FluidRenderer.getRepresentativeColor(vessel.getVisualEvaporant(), level, vessel.getBlockPos())
                    : 0;
            int resultColor = FluidRenderer.getRepresentativeColor(vessel.getVisualResult(), level, vessel.getBlockPos());
            jobGas = PelicanVisual.gasColor(evaporantColor, resultColor,
                    PelicanVisual.colourShift(progress, circulationTicks, hasEvaporant), hasEvaporant);
            jobFluid = vessel.getVisualResult();
        }
        float drainDensity = 0.0F;
        int drainGas = 0;
        FluidStack drainFluid = null;
        if (vessel.isDraining() && !vessel.getDrainResult().isEmpty()) {
            drainDensity = vessel.drainAlpha(partialTick);
            int resultColor = FluidRenderer.getRepresentativeColor(vessel.getDrainResult(), level, vessel.getBlockPos());
            drainGas = PelicanVisual.gasColor(resultColor, resultColor, 1.0F, false);
            drainFluid = vessel.getDrainResult();
        }
        if (jobFluid == null && drainFluid == null) {
            return;
        }
        float density = PelicanVisual.combinedGasDensity(jobDensity, drainDensity);
        if (density <= 0.0F) {
            return;
        }
        int gas = PelicanVisual.combinedGasColor(jobDensity, jobGas, drainDensity, drainGas);
        FluidStack lightFluid = jobDensity >= drainDensity ? jobFluid : drainFluid;

        int alpha = Math.round(255.0F * density * 0.85F);
        if (alpha <= 0) {
            return;
        }
        state.visible = true;
        state.gasDensity = density;
        state.gasColor = (alpha << 24) | (gas & 0x00FFFFFF);
        FluidStack steamStack = new FluidStack(FluidRegistry.STEAM.get(), 1);
        state.gasSprite = FluidRenderer.getFluidTexture(steamStack, FluidRenderer.FluidTextureType.STILL);
        int blockLightIn = (state.lightCoords >> 4) & 0xF;
        int luminosity = Math.max(blockLightIn, lightFluid.getFluid().getFluidType().getLightLevel(lightFluid));
        state.gasLight = (state.lightCoords & 0xF00000) | luminosity << 4;
    }

    /** The vessel paired with this siphon, or null when uncoupled or the chunk is not loaded. */
    static @Nullable PelicanVesselBlockEntity pairedVessel(PelicanSiphonBlockEntity siphon) {
        Level level = siphon.getLevel();
        if (level == null || !siphon.getBlockState().hasProperty(PelicanSiphonBlock.FACING)) {
            return null;
        }
        Direction facing = siphon.getBlockState().getValue(PelicanSiphonBlock.FACING);
        BlockPos vesselPos = siphon.getBlockPos().relative(facing.getCounterClockWise());
        if (!level.hasChunkAt(vesselPos)) {
            return null;
        }
        BlockEntity neighbour = level.getBlockEntity(vesselPos);
        if (neighbour instanceof PelicanVesselBlockEntity vessel
                && vessel.getBlockState().hasProperty(PelicanVesselBlock.FACING)
                && vessel.getBlockState().getValue(PelicanVesselBlock.FACING) == facing) {
            return vessel;
        }
        return null;
    }

    @Override
    public void submitRenderTasks(RenderPassInfo<RenderState> renderPassInfo, OrderedSubmitNodeCollector renderTasks, @Nullable RenderType renderType) {
        super.submitRenderTasks(renderPassInfo, renderTasks, renderType);
        ApparatusGeoBlockRenderer.submitCrumblingOverlay(renderPassInfo, renderTasks, renderType);
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
    }

    public static class RenderState extends BlockEntityRenderState implements GeoRenderState {
        private final Map<DataTicket<?>, Object> dataMap = new HashMap<>();
        public boolean visible;
        public TextureAtlasSprite gasSprite;
        public int gasColor;
        public int gasLight;
        public float gasDensity;

        @Override
        public <D> void addGeckolibData(DataTicket<D> dataTicket, D data) {
            this.dataMap.put(dataTicket, data);
        }

        @Override
        public boolean hasGeckolibData(DataTicket<?> dataTicket) {
            return this.dataMap.containsKey(dataTicket);
        }

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return this.dataMap;
        }
    }
}
