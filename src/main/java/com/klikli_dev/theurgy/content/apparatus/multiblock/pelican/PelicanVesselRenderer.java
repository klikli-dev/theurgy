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
import com.klikli_dev.theurgy.content.render.RenderTypes;
import com.klikli_dev.theurgy.content.render.TiledFluidBox;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Vessel model plus the circulation contents inside its glass belly. Bounds are in model pixels
 * (0-16) verified against {@code pelican_vessel.geo.json}: the main glass cube spans x/z
 * 3.8-12.2 and y 4.75-11.25, inset slightly so the fluid never z-fights the glass. The belly
 * never tilts, so the surface stays flat. Extends {@link GeoBlockRenderer} directly (like the
 * condenser renderer) because its render state carries extra fields; {@link ApparatusGeoModel}
 * and the crumbling overlay follow the shared setup.
 */
public class PelicanVesselRenderer extends GeoBlockRenderer<PelicanVesselBlockEntity, PelicanVesselRenderer.RenderState> {

    private static final float BELLY_MIN = 4.1F / 16.0F;
    private static final float BELLY_MAX = 11.9F / 16.0F;
    private static final float BELLY_BOTTOM = PelicanVisual.FLOOR_PX / 16.0F;

    public PelicanVesselRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.single("pelican_vessel"));
        this.withRenderLayer(new ApparatusGlassLayer<>(this));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void addRenderData(PelicanVesselBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        renderState.addGeckolibData(ApparatusGeoModel.ACTIVE, animatable.getBlockState().getValue(PelicanVesselBlock.ACTIVE));
    }

    @Override
    public void extractRenderState(PelicanVesselBlockEntity blockEntity, RenderState state,
                                   float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);

        state.visible = false;
        state.facing = blockEntity.getBlockState().hasProperty(PelicanVesselBlock.FACING)
                ? blockEntity.getBlockState().getValue(PelicanVesselBlock.FACING)
                : Direction.NORTH;

        ClientLevel level = blockEntity.getLevel() instanceof ClientLevel clientLevel ? clientLevel : null;

        boolean hasFluidJob = blockEntity.hasVisualJob() && !blockEntity.getVisualResult().isEmpty();
        boolean hasColorJob = blockEntity.hasColorVisual();
        boolean hasJob = hasFluidJob || hasColorJob;
        float jobLevelPx = 0.0F;
        float jobShift = 1.0F;
        float normalizedProgress = 0.0F;
        if (hasJob) {
            double progress = blockEntity.interpolatedProgress(partialTick);
            int circulationTicks = blockEntity.getVisualCirculationTicks();
            normalizedProgress = PelicanVisual.normalizedProgress(progress, circulationTicks);
            boolean hasEvaporant = hasFluidJob && !blockEntity.getVisualEvaporant().isEmpty();
            jobLevelPx = PelicanVisual.vesselLevelPx(progress, circulationTicks, hasEvaporant);
            jobShift = PelicanVisual.colourShift(progress, circulationTicks, hasEvaporant);
        }

        boolean hasFluidDrain = blockEntity.isDraining() && !blockEntity.getDrainResult().isEmpty();
        boolean hasColorDrain = blockEntity.hasColorDrain();
        boolean hasDrain = hasFluidDrain || hasColorDrain;
        float drainLevelPx = 0.0F;
        float drainAlpha = 0.0F;
        if (hasDrain) {
            drainAlpha = blockEntity.drainAlpha(partialTick);
            drainLevelPx = PelicanVisual.drainLevelPx(blockEntity.getDrainLevelPx(), drainAlpha);
        }

        // The handed-over job drains away while the next job already flows in: show whichever
        // surface is higher, so neither job ever visibly jumps.
        boolean useDrain = hasDrain && drainAlpha > 0.0F && drainLevelPx >= jobLevelPx;
        if (!useDrain && !hasJob) {
            return;
        }
        if ((useDrain && hasColorDrain) || (!useDrain && hasColorJob)) {
            // Use the bright neutral steam still sprite rendered opaque so computed aspect colours
            // read accurately without the grey tint or translucency bleed-through of vanilla water.
            FluidStack neutralLiquid = new FluidStack(FluidRegistry.STEAM.get(), 1);
            int color = useDrain
                    ? blockEntity.getDrainColor()
                    : PelicanVisual.aspectLiquidColor(blockEntity.getVisualColors(), blockEntity.getVisualWeights(), normalizedProgress);
            int blockLightIn = (state.lightCoords >> 4) & 0xF;
            int luminosity = Math.max(blockLightIn, 6);
            state.visible = true;
            state.colorOnly = true;
            state.top = (useDrain ? drainLevelPx : jobLevelPx) / 16.0F;
            state.light = (state.lightCoords & 0xF00000) | (luminosity << 4);
            state.resultSprite = FluidRenderer.getFluidTexture(neutralLiquid, FluidRenderer.FluidTextureType.STILL);
            state.resultColor = PelicanVisual.layerColor(color, 1.0F);
            state.evaporantSprite = null;
            return;
        }
        state.colorOnly = false;
        FluidStack fluid = useDrain ? blockEntity.getDrainResult() : blockEntity.getVisualResult();
        state.visible = true;
        state.top = (useDrain ? drainLevelPx : jobLevelPx) / 16.0F;
        state.light = fluidLight(state, fluid);
        state.resultSprite = FluidRenderer.getFluidTexture(fluid, FluidRenderer.FluidTextureType.STILL);
        state.resultColor = PelicanVisual.layerColor(
                level != null
                        ? FluidRenderer.getFluidColor(fluid, level, blockEntity.getBlockPos())
                        : FluidRenderer.getFluidColor(fluid), 1.0F);
        // Crossfade: evaporant on top of the opaque result layer, fading with the shift. The
        // opaque base keeps the total opaque at every shift; no hard texture switch.
        state.evaporantSprite = null;
        FluidStack evaporant = useDrain ? FluidStack.EMPTY : blockEntity.getVisualEvaporant();
        if (!evaporant.isEmpty() && jobShift < 1.0F) {
            state.evaporantSprite = FluidRenderer.getFluidTexture(evaporant, FluidRenderer.FluidTextureType.STILL);
            state.evaporantColor = PelicanVisual.layerColor(
                    level != null
                            ? FluidRenderer.getFluidColor(evaporant, level, blockEntity.getBlockPos())
                            : FluidRenderer.getFluidColor(evaporant),
                    PelicanVisual.crossfadeEvaporantAlpha(jobShift));
        }
    }

    private static int fluidLight(BlockEntityRenderState state, FluidStack stack) {
        int blockLightIn = (state.lightCoords >> 4) & 0xF;
        int luminosity = Math.max(blockLightIn, stack.getFluid().getFluidType().getLightLevel(stack));
        return (state.lightCoords & 0xF00000) | luminosity << 4;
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
        if (!state.visible || state.resultSprite == null) {
            return;
        }
        poseStack.pushPose();
        rotateByFacing(poseStack, state.facing);
        // Explicit order buckets: opaque result layer first, evaporant crossfade layer on top,
        // both with identical geometry. Colour-only incubation liquids use an opaque render type.
        RenderType baseType = state.colorOnly ? RenderTypes.fluidOpaque() : RenderTypes.fluid();
        submitNodeCollector.order(0).submitCustomGeometry(poseStack, baseType, (pose, builder) ->
                TiledFluidBox.renderTopAndSides(builder, pose, BELLY_MIN, BELLY_BOTTOM, BELLY_MIN, BELLY_MAX,
                        state.top, BELLY_MAX, state.resultSprite, state.resultColor, state.light));
        if (state.evaporantSprite != null) {
            submitNodeCollector.order(1).submitCustomGeometry(poseStack, RenderTypes.fluid(), (pose, builder) ->
                    TiledFluidBox.renderTopAndSides(builder, pose, BELLY_MIN, BELLY_BOTTOM, BELLY_MIN, BELLY_MAX,
                            state.top, BELLY_MAX, state.evaporantSprite, state.evaporantColor, state.light));
        }
        poseStack.popPose();
    }

    private static void rotateByFacing(PoseStack poseStack, Direction facing) {
        if (facing == Direction.NORTH) {
            return;
        }
        poseStack.translate(0.5, 0.0, 0.5);
        switch (facing) {
            case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            case EAST -> poseStack.mulPose(Axis.YN.rotationDegrees(90.0F));
            default -> {
            }
        }
        poseStack.translate(-0.5, 0.0, -0.5);
    }

    public static class RenderState extends BlockEntityRenderState implements GeoRenderState {
        private final Map<DataTicket<?>, Object> dataMap = new HashMap<>();
        public boolean visible;
        public boolean colorOnly;
        public Direction facing = Direction.NORTH;
        public float top;
        public TextureAtlasSprite resultSprite;
        public int resultColor;
        public TextureAtlasSprite evaporantSprite;
        public int evaporantColor;
        public int light;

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
