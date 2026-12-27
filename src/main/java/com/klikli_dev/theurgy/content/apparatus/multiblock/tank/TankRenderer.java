// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.tank;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGlassLayer;
import com.klikli_dev.theurgy.content.render.FluidRenderer;
import com.klikli_dev.theurgy.content.render.RenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Renders the GeckoLib tank model and the fluid inside it. The fluid fills the space just inside the glass panes
 * (single faces at 2 and 14 pixels) and between the bottom and top collar plates (2 to 14 pixels in y),
 * slightly inset to avoid z-fighting with the model.
 */
public class TankRenderer extends GeoBlockRenderer<TankBlockEntity, TankRenderer.RenderState> {

    /**
     * Horizontal fluid bounds in block coordinates, just inside the single-face glass panes.
     */
    private static final float MIN = 2.1f / 16f;
    private static final float MAX = 13.9f / 16f;
    /**
     * Vertical fluid bounds in block coordinates, just inside the bottom and top collar plates.
     */
    private static final float MIN_Y = 2.15f / 16f;
    private static final float MAX_Y = 13.9f / 16f;

    public TankRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.single("tank"));
        this.withRenderLayer(new ApparatusGlassLayer<>(this));
    }

    private static void putVertex(VertexConsumer builder, PoseStack.Pose pose, float x, float y, float z, int color, float u, float v, Direction face, int light) {
        Vec3i normal = face.getUnitVec3i();
        builder.addVertex(pose.pose(), x, y, z)
                .setColor(color >> 16 & 0xff, color >> 8 & 0xff, color & 0xff, color >> 24 & 0xff)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, normal.getX(), normal.getY(), normal.getZ());
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(TankBlockEntity blockEntity, RenderState state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);

        if (blockEntity.tank.isEmpty()) {
            state.empty = true;
            return;
        }
        state.empty = false;

        var fluidStack = blockEntity.tank.getFluid();
        float fillFraction = fluidStack.getAmount() / (float) blockEntity.tank.getCapacity();
        int blockLightIn = (state.lightCoords >> 4) & 0xF;
        int luminosity = Math.max(blockLightIn, fluidStack.getFluid().getFluidType().getLightLevel(fluidStack));
        var sprite = FluidRenderer.getFluidTexture(fluidStack, FluidRenderer.FluidTextureType.STILL);

        state.color = blockEntity.getLevel() instanceof ClientLevel clientLevel
                ? FluidRenderer.getFluidColor(fluidStack, clientLevel, blockEntity.getBlockPos())
                : FluidRenderer.getFluidColor(fluidStack);
        state.fluidLight = (state.lightCoords & 0xF00000) | luminosity << 4;
        state.surfaceY = MIN_Y + fillFraction * (MAX_Y - MIN_Y);
        state.u0 = sprite.getU0();
        state.u1 = sprite.getU1();
        state.v0 = sprite.getV0();
        state.v1 = sprite.getV1();
        state.sideV0 = state.v0 + (state.v1 - state.v0) * (1 - fillFraction);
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

        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.fluid(), (pose, builder) -> {
            float top = state.surfaceY;
            //top surface
            putVertex(builder, pose, MIN, top, MIN, state.color, state.u0, state.v0, Direction.UP, state.fluidLight);
            putVertex(builder, pose, MIN, top, MAX, state.color, state.u0, state.v1, Direction.UP, state.fluidLight);
            putVertex(builder, pose, MAX, top, MAX, state.color, state.u1, state.v1, Direction.UP, state.fluidLight);
            putVertex(builder, pose, MAX, top, MIN, state.color, state.u1, state.v0, Direction.UP, state.fluidLight);

            //side faces, from the bottom of the box up to the surface
            float bottom = MIN_Y;
            putVertex(builder, pose, MIN, bottom, MIN, state.color, state.u0, state.sideV0, Direction.NORTH, state.fluidLight);
            putVertex(builder, pose, MIN, top, MIN, state.color, state.u0, state.v0, Direction.NORTH, state.fluidLight);
            putVertex(builder, pose, MAX, top, MIN, state.color, state.u1, state.v0, Direction.NORTH, state.fluidLight);
            putVertex(builder, pose, MAX, bottom, MIN, state.color, state.u1, state.sideV0, Direction.NORTH, state.fluidLight);

            putVertex(builder, pose, MAX, bottom, MAX, state.color, state.u0, state.sideV0, Direction.SOUTH, state.fluidLight);
            putVertex(builder, pose, MAX, top, MAX, state.color, state.u0, state.v0, Direction.SOUTH, state.fluidLight);
            putVertex(builder, pose, MIN, top, MAX, state.color, state.u1, state.v0, Direction.SOUTH, state.fluidLight);
            putVertex(builder, pose, MIN, bottom, MAX, state.color, state.u1, state.sideV0, Direction.SOUTH, state.fluidLight);

            putVertex(builder, pose, MIN, bottom, MAX, state.color, state.u0, state.sideV0, Direction.WEST, state.fluidLight);
            putVertex(builder, pose, MIN, top, MAX, state.color, state.u0, state.v0, Direction.WEST, state.fluidLight);
            putVertex(builder, pose, MIN, top, MIN, state.color, state.u1, state.v0, Direction.WEST, state.fluidLight);
            putVertex(builder, pose, MIN, bottom, MIN, state.color, state.u1, state.sideV0, Direction.WEST, state.fluidLight);

            putVertex(builder, pose, MAX, bottom, MIN, state.color, state.u0, state.sideV0, Direction.EAST, state.fluidLight);
            putVertex(builder, pose, MAX, top, MIN, state.color, state.u0, state.v0, Direction.EAST, state.fluidLight);
            putVertex(builder, pose, MAX, top, MAX, state.color, state.u1, state.v0, Direction.EAST, state.fluidLight);
            putVertex(builder, pose, MAX, bottom, MAX, state.color, state.u1, state.sideV0, Direction.EAST, state.fluidLight);
        });

        poseStack.popPose();
    }

    public static class RenderState extends BlockEntityRenderState implements GeoRenderState {
        private final Map<DataTicket<?>, Object> dataMap = new HashMap<>();
        public boolean empty = true;
        public int color;
        public int fluidLight;
        public float surfaceY;
        public float u0;
        public float u1;
        public float v0;
        public float v1;
        public float sideV0;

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
