// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator;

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
import net.neoforged.neoforge.fluids.FluidType;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Renders the 4-ampoule GeckoLib Sal Ammoniac Accumulator model plus sequential live fluid
 * columns inside its 4 corner glass ampoules (1000 mB per ampoule). The idle/active geo models
 * and textures are byte-identical, so a lit variant would only re-render the whole model while
 * active and draw nothing; there is neither, and the active assets were deleted.
 */
public class SalAmmoniacAccumulatorRenderer extends GeoBlockRenderer<SalAmmoniacAccumulatorBlockEntity, SalAmmoniacAccumulatorRenderer.RenderState> {

    private static final float MIN_Y = 3.25f / 16f;
    private static final float MAX_Y = 12.55f / 16f;

    /**
     * Exact inset fluid bounds [minX, maxX, minZ, maxZ] in north-facing local block coordinates (0..1)
     * matching the 4 glass ampoules in {@code sal_ammoniac_accumulator.geo.json}.
     */
    private static final float[][] AMPOULE_BOUNDS = {
            {0.67812f, 0.84688f, 0.15312f, 0.32188f},
            {0.15312f, 0.32188f, 0.15312f, 0.32188f},
            {0.67812f, 0.84688f, 0.67812f, 0.84688f},
            {0.15312f, 0.32188f, 0.67812f, 0.84688f}
    };

    public SalAmmoniacAccumulatorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.single("sal_ammoniac_accumulator"));
        this.withRenderLayer(new ApparatusGlassLayer<>(this));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void addRenderData(SalAmmoniacAccumulatorBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        renderState.addGeckolibData(ApparatusGeoModel.ACTIVE, animatable.getBlockState().getValue(SalAmmoniacAccumulatorBlock.ACTIVE));
    }

    @Override
    public void extractRenderState(SalAmmoniacAccumulatorBlockEntity blockEntity, RenderState state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);

        state.facing = blockEntity.getBlockState().getValue(SalAmmoniacAccumulatorBlock.FACING);

        if (blockEntity.tank.isEmpty()) {
            state.empty = true;
            return;
        }
        state.empty = false;

        var fluidStack = blockEntity.tank.getFluid();
        int totalAmount = fluidStack.getAmount();
        int blockLightIn = (state.lightCoords >> 4) & 0xF;
        int luminosity = Math.max(blockLightIn, fluidStack.getFluid().getFluidType().getLightLevel(fluidStack));
        var sprite = FluidRenderer.getFluidTexture(fluidStack, FluidRenderer.FluidTextureType.STILL);

        state.color = blockEntity.getLevel() instanceof ClientLevel clientLevel
                ? FluidRenderer.getFluidColor(fluidStack, clientLevel, blockEntity.getBlockPos())
                : FluidRenderer.getFluidColor(fluidStack);
        state.fluidLight = (state.lightCoords & 0xF00000) | luminosity << 4;
        state.sprite = sprite;

        for (int i = 0; i < 4; i++) {
            int ampAmount = Math.max(0, Math.min(FluidType.BUCKET_VOLUME, totalAmount - i * FluidType.BUCKET_VOLUME));
            state.ampouleFractions[i] = ampAmount / (float) FluidType.BUCKET_VOLUME;
        }
    }

    @Override
    public void submitRenderTasks(RenderPassInfo<RenderState> renderPassInfo, OrderedSubmitNodeCollector renderTasks, @Nullable RenderType renderType) {
        super.submitRenderTasks(renderPassInfo, renderTasks, renderType);
        ApparatusGeoBlockRenderer.submitCrumblingOverlay(renderPassInfo, renderTasks, renderType);
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);

        if (state.empty) {
            return;
        }

        poseStack.pushPose();
        float yRotDegrees = switch (state.facing) {
            case EAST -> -90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };
        if (yRotDegrees != 0.0F) {
            poseStack.translate(0.5F, 0.0F, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees(yRotDegrees));
            poseStack.translate(-0.5F, 0.0F, -0.5F);
        }

        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.fluid(), (pose, builder) -> {
            for (int i = 0; i < 4; i++) {
                float frac = state.ampouleFractions[i];
                if (frac <= 0.0F) {
                    continue;
                }
                float minX = AMPOULE_BOUNDS[i][0];
                float maxX = AMPOULE_BOUNDS[i][1];
                float minZ = AMPOULE_BOUNDS[i][2];
                float maxZ = AMPOULE_BOUNDS[i][3];
                float top = MIN_Y + frac * (MAX_Y - MIN_Y);
                // UVs are anchored to absolute block coordinates (16 texels per block), so the
                // bottom of the column never slides and the top matches the sides.
                TiledFluidBox.renderTopAndSides(builder, pose, minX, MIN_Y, minZ, maxX, top, maxZ,
                        state.sprite, state.color, state.fluidLight);
            }
        });

        poseStack.popPose();
    }

    public static class RenderState extends BlockEntityRenderState implements GeoRenderState {
        private final Map<DataTicket<?>, Object> dataMap = new HashMap<>();
        public boolean empty = true;
        public Direction facing = Direction.NORTH;
        public int color;
        public int fluidLight;
        public TextureAtlasSprite sprite;
        public final float[] ampouleFractions = new float[4];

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
